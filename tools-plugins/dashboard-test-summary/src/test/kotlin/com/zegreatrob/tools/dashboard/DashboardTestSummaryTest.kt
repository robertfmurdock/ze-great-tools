package com.zegreatrob.tools.dashboard

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.TaskOutcome
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test

class DashboardTestSummaryTest {
    @TempDir
    lateinit var directory: File

    private val runId = 42L
    private val runAttempt = 2
    private val headSha = "abc"

    @Test
    fun `writes workflow identity and aggregated testcase outcomes`() = setup(object {
        val expected = summaryJson(total = 5, passed = 1, failed = 2, skipped = 2)
        val build = fixture(
            """
            dashboardTestSummary.reports.from(files("first.xml", "second.xml"))
            """.trimIndent() + "\n",
        )
    }) exercise {
        build.build()
    } verify {
        summary().assertIsEqualTo(expected)
    }

    @Test
    fun `writes counts without workflow identity outside GitHub Actions`() = setup(object {
        val expected = buildJsonObject {
            put("schemaVersion", 1)
            put("total", 5)
            put("passed", 1)
            put("failed", 2)
            put("skipped", 2)
        }
        val build = fixture(
            "dashboardTestSummary.reports.from(files(\"first.xml\", \"second.xml\"))\n",
            githubEnvironment = false,
        )
    }) exercise {
        build.build()
    } verify {
        summary().assertIsEqualTo(expected)
    }

    @Test
    fun `counts shared once and refreshes renamed build counts on cache reuse`() = checkComposite(isolated = false)

    @Test
    fun `counts shared once and refreshes renamed build counts on cache reuse under isolation`() = checkComposite(isolated = true)

    private fun checkComposite(isolated: Boolean) = setup(object {
        val build = composite(isolated)
        val renamedBuildReport = directory.resolve("left/report.xml")
        val expected = summaryJson(total = 5, passed = 4, failed = 0, skipped = 1)
    }) exercise {
        val fresh = build.build()
        val firstSummary = summary()
        renamedBuildReport.writeText(
            """<testsuite><testcase name="changed"><failure/></testcase></testsuite>""",
        )
        Triple(fresh, firstSummary, build.build())
    } verify { (fresh, firstSummary, result) ->
        fresh.output.contains("Configuration cache entry stored.").assertIsEqualTo(true)
        firstSummary.assertIsEqualTo(expected)
        result.output.contains("Reusing configuration cache.").assertIsEqualTo(true)
        result.task(":dashboardTestSummary")
            ?.outcome
            .assertIsEqualTo(TaskOutcome.SUCCESS)
        summary().assertIsEqualTo(summaryJson(total = 5, passed = 3, failed = 1, skipped = 1))
    }

    @Test
    fun `a failing included test contributes its XML while the build fails`() = setup(object {
        val build = compositeWithProducer(testBody = "org.junit.Assert.fail(\"expected assertion failure\");")
        val expected = summaryJson(total = 2, passed = 1, failed = 1, skipped = 0)
    }) exercise {
        build.buildAndFail()
    } verify { result ->
        result.output.contains(":producer:sub:test FAILED").assertIsEqualTo(true)
        summary().assertIsEqualTo(expected)
    }

    @Test
    fun `a producer crash leaves no summary from an earlier attempt`() = setup(object {
        val build = compositeWithProducer(testConfiguration = """doFirst { error("runner crashed before writing XML") }""")
        val previousSummary = directory.resolve("build/dashboard/test-summary.json").apply {
            parentFile.mkdirs()
            writeText(summaryJson(total = 9, passed = 9, failed = 0, skipped = 0, attempt = 1).toString())
        }
        val previousXml = directory.resolve("producer/sub/build/custom-junit/TEST-old.xml").apply {
            parentFile.mkdirs()
            writeText("""<testsuite><testcase name="old"/></testsuite>""")
        }
    }) exercise {
        build.buildAndFail()
    } verify { result ->
        result.output.contains("runner crashed before writing XML").assertIsEqualTo(true)
        previousSummary.exists().assertIsEqualTo(false)
    }

    @Test
    fun `runs the XML producer but skips the rehearsal and its stale XML`() = setup(object {
        val project = directory.resolve("producer/sub")
        val build = compositeWithProducer().apply {
            project.resolve("build.gradle.kts").appendText(
                "\n" + """
                tasks.register<Test>("rehearsal") {
                    testClassesDirs = sourceSets["test"].output.classesDirs
                    classpath = sourceSets["test"].runtimeClasspath
                    reports.junitXml.required.set(false)
                }
                """.trimIndent(),
            )
        }
        val staleXml = project.resolve("build/test-results/rehearsal/TEST-stale.xml").apply {
            parentFile.mkdirs()
            writeText("""<testsuite><testcase name="stale"/></testsuite>""")
        }
    }) exercise {
        build.build()
    } verify { result ->
        result.task(":producer:sub:test")
            ?.outcome
            .assertIsEqualTo(TaskOutcome.SUCCESS)
        result.task(":producer:sub:rehearsal").assertIsEqualTo(null)
        summary().assertIsEqualTo(summaryJson(total = 2, passed = 2, failed = 0, skipped = 0))
    }

