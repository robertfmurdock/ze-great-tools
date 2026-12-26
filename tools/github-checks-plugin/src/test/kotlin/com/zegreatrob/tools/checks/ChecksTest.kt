package com.zegreatrob.tools.checks

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.TaskOutcome
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.io.StringWriter
import java.net.InetSocketAddress
import java.net.http.HttpTimeoutException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.test.Test

class ChecksTest {
    @TempDir lateinit var dir: File

    @Test
    fun firstTaskIsVisibleOnCacheReuseWithoutChangingOtherOutcomes() = setup(object {
        val tasks = TaskSequence(finishOrder = listOf(":first"))
        val api = tasks.api
        val build = liveConsumer(dir, api).withArguments("--configuration-cache", "first", "empty", "skipMe", "generate")
        init {
            dir.resolve("build.gradle").appendText(
                """
                |
                |tasks.register('first') {
                |    doLast { ${tasks.awaitTurn()} }
                |}
                |tasks.register('empty') { mustRunAfter 'first' }
                |tasks.register('skipMe') {
                |    mustRunAfter 'first'
                |    onlyIf { false }
                |    doLast { throw new GradleException('should be skipped') }
                |}
                |tasks.register('generate') {
                |    mustRunAfter 'first'
                |    def output = file('generated')
                |    outputs.file(output)
                |    doLast { output.text = 'generated' }
                |}
                """.trimMargin(),
            )
        }
    }) exercise {
        build.build()
        build.build()
    } verifyAnd { result ->
        result.output.contains("Reusing configuration cache").assertIsEqualTo(true)
        api.checks.size.assertIsEqualTo(2)
        api.checks.forEach { check ->
            val live = check.snapshots.single()
            live.route.assertIsEqualTo("PATCH /${check.id}")
            live.running().assertIsEqualTo(setOf(":first"))
            live.summary().substringAfter("\n\n").substringBefore(" · ").assertIsEqualTo("0 tasks finished")
        }
        result.task(":empty")?.outcome.assertIsEqualTo(TaskOutcome.UP_TO_DATE)
        result.task(":skipMe")?.outcome.assertIsEqualTo(TaskOutcome.SKIPPED)
        result.task(":generate")?.outcome.assertIsEqualTo(TaskOutcome.UP_TO_DATE)
        api.requests.last().running().assertIsEqualTo(emptySet())
    } teardown { api.close() }

    @Test
    fun updateTimeoutIdentifiesItsRunWhileAnotherCheckIsOpenOnTheSameCommit() = setup(object {
        val api = ChecksApi()
        val client = ChecksClient.fromEnvironment(api.environment, ChecksWarnings.fromEnvironment(emptyMap(), RecordingLogger())) ?: error("Invalid fixture environment")
        val errors = mutableListOf<String>()
        val timedOutIds = mutableListOf<Long>()
        val timingOutClient = object : CheckRequests by client {
            override fun update(id: Long, summary: String, conclusion: String?) {
                timedOutIds.add(id)
                throw HttpTimeoutException("lost response")
            }
        }
        val first = CheckRun(timingOutClient, Activity(), errors::add)
        val second = CheckRun(timingOutClient, Activity(), errors::add)
    }) exercise {
        first.create()
        second.create()
        first.update("failure")
        second.update()
    } verifyAnd {
        timedOutIds.assertIsEqualTo(listOf(1L, 2L))
        errors.assertIsEqualTo(
            listOf(
                "GitHub Checks request timed out, check run 1. Check endpoint and connectivity.",
                "GitHub Checks request timed out, check run 2. Check endpoint and connectivity.",
            ),
        )
    } teardown { api.close() }

