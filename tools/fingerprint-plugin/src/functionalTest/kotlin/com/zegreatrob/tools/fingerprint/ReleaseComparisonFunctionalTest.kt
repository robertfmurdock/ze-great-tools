package com.zegreatrob.tools.fingerprint

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.TaskOutcome
import org.junit.jupiter.api.Test
import java.io.File

class ReleaseComparisonFunctionalTest : FingerprintFunctionalTestBase() {
    @Test
    fun compatibleUpgradeSkipsReleaseUntilOnlyTheJavascriptManifestChanges() = setup(object {
        val bin = projectDir("bin")
        val js = projectDir("javascript")
        val manifest = js.resolve("contents.json")
        val output = fileUnderProject("output")
        fun compare() = githubRunner(bin, fileUnderProject("env"), output).withArguments(
            ":compareRelease",
            "--github",
            "-PfingerprintReleaseDecision=true",
            "-Pversion=12.9.3",
            "-Dtest.plugin.version=6.1.0",
            "--configuration-cache",
            "--no-watch-fs",
        )
    }) {
        javascriptBuild()
        manifest.writeText("{}")
        writeJavascriptRelease()
    } exercise {
        val first = compare().build()
        val unchanged = output.readLines()
        output.writeText("")
        manifest.writeText("""{"readme":"new"}""")
        val changed = compare().build()
        Triple(first, unchanged, changed)
    } verify { (first, unchanged, changed) ->
        unchanged.assertIsEqualTo(listOf("decision=unchanged"), first.output)
        changed.output.contains("Reusing configuration cache").assertIsEqualTo(true, changed.output)
        output.readLines().assertIsEqualTo(listOf("decision=changed"), changed.output)
    }

    @Test
    fun explicitVersionMatchingThePluginIsStillCallerOwned() = setup(object {
        val bin = projectDir("bin")
        val output = fileUnderProject("output")
    }) {
        javascriptBuild("tasks.generateFingerprint { pluginVersion.set(pluginVersion.get()) }")
        writeJavascriptRelease()
    } exercise {
        githubRunner(bin, fileUnderProject("env"), output).withArguments(
            ":compareRelease",
            "--github",
            "-PfingerprintReleaseDecision=true",
            "-Pversion=12.9.3",
            "-Dtest.plugin.version=6.1.0",
            "--configuration-cache",
            "--no-watch-fs",
        ).buildAndFail()
    } verify { result ->
        result.output.contains("cannot be changed any further").assertIsEqualTo(true, result.output)
        output.exists().assertIsEqualTo(false)
    }

    @Test
    fun missingRequestedRecordStopsEvenARealChangeBeforeExport() = setup(object {
        val bin = projectDir("bin")
        val output = fileUnderProject("output")
        val stage = projectDir("stage")
    }) {
        javascriptBuild()
        writeProjectFile("javascript/contents.json", """{"readme":"changed"}""")
        writeJavascriptRelease()
    } exercise {
        githubRunner(bin, fileUnderProject("env"), output).withArguments(
            ":compareRelease",
            "--github",
            "--directory=$stage",
            "--stage-asset=publication-versions.tsv",
            "-PfingerprintReleaseDecision=true",
            "-Pversion=12.9.3",
            "-Dtest.plugin.version=6.1.0",
        ).buildAndFail()
    } verify { result ->
        result.output.contains("Restore the complete, original publication-versions.tsv").assertIsEqualTo(true, result.output)
        output.exists().assertIsEqualTo(false)
    }

    @Test
    fun changedJavascriptCannotAuthorizeReleaseAcrossUnknownSemantics() = setup(object {
        val output = fileUnderProject("output")
    }) {
        javascriptBuild()
        writeProjectFile("javascript/contents.json", """{"readme":"changed"}""")
        writeJavascriptRelease(version = "unknown")
    } exercise {
        githubRunner(projectDir("bin"), fileUnderProject("env"), output).withArguments(
            ":compareRelease",
            "--github",
            "-PfingerprintReleaseDecision=true",
            "-Pversion=12.9.3",
            "-Dtest.plugin.version=6.1.0",
        ).buildAndFail()
    } verify { result ->
        result.output.contains("Incompatible Fingerprint versions [unknown, unknown]").assertIsEqualTo(true, result.output)
        output.exists().assertIsEqualTo(false)
    }

