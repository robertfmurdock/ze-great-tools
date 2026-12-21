package com.zegreatrob.tools.checks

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
import java.net.InetSocketAddress
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.test.Test

class ChecksTest {
    @TempDir lateinit var dir: File

    @Test
    fun firstTaskIsVisibleOnCacheReuseWithoutChangingOtherOutcomes() = setup(object {
        val api = ChecksApi()
        val build = consumer(dir, api).withArguments("--configuration-cache", "first", "empty", "skipMe", "generate")
        init {
            dir.resolve("build.gradle").appendText(
                """
                |
                |tasks.register('first') {
                |    def marker = file('warm')
                |    doLast {
                |        if (marker.exists()) Thread.sleep(12500)
                |        marker.text = 'ready'
                |    }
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
        val live = api.requests.single { it.route == "PATCH /3" && it.field("status") == "in_progress" }
        live.running().assertIsEqualTo(setOf(":first"))
        live.summary().substringAfter("\n\n").substringBefore(" · ").assertIsEqualTo("0 tasks finished")
        result.task(":empty")?.outcome.assertIsEqualTo(TaskOutcome.UP_TO_DATE)
        result.task(":skipMe")?.outcome.assertIsEqualTo(TaskOutcome.SKIPPED)
        result.task(":generate")?.outcome.assertIsEqualTo(TaskOutcome.UP_TO_DATE)
        api.requests.last().running().assertIsEqualTo(emptySet())
    } teardown { api.close() }

    @Test
    fun slowEndpointTimesOutWithoutFailingTheBuild() = setup(object {
        val api = ChecksApi(holdResponse = true)
        val build = consumer(dir, api)
    }) exercise {
        build.build()
    } verifyAnd { result ->
        api.requests.map { it.route }.assertIsEqualTo(listOf("POST "))
        api.responseReleased.assertIsEqualTo(false)
        result.output.contains("timed out").assertIsEqualTo(true)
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
        val client = ChecksClient.fromEnvironment(api.environment) ?: error("Invalid fixture environment")
        val warnings = mutableListOf<String>()
        val run = CheckRun(client, Activity(), warnings::add)
    }) exercise {
        run.create()
        run.update()
        run.update()
        run.update("success")
    } verifyAnd {
        api.requests.map { it.route }.assertIsEqualTo(listOf("POST ", "PATCH /1"))
        api.requests.last().field("status").assertIsEqualTo("in_progress")
        warnings.assertIsEqualTo(listOf("GitHub Checks stopped (HTTP 429), check run 1. Check checks:write and rate limits before retrying."))
    } teardown { api.close() }

    @Test
    fun rejectedCompletionWarnsOnlyForItsOwnRunEvenOnCacheReuse() = setup(object {
        val api = ChecksApi(rejectPatch = 429)
        val build = consumer(dir, api)
    }) exercise {
        listOf(build.build(), build.build())
    } verifyAnd { results ->
        results.last().output.contains("Reusing configuration cache").assertIsEqualTo(true)
        api.requests.map { it.route }.assertIsEqualTo(listOf("POST ", "PATCH /1", "POST ", "PATCH /3"))
        api.requests.filter { it.route.startsWith("PATCH") }.map { it.field("conclusion") }
            .assertIsEqualTo(listOf("success", "success"))
        results.zip(listOf(1, 3)).forEach { (result, id) ->
            result.output.lines().filter { it.contains("GitHub Checks stopped") }
                .assertIsEqualTo(listOf("GitHub Checks stopped (HTTP 429), check run $id. Check checks:write and rate limits before retrying."))
            result.output.contains("fixture-token").assertIsEqualTo(false)
            result.output.contains("private response").assertIsEqualTo(false)
        }
    } teardown { api.close() }

    @Test
    fun rejectedCreateStopsReportingWithoutClaimingARunId() = setup(object {
        val api = ChecksApi(rejectPost = 429)
        val build = consumer(dir, api)
    }) exercise {
        build.build()
    } verifyAnd { result ->
        api.requests.map { it.route }.assertIsEqualTo(listOf("POST "))
        result.output.lines().filter { it.contains("GitHub Checks stopped") }
            .assertIsEqualTo(listOf("GitHub Checks stopped (HTTP 429). Check checks:write and rate limits before retrying."))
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
            .assertIsEqualTo(listOf("GitHub Checks stopped (HTTP 404), check run 1. Check credentials, repository and SHA."))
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
        val api = ChecksApi()
        val build = consumer(dir, api).withArguments("--configuration-cache", "--parallel", "--max-workers=3", "work")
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
                |        doLast {
                |            println "started " + path + " " + System.currentTimeMillis()
                |            Thread.sleep(path == ':left:work' ? 12500 : 22500)
                |            println "ended " + path + " " + System.currentTimeMillis()
                |        }
                |    }
                |}
                """.trimMargin(),
            )
            listOf("left", "right").forEach { dir.resolve(it).mkdir() }
        }
    }) exercise {
        build.build()
    } verifyAnd { result ->
        val live = api.requests.filter { it.route == "PATCH /1" && it.field("status") == "in_progress" }
        live.size.assertIsEqualTo(2)
        val update = live.first()
        listOf(":left:work", ":right:work").forEach { task ->
            val start = result.output.substringAfter("started $task ").lineSequence().first().toLong()
            val end = result.output.substringAfter("ended $task ").lineSequence().first().toLong()
            (update.received in start..end).assertIsEqualTo(true)
            (live.last().received in start..end).assertIsEqualTo(task == ":right:work")
        }
        val summary = update.summary()
        listOf(":left:begin", ":right:begin", ":other:prepare").forEach {
            summary.contains("$it — executed").assertIsEqualTo(true)
        }
        update.running().assertIsEqualTo(setOf(":left:work", ":right:work"))
        live.last().running().assertIsEqualTo(setOf(":right:work"))
        live.last().summary().contains(":left:work — executed").assertIsEqualTo(true)
        api.requests.last().running().assertIsEqualTo(emptySet())
        val final = api.requests.last().summary()
        final.contains("5 tasks finished").assertIsEqualTo(true)
        final.contains(":right:work — executed").assertIsEqualTo(true)
        final.contains(":left:work — executed").assertIsEqualTo(true)
        final.contains("private output").assertIsEqualTo(false)
    } teardown { api.close() }