    @Test
    fun finalWaitTimeoutUsesOnlyItsOwnWorkerAcknowledgementOnTheSameCommit() = setup(object {
        val api = ChecksApi()
        val client = ChecksClient.fromEnvironment(api.environment, ChecksWarnings.fromEnvironment(emptyMap(), RecordingLogger())) ?: error("Invalid fixture environment")
        val errors = mutableListOf<String>()
        val unacknowledged = CheckRun(client, Activity(), errors::add)
        val first = CheckRun(client, Activity(), errors::add)
        val second = CheckRun(client, Activity(), errors::add)
    }) exercise {
        CompletableFuture.runAsync {
            first.create()
            second.create()
        }.get(5, TimeUnit.SECONDS)
        unacknowledged.reportFinalTimeout()
        first.reportFinalTimeout()
        second.reportFinalTimeout()
    } verifyAnd {
        errors.assertIsEqualTo(
            listOf(
                "GitHub Checks timed out waiting for the final result.",
                "GitHub Checks timed out waiting for the final result, check run 1.",
                "GitHub Checks timed out waiting for the final result, check run 2.",
            ),
        )
    } teardown { api.close() }

    @Test
    fun repeatedUpdateErrorsAppearOncePerRunInTheActionsSummary() = setup(object {
        val file = dir.resolve("summary.md")
        val environment = mapOf("GITHUB_ACTIONS" to "true", "GITHUB_STEP_SUMMARY" to file.path)
        val first = ChecksSummary(environment)
        val second = ChecksSummary(environment)
        val timeout = "Update timed out"
        val stopped = "Reporting stopped"
    }) exercise {
        first.report(timeout)
        first.report(timeout)
        first.report(stopped)
        second.report(timeout)
    } verify {
        val entries = file.readLines().filter(String::isNotBlank)
        entries.size.assertIsEqualTo(3)
        entries.assertIsEqualTo(listOf("- $timeout", "- $stopped", "- $timeout"))
    }

    @Test
    fun anUnwritableSummaryDoesNotPropagateTheReportingFailure() = setup(object {
        val summary = ChecksSummary(mapOf("GITHUB_ACTIONS" to "true", "GITHUB_STEP_SUMMARY" to dir.path))
    }) exercise {
        runCatching { summary.report("Update timed out") }
    } verify { result ->
        result.isSuccess.assertIsEqualTo(true)
    }

    @Test
    fun createTimeoutAppearsOnceInTheActionsSummaryWithoutAnIdOrFailingTheBuild() = setup(object {
        val api = ChecksApi(holdResponse = true)
        val summary = dir.resolve("summary.md")
        val build = consumer(dir, api).withSummary(summary)
    }) exercise {
        build.build()
    } verifyAnd { result ->
        api.requests.map { it.route }.assertIsEqualTo(listOf("POST "))
        api.responseReleased.assertIsEqualTo(false)
        val timeout = "GitHub Checks request timed out. Check endpoint and connectivity."
        result.output.lines().filter { it.contains("GitHub Checks request timed out") }.assertIsEqualTo(listOf("ERROR: $timeout"))
        summary.readLines().filter(String::isNotBlank).assertIsEqualTo(listOf("- $timeout"))
    } teardown { api.close() }

    @Test
    fun cancellationInGradleFailureChainCompletesAsCancelled() = setup(object {
        val api = ChecksApi()
        val build = consumer(dir, api).withArguments("--configuration-cache", "stopBuild")
        init {
            dir.resolve("build.gradle").appendText("\ntasks.register('stopBuild') { doLast { throw new org.gradle.api.BuildCancelledException() } }")
        }
    }) exercise {
        build.buildAndFail()
    } verifyAnd {
        api.requests.last().field("status").assertIsEqualTo("completed")
        api.requests.last().field("conclusion").assertIsEqualTo("cancelled")
    } teardown { api.close() }

