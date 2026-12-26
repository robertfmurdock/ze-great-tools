package com.zegreatrob.tools.checks

import org.gradle.api.BuildCancelledException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.Task
import org.gradle.api.execution.TaskExecutionGraph
import org.gradle.api.flow.BuildWorkResult
import org.gradle.api.flow.FlowAction
import org.gradle.api.flow.FlowParameters
import org.gradle.api.flow.FlowProviders
import org.gradle.api.flow.FlowScope
import org.gradle.api.logging.Logging
import org.gradle.api.provider.Property
import org.gradle.api.provider.Provider
import org.gradle.api.services.BuildService
import org.gradle.api.services.BuildServiceParameters
import org.gradle.api.services.ServiceReference
import org.gradle.api.tasks.Input
import org.gradle.build.event.BuildEventsListenerRegistry
import org.gradle.tooling.events.FinishEvent
import org.gradle.tooling.events.OperationCompletionListener
import org.gradle.tooling.events.task.TaskFinishEvent
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject

abstract class GitHubChecksPlugin @Inject constructor(
    private val events: BuildEventsListenerRegistry,
    private val flows: FlowScope,
    private val results: FlowProviders,
) : Plugin<Project> {
    override fun apply(project: Project) {
        val service = project.gradle.sharedServices.registerIfAbsent("githubChecks", ChecksService::class.java) {
            it.parameters.updateIntervalMillis.convention(10_000L)
        }
        events.onTaskCompletion(service)
        project.gradle.taskGraph.whenReady { graph ->
            graph.observeBuilds(service)
        }
        flows.always(FinishCheck::class.java) {
            it.parameters.service.set(service)
            it.parameters.result.set(results.buildWorkResult)
        }
    }
}

private fun TaskExecutionGraph.observeBuilds(service: Provider<ChecksService>) {
    val visited = mutableSetOf<TaskExecutionGraph>()
    fun visit(graph: TaskExecutionGraph) {
        if (!visited.add(graph)) return
        graph.allTasks.forEach { task ->
            task.observeProcessing(service)
            // A dependency can belong to another build even though allTasks is build-local.
            graph.getDependencies(task).forEach { visit(it.project.gradle.taskGraph) }
        }
    }
    visit(this)
}

// Register after the task's own predicates so a rejected task normally never reaches this one.
private fun Task.observeProcessing(service: Provider<ChecksService>) {
    if (actions.isEmpty()) return
    val taskPath = project.gradle.buildPath.removeSuffix(":") + path
    usesService(service)
    onlyIf {
        service.get().started(taskPath)
        true
    }
}

internal class FinishCheck : FlowAction<FinishCheck.Parameters> {
    interface Parameters : FlowParameters {
        @get:ServiceReference val service: Property<ChecksService>

        @get:Input val result: Property<BuildWorkResult>
    }

    override fun execute(parameters: Parameters) {
        parameters.service.get().finish(parameters.result.get().failure.orElse(null))
    }
}

internal abstract class ChecksService :
    BuildService<ChecksService.Parameters>,
    OperationCompletionListener,
    AutoCloseable {
    interface Parameters : BuildServiceParameters {
        val updateIntervalMillis: Property<Long>
    }

    private val environment = System.getenv()
    private val logger = Logging.getLogger(ChecksService::class.java)
    val warnings = ChecksWarnings.fromEnvironment(environment, logger)
    private val summary = ChecksSummary(environment)
    private val reporter = ChecksClient.fromEnvironment(environment, warnings)?.let {
        Reporter(it, parameters.updateIntervalMillis.get()) { message ->
            logger.error("ERROR: $message")
            summary.report(message)
        }
    }

    fun started(path: String) {
        reporter?.activity?.started(path)
    }

    override fun onFinish(event: FinishEvent) {
        if (event is TaskFinishEvent) reporter?.activity?.record(event)
    }

    override fun close() {
        reporter?.close()
    }

    fun finish(failure: Throwable?) = finishCheck(reporter, warnings, failure)
}

internal class ChecksSummary(environment: Map<String, String>) {
    private val file = environment["GITHUB_STEP_SUMMARY"]
        ?.takeIf { environment["GITHUB_ACTIONS"] == "true" && it.isNotBlank() }
        ?.let(::File)
    private val reported = ConcurrentHashMap.newKeySet<String>()

    fun report(message: String) {
        if (file == null || !reported.add(message)) return
        try {
            file.appendText("\n- $message\n")
        } catch (_: Exception) {
            // The error is already in the build log. A missing summary must not change the build result.
        }
    }
}

internal fun finishCheck(reporter: Reporter?, warnings: ChecksWarnings, failure: Throwable?) {
    reporter?.finish(conclusion(failure))
    warnings.failIfEscalated()
}

internal fun conclusion(failure: Throwable?) = when {
    failure == null -> "success"
    generateSequence(failure) { it.cause }.take(64).any { it is BuildCancelledException } -> "cancelled"
    else -> "failure"
}
