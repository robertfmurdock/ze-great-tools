package com.zegreatrob.tools.fingerprint

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.junit.jupiter.api.Test

class RetainedProcessorFunctionalTest : FingerprintFunctionalTestBase() {
    @Test
    fun `the retained Action plugin requests the advanced processor after a library-only release`() = setup(object {
        val previous = fileUnderProject("previous.record")
        val selective = fileUnderProject("build/selective")
    }) {
        publishUniformComposite()
        fileUnderProject("build/uniform.record").copyTo(previous)
    } exercise {
        testProjectDir.source("processor").writeText("new processor")
        stage("1.0.1")
        val first = testProjectDir.consume("1.0.1", localStaging = true)
        selective.resolve("release.record").copyTo(previous, overwrite = true)
        check(selective.deleteRecursively())
        testProjectDir.source("library").writeText("new library")
        stage("1.0.2")
        listOf(first, testProjectDir.consume("1.0.2", localStaging = true))
    } verify { consumers ->
        selective.resolve("plan.tsv").readLines().drop(1).filter { "\tadvance\t" in it }
            .map { it.substringBefore('\t') }.sorted()
            .assertIsEqualTo(listOf("sample:library", "sample:umbrella"))
        consumers.assertIsEqualTo(
            listOf(
                listOf("new processor", "original library", "logging enabled"),
                listOf("new processor", "new library", "logging enabled"),
            ),
        )
    }

    private fun publishUniformComposite() {
        testProjectDir.writeComposite(
            rootBuild = """
            import com.zegreatrob.tools.selectivePublication
            plugins { id("com.zegreatrob.tools.fingerprint") }
            fingerprintConfig { includedBuilds.set(setOf("libraries", "plugins")) }
            selectivePublication(file("previous.record"), file("central"))
            """.trimIndent(),
            producerBuild = """
            plugins { id("com.zegreatrob.tools.fingerprint") }
            allprojects { group = "sample"; version = "1.0.0" }
            subprojects {
                pluginManager.withPlugin("maven-publish") {
                    extensions.configure<PublishingExtension> { repositories.maven { url = uri("../../central") } }
                }
            }
            """.trimIndent(),
        )
        runRoot(
            ":libraries:processor:publish",
            ":libraries:library:publish",
            ":libraries:umbrella:publish",
            ":plugins:action:publish",
            ":plugins:logs:publish",
            "captureUniformRelease",
            "--uniform-version=1.0.0",
        )
    }

    private fun stage(version: String) {
        runRoot("planSelectivePublication", "--candidate=$version")
        runRoot("stageSelectivePublication")
    }
}