    @Test
    fun rejectedLiveUpdateWarnsOnceAndSuppressesLaterUpdatesAndCompletion() = setup(object {
        val api = ChecksApi(rejectPatch = 429)
        val client = ChecksClient.fromEnvironment(api.environment, ChecksWarnings.fromEnvironment(emptyMap(), RecordingLogger())) ?: error("Invalid fixture environment")
        val errors = mutableListOf<String>()
        val run = CheckRun(client, Activity(), errors::add)
    }) exercise {
        run.create()
        run.update()
        run.update()
        run.update("success")
    } verifyAnd {
        api.requests.map { it.route }.assertIsEqualTo(listOf("POST ", "PATCH /1"))
        api.requests.last().field("status").assertIsEqualTo("in_progress")
        errors.assertIsEqualTo(listOf("GitHub Checks stopped (HTTP 429), check run 1. Check checks:write and rate limits before retrying."))
    } teardown { api.close() }

    @Test
    fun rejectedCompletionReportsOnlyToItsOwnStepEvenOnCacheReuse() = setup(object {
        val api = ChecksApi(rejectPatch = 429)
        val build = consumer(dir, api)
        val summaries = listOf(dir.resolve("first.md"), dir.resolve("second.md"))
    }) exercise {
        summaries.map { build.withSummary(it).build() }
    } verifyAnd { results ->
        results.last().output.contains("Reusing configuration cache").assertIsEqualTo(true)
        api.requests.map { it.route }.assertIsEqualTo(listOf("POST ", "PATCH /1", "POST ", "PATCH /3"))
        api.requests.filter { it.route.startsWith("PATCH") }.map { it.field("conclusion") }
            .assertIsEqualTo(listOf("success", "success"))
        results.zip(listOf(1, 3)).forEachIndexed { index, (result, id) ->
            val error = "GitHub Checks stopped (HTTP 429), check run $id. Check checks:write and rate limits before retrying."
            result.output.lines().filter { it.contains("GitHub Checks stopped") }.assertIsEqualTo(listOf("ERROR: $error"))
            summaries[index].readLines().filter(String::isNotBlank).assertIsEqualTo(listOf("- $error"))
            result.output.contains("fixture-token").assertIsEqualTo(false)
            result.output.contains("private response").assertIsEqualTo(false)
        }
    } teardown { api.close() }

    @Test
    fun syntheticWarningFailsAnOtherwisePassingBuildOnlyWhenWarningsAreErrors() = setup(object {
        val api = ChecksApi()
        val build = consumer(dir, api).withArguments("warn", "--configuration-cache")
        val strict = build.environment!! + ("GRADLE_CHECKS_WARNINGS_AS_ERRORS" to "true")
    }) {
        addWarnTask("Synthetic warning.")
    } exercise {
        build.build() to build.withEnvironment(strict).buildAndFail()
    } verifyAnd { (lenient, escalated) ->
        lenient.output.contains("WARNING: Synthetic warning.").assertIsEqualTo(true, lenient.output)
        escalated.output.contains("Warnings escalated to errors because GRADLE_CHECKS_WARNINGS_AS_ERRORS is enabled: Synthetic warning.")
            .assertIsEqualTo(true, escalated.output)
    } teardown { api.close() }

    @Test
    fun normalRunWarnsOnStdout() = setup(object {
        val api = ChecksApi()
        val build = consumer(dir, api)
    }) {
        addWarnTask("Synthetic warning.")
    } exercise {
        build.withArguments("warn").buildCapturingStreams()
    } verifyAnd { normal ->
        normal.stdout.lines().filter { "Synthetic warning" in it }.assertIsEqualTo(listOf("WARNING: Synthetic warning."), normal.stdout)
        normal.stderr.assertIsEqualTo("")
    } teardown { api.close() }

    @Test
    fun quietRunWarnsOnlyOnStderr() = setup(object {
        val api = ChecksApi()
        val build = consumer(dir, api)
    }) {
        addWarnTask("Synthetic warning.")
    } exercise {
        build.withArguments("warn", "-q").buildCapturingStreams()
    } verifyAnd { quiet ->
        quiet.assertIsEqualTo(Streams(stdout = "", stderr = "WARNING: Synthetic warning.\n"))
    } teardown { api.close() }