    @Test
    fun changedJavascriptCannotAuthorizeReleaseAfterCorruptDownload() = setup(object {
        val output = fileUnderProject("output")
    }) {
        javascriptBuild()
        writeProjectFile("javascript/contents.json", """{"readme":"changed"}""")
        writeJavascriptRelease()
        writeProjectFile("saved/aggregate-fingerprint.txt", "0".repeat(64))
    } exercise {
        githubRunner(projectDir("bin"), fileUnderProject("env"), output).withArguments(
            ":compareRelease",
            "--github",
            "-PfingerprintReleaseDecision=true",
            "-Pversion=12.9.3",
            "-Dtest.plugin.version=6.1.0",
        ).buildAndFail()
    } verify { result ->
        result.output.contains("Restore the complete, original aggregate-fingerprint.txt").assertIsEqualTo(true, result.output)
        output.exists().assertIsEqualTo(false)
    }

    @Test
    fun movingTheSameManifestToAnotherProducerCannotSuppressARelease() = setup(object {
        val output = fileUnderProject("output")
    }) {
        javascriptBuild("""tasks.generateFingerprint { sources.from(file("contents.json")) }""")
        writeProjectFile("contents.json", "{}")
        writeJavascriptRelease()
    } exercise {
        githubRunner(projectDir("bin"), fileUnderProject("env"), output).withArguments(
            ":compareRelease",
            "--github",
            "-PfingerprintReleaseDecision=true",
            "-Pversion=12.9.3",
            "-Dtest.plugin.version=6.1.0",
        ).buildAndFail()
    } verify { result ->
        result.output.contains("Project ownership changed").assertIsEqualTo(true, result.output)
        output.exists().assertIsEqualTo(false)
    }

    private fun javascriptBuild(customization: String = "") {
        writeProject(
            "release",
            """
            plugins { id("com.zegreatrob.tools.fingerprint") }
            fingerprintConfig { includedBuilds = listOf("javascript") }
            $customization
            """,
        )
        settingsFile.appendText("\nincludeBuild(\"javascript\")")
        writeSettings(projectDir("javascript"), "javascript")
        writeProjectFile(
            "javascript/build.gradle.kts",
            """
            plugins { id("com.zegreatrob.tools.fingerprint") }
            tasks.generateFingerprint { sources.from(file("contents.json")) }
            """,
        )
    }

    private fun writeJavascriptRelease(version: String = "6.0.0") {
        // 6.0.0 root and included build with contents.json = {}, default target, no publications.
        writeProjectFile("saved/aggregate-fingerprint.txt", "6c58eb4087f40951c98f971ba709481b414f337de35be5c2fe839344e01a2f08")
        writeProjectFile("saved/aggregate-fingerprint-manifest.log", "pluginVersion|$version|\npluginVersion|$version|\nsource|contents.json|2|44136fa355b3678a1146ad16f7e8649e94fb4fc21fe77e8310c060f61caaff8a\n")
        writeProjectFile(
            "saved/project-fingerprints.tsv",
            "fingerprint-v1\t12.9.3\tdefault\n:javascript\t:\tproject\n" +
                ":javascript\t@build\tsource\tcontents.json\t44136fa355b3678a1146ad16f7e8649e94fb4fc21fe77e8310c060f61caaff8a\n" +
                "release\t:\tproject\n",
        )
        writeProjectFile("saved/publication-fingerprints.tsv", "publication-fingerprints-v1\t12.9.3\tdefault\tcomplete\n")
        val listing = projectDir("saved").listFiles().orEmpty().joinToString(",") { file ->
            val hash = java.security.MessageDigest.getInstance("SHA-256").digest(file.readBytes()).toHexString()
            """{"name":"${file.name}","digest":"sha256:$hash","state":"uploaded"}"""
        }
        writeProjectFile("listing", """{"tagName":"12.9.3","isDraft":false,"assets":[$listing]}""")
        writeProjectFile(
            "bin/gh",
            """
            #!/bin/sh
            if [ "$2" = view ]; then cat listing; else cp "saved/$5" "$7"; fi
            """,
        ).setExecutable(true)
    }

