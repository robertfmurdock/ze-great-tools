package com.zegreatrob.tools.checks

import org.gradle.api.BuildCancelledException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.flow.BuildWorkResult
import org.gradle.api.flow.FlowAction
import org.gradle.api.flow.FlowParameters
import org.gradle.api.flow.FlowProviders
import org.gradle.api.flow.FlowScope
import org.gradle.api.provider.Property
import org.gradle.api.services.BuildService
import org.gradle.api.services.BuildServiceParameters
import org.gradle.api.services.ServiceReference
import org.gradle.api.tasks.Input
import org.gradle.build.event.BuildEventsListenerRegistry
import org.gradle.tooling.events.FinishEvent
import org.gradle.tooling.events.OperationCompletionListener
import org.gradle.tooling.events.task.TaskFinishEvent
import javax.inject.Inject

abstract class GitHubChecksPlugin @Inject constructor(
    private val events: BuildEventsListenerRegistry,
    private val flows: FlowScope,
    private val results: FlowProviders,
) : Plugin<Project> {
    override fun apply(project: Project) {
        val service = project.gradle.sharedServices.registerIfAbsent("githubChecks", ChecksService::class.java) {}
        events.onTaskCompletion(service)
        flows.always(FinishCheck::class.java) {
            it.parameters.service.set(service)
            it.parameters.result.set(results.buildWorkResult)
        }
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
    BuildService<BuildServiceParameters.None>,
    OperationCompletionListener,
    AutoCloseable {
    private val reporter = ChecksClient.fromEnvironment()?.let(::Reporter)

    override fun onFinish(event: FinishEvent) {
        if (event is TaskFinishEvent) reporter?.activity?.record(event)
    }

    override fun close() {
        reporter?.close()
    }

    fun finish(failure: Throwable?) {
        reporter?.finish(
            when {
                failure == null -> "success"
                generateSequence(failure) { it.cause }.take(64).any { it is BuildCancelledException } -> "cancelled"
                else -> "failure"
            },
        )
    }
}