    private fun compositeWithProducer(
        testBody: String = "",
        testConfiguration: String = "",
    ): GradleRunner {
        settings(directory, "fixture", """includeBuild("producer")""")
        report(directory)
        val producer = directory.resolve("producer")
        settings(producer, "producer", """include("sub")""")
        producer.resolve("build.gradle.kts").writeText("""plugins { id("com.zegreatrob.tools.dashboard-test-summary") }""")
        javaTest(producer.resolve("sub"), testBody, testConfiguration)
        includeCounts("producer")
        return runner(isolated = true)
    }

    private fun composite(isolated: Boolean): GradleRunner {
        settings(
            directory,
            "fixture",
            """
            include("sub")
            includeBuild("left") { name = "renamed" }
            includeBuild("right")
            includeBuild("shared")
            """.trimIndent(),
        )
        report(directory)
        javaTest(directory.resolve("sub"), applyPlugin = isolated)
        for (name in listOf("left", "right")) {
            val child = directory.resolve(name)
            settings(child, name, """includeBuild("../shared")""")
            report(child)
        }
        val shared = directory.resolve("shared")
        settings(shared, "shared")
        report(shared, """<testcase name="shared"><skipped/></testcase>""")
        val empty = directory.resolve("empty")
        settings(empty, "empty")
        empty.resolve("build.gradle.kts").writeText("""group = "example"""".trimIndent())
        includeCounts("renamed", "right", "shared")
        return runner(isolated = isolated)
    }

    private fun includeCounts(vararg names: String) {
        directory.resolve("build.gradle.kts").appendText(
            """
            dashboardTestSummary {
                listOf(${names.joinToString { "\"$it\"" }}).forEach { name ->
                    val participant = gradle.includedBuild(name)
                    includedCounts.from(
                        files(participant.projectDir.resolve("build/dashboard/build-test-counts.json"))
                            .builtBy(participant.task(":dashboardTestSummaryCounts")),
                    )
                }
            }
            """.trimIndent(),
        )
    }

    private fun report(project: File, cases: String = """<testcase name="passes"/>""") {
        project.resolve("build.gradle.kts").writeText(
            """
            plugins { id("com.zegreatrob.tools.dashboard-test-summary") }
            group = "example"
            dashboardTestSummary.reports.from(files("report.xml"))
            """.trimIndent() + "\n",
        )
        project.resolve("report.xml").writeText("<testsuite>$cases</testsuite>")
    }

    private fun javaTest(project: File, testBody: String = "", testConfiguration: String = "", applyPlugin: Boolean = true) {
        project.mkdirs()
        project.resolve("build.gradle.kts").writeText(
            """
            plugins {
                ${if (applyPlugin) """id("com.zegreatrob.tools.dashboard-test-summary")""" else ""}
                java
            }
            group = "example"
            repositories { mavenCentral() }
            dependencies { testImplementation("junit:junit:4.13.2") }
            tasks.test {
                useJUnit()
                reports.junitXml.outputLocation.set(layout.buildDirectory.dir("custom-junit"))
                $testConfiguration
            }
            """.trimIndent(),
        )
        val source = project.resolve("src/test/java/EvidenceTest.java")
        source.parentFile.mkdirs()
        source.writeText(
            """
            public class EvidenceTest {
                @org.junit.Test public void producesEvidence() { $testBody }
            }
            """.trimIndent(),
        )
    }

    private fun settings(project: File, name: String, script: String = "") {
        project.mkdirs()
        project.resolve("settings.gradle.kts").writeText(
            """
            rootProject.name = "$name"
            """.trimIndent() + "\n" + script,
        )
    }

    private fun fixture(buildScript: String, githubEnvironment: Boolean = true): GradleRunner {
        settings(directory, "fixture")
        directory.resolve("build.gradle.kts").writeText(
            "plugins { id(\"com.zegreatrob.tools.dashboard-test-summary\") }\n$buildScript",
        )
        directory.resolve("first.xml").writeText(
            """<testsuite tests="99"><testcase/><testcase><error/></testcase><testcase><skipped/></testcase></testsuite>""",
        )
        directory.resolve("second.xml").writeText(
            """<testsuites><testsuite><testcase><failure/></testcase><testcase><property name="skip"/></testcase></testsuite></testsuites>""",
        )
        return runner(githubEnvironment)
    }

    private fun runner(githubEnvironment: Boolean = true, isolated: Boolean = false) = GradleRunner.create()
        .withProjectDir(directory)
        .withPluginClasspath()
        .withEnvironment(
            (System.getenv() - setOf("GITHUB_ACTIONS", "GITHUB_RUN_ID", "GITHUB_RUN_ATTEMPT", "GITHUB_SHA")) + if (githubEnvironment) mapOf(
                "GITHUB_ACTIONS" to "true",
                "GITHUB_RUN_ID" to runId.toString(),
                "GITHUB_RUN_ATTEMPT" to runAttempt.toString(),
                "GITHUB_SHA" to headSha,
            ) else emptyMap(),
        )
        .withArguments(
            "dashboardTestSummary",
            "--continue",
            "--configuration-cache",
            "--configuration-cache-problems=fail",
            "--console=plain",
            if (isolated) "--isolated-projects" else "--no-isolated-projects",
        )

    private fun summaryJson(total: Int, passed: Int, failed: Int, skipped: Int, attempt: Int = runAttempt) = buildJsonObject {
        put("schemaVersion", 1)
        put("runId", runId)
        put("runAttempt", attempt)
        put("headSha", headSha)
        put("total", total)
        put("passed", passed)
        put("failed", failed)
        put("skipped", skipped)
    }

    private fun summary() = Json.parseToJsonElement(directory.resolve("build/dashboard/test-summary.json").readText())
}