    @Test
    fun failedProducerLeavesMatchingStaleDigestUnavailable() = setup(object {
        val stage = projectDir("stage")
        val env = writeProjectFile("env", "FINGERPRINT_MATCHES_PREVIOUS=false")
        val bin = projectDir("bin")
        val digest = "a".repeat(64)
    }) {
        writeProject(
            "failed",
            """
            plugins { id("com.zegreatrob.tools.fingerprint") }
            tasks.generateFingerprint { doFirst { error("producer failed") } }
        """,
        )
        writeProjectFile("build/aggregate-fingerprint.txt", digest)
        writeProjectFile("build/aggregate-fingerprint-manifest.log", "stale log")
        writeProjectFile(
            "bin/gh",
            """
            #!/bin/sh
            echo "$5" >> requests
            case "$5" in
              aggregate-fingerprint.txt) cp build/aggregate-fingerprint.txt "$7" ;;
              *) echo "$5" > "$7" ;;
            esac
        """,
        ).setExecutable(true)
    } exercise {
        githubRunner(bin, env).withArguments("compareRelease", "--github", "--directory=$stage", "--stage-asset=publication-fingerprints.tsv", "--reports=all", "--export-match", "--continue", "-Pversion=1.2.3").buildAndFail()
    } verify { result ->
        result.task(":generateFingerprint")?.outcome.assertIsEqualTo(TaskOutcome.FAILED, result.output)
        fileUnderProject("requests").readLines().count { it == "publication-fingerprints.tsv" }.assertIsEqualTo(1)
        stage.resolve("aggregate-fingerprint.txt").readText().assertIsEqualTo(digest)
        listOf("aggregate-fingerprint-manifest.log", "project-fingerprints.tsv", "publication-fingerprints.tsv").forEach {
            stage.resolve(it).readText().assertIsEqualTo("$it\n")
        }
        result.output.contains("stale log").assertIsEqualTo(false)
        env.readText().assertIsEqualTo("FINGERPRINT_MATCHES_PREVIOUS=false")
        result.output.contains("Release fingerprint unavailable").assertIsEqualTo(true, result.output)
    }

    @Test
    fun savedDifferenceExplainsRelocatedLogEvenWhenInventoriesAreUnavailable() = setup(object {
        val saved = projectDir("saved")
    }) {
        writeProject(
            "local",
            """
            plugins { id("com.zegreatrob.tools.fingerprint") }
            tasks.aggregateFingerprints {
                outputManifestFile.set(layout.buildDirectory.file("custom.log"))
            }
        """,
        )
        saved.resolve("aggregate-fingerprint.txt").writeText("0".repeat(64))
        saved.resolve("aggregate-fingerprint-manifest.log").writeText("old entry\n")
    } exercise {
        gradle(testProjectDir, "compareRelease", "--directory=$saved", "--reports=all", "-Pversion=1.2.3", "--configuration-cache")
    } verify { result ->
        result.output.contains("Release fingerprint difference").assertIsEqualTo(true, result.output)
        result.output.contains("-old entry").assertIsEqualTo(true, result.output)
        result.output.contains("Project comparison unavailable").assertIsEqualTo(true, result.output)
        result.output.contains("Publication comparison unavailable").assertIsEqualTo(true, result.output)
        saved.resolve("aggregate-fingerprint-manifest.log").readText().assertIsEqualTo("old entry\n")
    }