    // Groovy reaches the plugin's internal service, so no production warning is needed.
    private fun addWarnTask(message: String) = dir.resolve("build.gradle").appendText(
        """

        def checks = gradle.sharedServices.registrations.getByName('githubChecks').service
        tasks.register('warn') { doLast { checks.get().warnings.report('$message') } }
        """.trimIndent(),
    )

    @Test
    fun rejectedRequestIsANonBlockingErrorEvenWhenWarningsAreErrors() = setup(object {
        val api = ChecksApi(rejectPost = 403)
        val summary = dir.resolve("summary.md").apply { writeText("Previous report") }
        val build = consumer(dir, api).withSummary(summary)
        val strict = build.environment!! + ("GRADLE_CHECKS_WARNINGS_AS_ERRORS" to "true")
    }) exercise {
        build.withEnvironment(strict).build()
    } verifyAnd { result ->
        val error = "GitHub Checks stopped (HTTP 403). Check checks:write and rate limits before retrying."
        result.output.lines().filter { it.contains("GitHub Checks stopped") }.assertIsEqualTo(listOf("ERROR: $error"))
        summary.readLines().assertIsEqualTo(listOf("Previous report", "- $error"))
    } teardown { api.close() }

    @Test
    fun rejectedCreateOutsideActionsOnlyLogsTheErrorWithoutClaimingARunId() = setup(object {
        val api = ChecksApi(rejectPost = 429)
        val summary = dir.resolve("summary.md").apply { writeText("Unrelated report") }
        val build = consumer(dir, api).withSummary(summary)
        val outsideActions = build.environment!! - "GITHUB_ACTIONS" + mapOf(
            "GRADLE_CHECKS_REPOSITORY" to "example/project",
            "GRADLE_CHECKS_SHA" to sha,
        )
    }) exercise {
        build.withEnvironment(outsideActions).build()
    } verifyAnd { result ->
        api.requests.map { it.route }.assertIsEqualTo(listOf("POST "))
        summary.readText().assertIsEqualTo("Unrelated report")
        result.output.lines().filter { it.contains("GitHub Checks stopped") }
            .assertIsEqualTo(listOf("ERROR: GitHub Checks stopped (HTTP 429). Check checks:write and rate limits before retrying."))
        result.output.contains("fixture-token").assertIsEqualTo(false)
        result.output.contains("private response").assertIsEqualTo(false)
    } teardown { api.close() }

    @Test
    fun rejectedFinalUpdateIdentifiesTheRunAndPreservesTheBuildFailure() = setup(object {
        val api = ChecksApi(rejectPatch = 404)
        val build = consumer(dir, api).withArguments("--configuration-cache", "broken")
        init {
            dir.resolve("build.gradle").appendText("\ntasks.register('broken') { doLast { throw new GradleException('original failure') } }")
        }
    }) exercise {
        build.buildAndFail()
    } verifyAnd { result ->
        api.requests.map { it.route }.assertIsEqualTo(listOf("POST ", "PATCH /1"))
        api.requests.last().field("conclusion").assertIsEqualTo("failure")
        result.output.contains("original failure").assertIsEqualTo(true)
        result.output.lines().filter { it.contains("GitHub Checks stopped") }
            .assertIsEqualTo(listOf("ERROR: GitHub Checks stopped (HTTP 404), check run 1. Check credentials, repository and SHA."))
    } teardown { api.close() }