    @Test
    fun includedWorkSharesOneCheckWithSameNamedRootWorkOnFreshAndReusedGraphs() = setup(object {
        val api = ChecksApi()
        val build = consumer(dir, api).withArguments("--configuration-cache", "--parallel", "--max-workers=3", "allWork")

        fun work(path: String, duration: Int) = """
            tasks.register('work') {
                doLast {
                    println "started $path " + System.currentTimeMillis()
                    Thread.sleep($duration)
                    println "ended $path " + System.currentTimeMillis()
                }
            }
        """.trimIndent()

        init {
            dir.resolve("settings.gradle").appendText("\nincludeBuild 'other'")
            val other = dir.resolve("other").apply { mkdir() }
            other.resolve("settings.gradle").writeText("rootProject.name='other'")
            other.resolve("build.gradle").writeText(work(":other:work", 12500))
            dir.resolve("build.gradle").appendText(
                "\n" + work(":work", 22500) +
                    "\ntasks.register('allWork') { dependsOn 'work', gradle.includedBuild('other').task(':work') }",
            )
        }
    }) exercise {
        listOf(build.build(), build.build())
    } verifyAnd { results ->
        results.last().output.contains("Reusing configuration cache").assertIsEqualTo(true)
        api.requests.size.assertIsEqualTo(8)
        results.forEachIndexed { index, result ->
            val requests = api.requests.chunked(4)[index]
            val patch = "PATCH /${index * 4 + 1}"
            requests.map { it.route }.assertIsEqualTo(listOf("POST ", patch, patch, patch))
            val (_, overlap, survivor, final) = requests
            listOf(":work", ":other:work").forEach { path ->
                val start = result.output.substringAfter("started $path ").lineSequence().first().toLong()
                val end = result.output.substringAfter("ended $path ").lineSequence().first().toLong()
                (overlap.received in start..end).assertIsEqualTo(true)
                (survivor.received in start..end).assertIsEqualTo(path == ":work")
            }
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

private val sha = "a".repeat(40)

private fun consumer(dir: File, api: ChecksApi): GradleRunner {
    dir.resolve("settings.gradle").writeText("rootProject.name='consumer'")
    dir.resolve("build.gradle").writeText("plugins { id 'com.zegreatrob.tools.github-checks' }")
    return GradleRunner.create().withProjectDir(dir).withPluginClasspath()
        .withEnvironment(System.getenv() + api.environment)
        .withArguments("--configuration-cache", "help")
}

private data class Request(val route: String, val body: JsonObject, val authorized: Boolean) {
    val received = System.currentTimeMillis()
    fun running() = summary().substringAfter("### Running now\n", "").substringBefore("\n\n")
        .lines().filter { it.startsWith("- `") }.map { it.substringAfter('`').substringBefore('`') }.toSet()

    fun summary() = body.getValue("output").jsonObject.getValue("summary").jsonPrimitive.content
    fun field(name: String) = body.getValue(name).jsonPrimitive.content
}

private class ChecksApi(rejectPost: Int? = null, rejectPatch: Int? = null, holdResponse: Boolean = false) {
    private val release = CountDownLatch(if (holdResponse) 1 else 0)

    @Volatile var responseReleased = false
    val requests = CopyOnWriteArrayList<Request>()
    private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    val url = "http://127.0.0.1:${server.address.port}"
    val environment = mapOf(
        "GITHUB_ACTIONS" to "true",
        "GITHUB_REPOSITORY" to "example/project",
        "GITHUB_SHA" to sha,
        "GRADLE_CHECKS_TOKEN" to "fixture-token",
        "GRADLE_CHECKS_API" to url,
    )

    init {
        val path = "/repos/example/project/check-runs"
        server.createContext(path) { exchange ->
            val method = exchange.requestMethod
            val body = Json.parseToJsonElement(exchange.requestBody.reader().readText()).jsonObject
            requests.add(
                Request(
                    "$method ${exchange.requestURI.path.removePrefix(path)}",
                    body,
                    exchange.requestHeaders.getFirst("Authorization") == "Bearer fixture-token",
                ),
            )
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