    @Test
    fun onlyNonMatchesStageExtraAssetsAndDiscardInterruptedDownloads() = setup(object {
        val env = writeProjectFile("env", "FINGERPRINT_MATCHES_PREVIOUS=false").apply { appendText("\n") }
        val requests = fileUnderProject("requests")
        val bin = projectDir("bin")
        val stage = projectDir("stage")
        fun compare(directory: File) = githubRunner(bin, env)
            .withArguments("compareRelease", "--github", "--directory=$directory", "--stage-asset=versions.tsv", "--reports=all", "--export-match", "-Pversion=1.2.3", "--configuration-cache")
    }) {
        writeProject("remote", """plugins { id("com.zegreatrob.tools.fingerprint") }""")
        writeProjectFile(
            "bin/gh",
            """
            #!/bin/sh
            echo "$1 $2 $3 $4 $5 $6" >> requests
            printenv GH_TOKEN >&2
            case "$5" in
              aggregate-fingerprint.txt) cp build/aggregate-fingerprint.txt "$7" && test ! -f interrupt ;;
              project-fingerprints.tsv) exit 1 ;;
              versions.tsv) if [ ! -f retry ]; then touch retry; echo partial > "$7"; exit 1; fi; echo complete > "$7" ;;
              *) echo "$5" > "$7" ;;
            esac
        """,
        ).setExecutable(true)
    } exercise {
        val first = compare(projectDir("matched")).build()
        val afterMatch = env.readLines()
        writeProjectFile("interrupt", "")
        val second = compare(stage).build()
        Triple(first.output, afterMatch, second.output)
    } verify { (first, afterMatch, output) ->
        first.contains("Release fingerprint match").assertIsEqualTo(true, first)
        first.contains("secret-canary").assertIsEqualTo(false)
        afterMatch.assertIsEqualTo(listOf("FINGERPRINT_MATCHES_PREVIOUS=false", "FINGERPRINT_MATCHES_PREVIOUS=true"))
        output.contains("secret-canary").assertIsEqualTo(false)
        output.contains("Release fingerprint unavailable").assertIsEqualTo(true, output)
        env.readLines().assertIsEqualTo(afterMatch)
        requests.readLines().assertIsEqualTo(
            listOf(
                "aggregate-fingerprint.txt",
                "aggregate-fingerprint.txt",
                "aggregate-fingerprint.txt",
                "aggregate-fingerprint-manifest.log",
                "project-fingerprints.tsv",
                "project-fingerprints.tsv",
                "publication-fingerprints.tsv",
                "versions.tsv",
                "versions.tsv",
            ).map { "release download 1.2.3 -p $it -O" },
        )
        stage.list()?.sorted().assertIsEqualTo(listOf("aggregate-fingerprint-manifest.log", "publication-fingerprints.tsv", "versions.tsv"))
        stage.resolve("versions.tsv").readText().assertIsEqualTo("complete\n")
        stage.resolve("publication-fingerprints.tsv").readText().assertIsEqualTo("publication-fingerprints.tsv\n")
    }

    @Test
    fun checkoutOutputCannotServeAsItsOwnBaseline() = setup(object {
        val output = projectDir("build")
    }) {
        writeProject("overlap", """plugins { id("com.zegreatrob.tools.fingerprint") }""")
    } exercise {
        gradle(testProjectDir, "compareRelease", "--directory=$output", "-Pversion=1.2.3")
    } verify { result ->
        result.output.contains("Release fingerprint unavailable").assertIsEqualTo(true, result.output)
    }