    @Test
    fun explicitTargetReceivesFailureWithoutBuildSecrets() = setup(object {
        val api = ChecksApi()
        val build = consumer(dir, api).withEnvironment(
            System.getenv() + mapOf(
                "GITHUB_ACTIONS" to "false",
                "GITHUB_REPOSITORY" to "wrong/repo",
                "GITHUB_SHA" to "b".repeat(40),
                "GRADLE_CHECKS_REPOSITORY" to "example/project",
                "GRADLE_CHECKS_SHA" to sha,
                "GRADLE_CHECKS_API" to api.url,
                "GRADLE_CHECKS_TOKEN" to "fixture-token",
            ),
        ).withArguments("--configuration-cache", "broken")
        init {
            dir.resolve("build.gradle").appendText("\ntasks.register('broken') { doLast { throw new GradleException('private failure') } }")
        }
    }) exercise {
        build.buildAndFail()
    } verifyAnd { result ->
        result.output.contains("private failure").assertIsEqualTo(true)
        api.requests.first().field("head_sha").assertIsEqualTo(sha)
        api.requests.last().field("conclusion").assertIsEqualTo("failure")
        api.requests.last().running().assertIsEqualTo(emptySet())
        api.requests.last().summary().contains(":broken — failed").assertIsEqualTo(true)
        api.requests.last().summary().contains("private failure").assertIsEqualTo(false)
    } teardown { api.close() }

    @Test
    fun parallelCompositeShowsOnlyTasksStillRunning() = setup(object {
        val tasks = TaskSequence(
            finishOrder = listOf(":left:work", ":right:work"),
            prerequisites = listOf(":left:begin", ":right:begin", ":other:prepare"),
        )
        val api = tasks.api
        val build = liveConsumer(dir, api).withArguments("--configuration-cache", "--parallel", "--max-workers=3", "work")
        init {
            dir.resolve("settings.gradle").appendText("\ninclude 'left', 'right'\nincludeBuild 'other'")
            val other = dir.resolve("other").apply { mkdir() }
            other.resolve("settings.gradle").writeText("rootProject.name='other'")
            other.resolve("build.gradle").writeText("tasks.register('prepare') { doLast { println 'private output' } }")
            dir.resolve("build.gradle").appendText(
                """
                |
                |subprojects {
                |    tasks.register('begin') { doLast { println 'private output' } }
                |    tasks.register('work') {
                |        dependsOn 'begin', gradle.includedBuild('other').task(':prepare')
                |        doLast { ${tasks.awaitTurn()} }
                |    }
                |}
                """.trimMargin(),
            )
            listOf("left", "right").forEach { dir.resolve(it).mkdir() }
        }
    }) exercise {
        build.build()
    } verifyAnd {
        val (update, survivor) = api.checks.single().snapshots
        update.route.assertIsEqualTo("PATCH /1")
        survivor.route.assertIsEqualTo("PATCH /1")
        val summary = update.summary()
        tasks.prerequisites.forEach {
            summary.contains("$it — executed").assertIsEqualTo(true)
        }
        update.running().assertIsEqualTo(setOf(":left:work", ":right:work"))
        survivor.running().assertIsEqualTo(setOf(":right:work"))
        survivor.summary().contains(":left:work — executed").assertIsEqualTo(true)
        api.requests.last().running().assertIsEqualTo(emptySet())
        val final = api.requests.last().summary()
        final.contains("5 tasks finished").assertIsEqualTo(true)
        final.contains(":right:work — executed").assertIsEqualTo(true)
        final.contains(":left:work — executed").assertIsEqualTo(true)
        final.contains("private output").assertIsEqualTo(false)
    } teardown { api.close() }

    @Test
    fun includedWorkSharesOneCheckWithSameNamedRootWorkOnFreshAndReusedGraphs() = setup(object {
        val tasks = TaskSequence(finishOrder = listOf(":other:work", ":work"))
        val api = tasks.api
        val build = liveConsumer(dir, api).withArguments("--configuration-cache", "--parallel", "--max-workers=3", "allWork")

        fun work(path: String) = """
            tasks.register('work') {
                doLast { ${tasks.awaitTurn(path)} }
            }
        """.trimIndent()

        init {
            dir.resolve("settings.gradle").appendText("\nincludeBuild 'other'")
            val other = dir.resolve("other").apply { mkdir() }
            other.resolve("settings.gradle").writeText("rootProject.name='other'")
            other.resolve("build.gradle").writeText(work(":other:work"))
            dir.resolve("build.gradle").appendText(
                "\n" + work(":work") +
                    "\ntasks.register('allWork') { dependsOn 'work', gradle.includedBuild('other').task(':work') }",
            )
        }
    }) exercise {
        listOf(build.build(), build.build())
    } verifyAnd { results ->
        results.last().output.contains("Reusing configuration cache").assertIsEqualTo(true)
        api.checks.size.assertIsEqualTo(2)
        api.checks.forEach { check ->
            check.updates.map { it.route }.distinct().assertIsEqualTo(listOf("PATCH /${check.id}"))
            check.snapshots.size.assertIsEqualTo(2)
            val (overlap, survivor) = check.snapshots
            val final = check.updates.last()
            final.field("status").assertIsEqualTo("completed")
            check.updates.dropLast(1).all { it.field("status") == "in_progress" }.assertIsEqualTo(true)
            overlap.running().assertIsEqualTo(setOf(":work", ":other:work"))
            survivor.running().assertIsEqualTo(setOf(":work"))
            survivor.summary().contains(":other:work — executed").assertIsEqualTo(true)
            final.running().assertIsEqualTo(emptySet())
            final.summary().startsWith("3 tasks finished").assertIsEqualTo(true)
            final.field("conclusion").assertIsEqualTo("success")
        }
    } teardown { api.close() }

    @Test
    fun eachInvocationOwnsItsCheckEvenOnCacheReuse() = setup(object {
        val api = ChecksApi()
        val build = consumer(dir, api)
    }) exercise {
        build.build()
        build.build()
    } verifyAnd { result ->
        result.output.contains("Reusing configuration cache").assertIsEqualTo(true)
        api.requests.map { it.route }.assertIsEqualTo(listOf("POST ", "PATCH /1", "POST ", "PATCH /3"))
        api.requests.map { it.field("status") }.assertIsEqualTo(listOf("in_progress", "completed", "in_progress", "completed"))
        val creates = api.requests.filter { it.route == "POST " }
        creates.map { it.field("external_id") }.distinct().size.assertIsEqualTo(2)
        creates.map { it.field("head_sha") }.assertIsEqualTo(listOf(sha, sha))
        api.requests.last().field("conclusion").assertIsEqualTo("success")
        api.requests.last().summary().startsWith("1 task finished · ").assertIsEqualTo(true)
        api.requests.all { it.authorized }.assertIsEqualTo(true)
    } teardown { api.close() }
}

/** What a caller can redirect separately. TestKit's own output merges the streams. */
private data class Streams(val stdout: String, val stderr: String)

private fun GradleRunner.buildCapturingStreams(): Streams {
    val stdout = StringWriter()
    val stderr = StringWriter()
    forwardStdOutput(stdout).forwardStdError(stderr).build()
    return Streams("$stdout", "$stderr")
}

private val sha = "a".repeat(40)

private fun GradleRunner.withSummary(file: File) = withEnvironment(environment!! + ("GITHUB_STEP_SUMMARY" to file.path))

private fun liveConsumer(dir: File, api: ChecksApi) = consumer(dir, api).also {
    dir.resolve("build.gradle").appendText("\ngradle.sharedServices.registrations.getByName('githubChecks').parameters.updateIntervalMillis.set(50L)")
}

private fun consumer(dir: File, api: ChecksApi): GradleRunner {
    dir.resolve("settings.gradle").writeText("rootProject.name='consumer'")
    dir.resolve("build.gradle").writeText("plugins { id 'com.zegreatrob.tools.github-checks' }")
    return GradleRunner.create().withProjectDir(dir).withPluginClasspath()
        .withEnvironment(System.getenv() - "GITHUB_STEP_SUMMARY" + api.environment)
        .withArguments("--configuration-cache", "help")
}

private data class Request(val route: String, val body: JsonObject, val authorized: Boolean) {
    fun finished() = summary().lineSequence().first { it.matches(Regex("""\d+ tasks? finished .*""")) }.substringBefore(" ").toInt()
    fun running() = summary().substringAfter("### Running now\n", "").substringBefore("\n\n")
        .lines().filter { it.startsWith("- `") }.map { it.substringAfter('`').substringBefore('`') }.toSet()