    @Test
    fun malformedCurrentProjectReportStillAllowsMavenComparison() = setup(object {
        val saved = projectDir("saved")
    }) {
        writeProject(
            "broken",
            """
            plugins { id("com.zegreatrob.tools.fingerprint") }
            tasks.aggregateFingerprints {
                publicationManifest.set(layout.projectDirectory.file("current.tsv"))
                doLast { projectManifest.get().asFile.writeText("") }
            }
            """,
        )
        writeProjectFile("current.tsv", "publication-fingerprints-v1\t1.2.3\tdefault\tcomplete")
            .copyTo(saved.resolve("publication-fingerprints.tsv"))
        saved.resolve("project-fingerprints.tsv").writeText("fingerprint-v1\t1.2.3\tdefault")
        saved.resolve("aggregate-fingerprint.txt").writeText("abcd")
    } exercise {
        gradle(testProjectDir, "compareRelease", "--directory=$saved", "--reports=all", "-Pversion=1.2.3")
    } verify { result ->
        result.output.contains("Release fingerprint unavailable").assertIsEqualTo(true, result.output)
        result.output.contains("Project comparison unavailable: invalid current").assertIsEqualTo(true, result.output)
        result.output.contains("No publications").assertIsEqualTo(true, result.output)
    }

    @Test
    fun interruptedAssetPaginationCannotLeaveAnApprovedPlan() = setup(object {
        val bin = projectDir("bin")
        val env = fileUnderProject("env")
        val credentials = fileUnderProject("credentials")
        val publisher = mapOf("SONATYPE_PASSWORD" to "dummy", "GRADLE_PUBLISH_KEY" to "dummy", "ORG_GRADLE_PROJECT_signingKey" to "dummy")
        val receipt = writeProjectFile("build/planned/preview.sha256", "previous approval")
        val sha = "a".repeat(40)
    }) {
        writeProject(
            "consumer",
            """
            import com.zegreatrob.tools.archive.*
            plugins { id("com.zegreatrob.tools.fingerprint") }
            archivePublication(
                ArchivePublication("libraries", "example"), files("settings.gradle.kts"),
                github = GitHubComparison("owner/repo", "1.0.0", "$sha", file("stage")),
            )
            """,
        )
        settingsFile.appendText("\nincludeBuild(\"libraries\")")
        writeSettings(projectDir("libraries"), "libraries")
        writeProjectFile("libraries/build.gradle.kts", """tasks.register("generatePublicationFingerprints")""")
        writeProjectFile(
            "bin/gh",
            """
            #!/bin/sh
            if [ "${'$'}GH_TOKEN" = "secret-canary" ]; then echo read >> "$credentials"; fi
            env | cut -d= -f1 | grep -E '^(SONATYPE_|GRADLE_PUBLISH_|ORG_GRADLE_PROJECT_signing)' >> "$credentials"
            case "$4" in
              repos/owner/repo/git/ref/tags/1.0.0) echo '{"object":{"type":"commit","sha":"$sha"}}' ;;
              repos/owner/repo/releases/tags/1.0.0) echo '{"id":1,"tag_name":"1.0.0","draft":false}' ;;
              repos/owner/repo/releases/1/assets*)
                [ "$5 $6" = "--paginate --slurp" ] || exit 2
                echo '[[]]'
                echo first-page > "$env"
                exit 1 ;;
              *) exit 3 ;;
            esac
            """,
        ).setExecutable(true)
    } exercise {
        val runner = githubRunner(bin, env)
        runner.withEnvironment(requireNotNull(runner.environment) + publisher)
            .withArguments("planPublication", "-Pversion=2.0.0", "--no-configuration-cache").buildAndFail()
    } verify { result ->
        env.readText().trim().assertIsEqualTo("first-page")
        result.output.contains("Incomplete GitHub response for repos/owner/repo/releases/1/assets").assertIsEqualTo(true, result.output)
        receipt.exists().assertIsEqualTo(false)
        credentials.readLines().assertIsEqualTo(listOf("read", "read", "read"))
    }

    private fun githubRunner(bin: File, env: File, output: File = fileUnderProject("output")) = GradleRunner.create().withProjectDir(testProjectDir).withPluginClasspath()
        .withEnvironment(System.getenv() + mapOf("GH_TOKEN" to "secret-canary", "PATH" to "$bin:${System.getenv("PATH")}", "GITHUB_ENV" to env.path, "GITHUB_OUTPUT" to output.path))
}