    fun summary() = body.getValue("output").jsonObject.getValue("summary").jsonPrimitive.content
    fun field(name: String) = body.getValue(name).jsonPrimitive.content
}

private class RecordedCheck(val id: Int) {
    val updates = CopyOnWriteArrayList<Request>()
    val snapshots = CopyOnWriteArrayList<Request>()
}

private class ChecksApi(
    rejectPost: Int? = null,
    rejectPatch: Int? = null,
    holdResponse: Boolean = false,
    onLiveUpdate: (RecordedCheck, Request) -> Unit = { _, _ -> },
) {
    private val release = CountDownLatch(if (holdResponse) 1 else 0)

    @Volatile var responseReleased = false
    val requests = CopyOnWriteArrayList<Request>()
    val checks = CopyOnWriteArrayList<RecordedCheck>()
    val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    val url = "http://127.0.0.1:${server.address.port}"
    val environment = mapOf(
        "GITHUB_ACTIONS" to "true",
        "GITHUB_REPOSITORY" to "example/project",
        "GITHUB_SHA" to sha,
        "GRADLE_CHECKS_TOKEN" to "fixture-token",
        "GRADLE_CHECKS_API" to url,
        // CI enables this for its own build. Fixture builds must not inherit it.
        "GRADLE_CHECKS_WARNINGS_AS_ERRORS" to "false",
    )

    init {
        val path = "/repos/example/project/check-runs"
        server.createContext(path) { exchange ->
            val method = exchange.requestMethod
            val body = Json.parseToJsonElement(exchange.requestBody.reader().readText()).jsonObject
            val request = Request(
                "$method ${exchange.requestURI.path.removePrefix(path)}",
                body,
                exchange.requestHeaders.getFirst("Authorization") == "Bearer fixture-token",
            )
            requests.add(request)
            if (method == "POST") {
                checks.add(RecordedCheck(requests.size))
            } else {
                checks.last().updates.add(request)
                if (request.field("status") == "in_progress") onLiveUpdate(checks.last(), request)
            }
            release.await(10, TimeUnit.SECONDS)
            responseReleased = true
            val rejection = if (method == "POST") rejectPost else rejectPatch
            val response = (if (rejection == null) """{"id":${requests.size}}""" else "private response fixture-token").toByteArray()
            exchange.sendResponseHeaders(rejection ?: if (method == "POST") 201 else 200, response.size.toLong())
            exchange.responseBody.use { it.write(response) }
        }
        server.start()
    }

    fun close() {
        release.countDown()
        server.stop(0)
    }
}

private class TaskSequence(
    private val finishOrder: List<String>,
    val prerequisites: List<String> = emptyList(),
) {
    private val waiting = mutableMapOf<String, HttpExchange>()
    private var skipInFlightUpdate = false
    val api = ChecksApi(onLiveUpdate = ::releaseNext)

    init {
        api.server.createContext("/await/") { exchange ->
            waiting[exchange.requestURI.path.removePrefix("/await/")] = exchange
            skipInFlightUpdate = true
        }
    }

    fun awaitTurn(path: String = "\$path") = """
        new URL("${api.url}/await/$path").getText(connectTimeout: 5000, readTimeout: 5000)
    """.trimIndent()

    private fun releaseNext(check: RecordedCheck, update: Request) {
        // The first PATCH after a task arrives may already have been in flight.
        if (skipInFlightUpdate) {
            skipInFlightUpdate = false
            return
        }
        if (waiting.isEmpty()) return
        val released = check.snapshots.size
        val remaining = finishOrder.drop(released)
        if (waiting.keys != remaining.toSet()) return
        if (update.finished() != prerequisites.size + released) return
        val task = checkNotNull(waiting.remove(remaining.first()))
        check.snapshots.add(update)
        task.sendResponseHeaders(200, -1)
        task.close()
    }
}
