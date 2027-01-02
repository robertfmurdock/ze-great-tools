package com.zegreatrob.tools.npm

import com.fasterxml.jackson.databind.ObjectMapper
import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.apache.commons.compress.archivers.tar.TarArchiveEntry
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream
import org.apache.commons.compress.archivers.tar.TarConstants
import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.TaskOutcome
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.util.zip.GZIPOutputStream
import kotlin.test.Test

class NpmPackagePluginTest {
    @TempDir lateinit var dir: File

    @Test
    fun comparingAChangedPackageLeavesTheProjectsPublishTasksUnscheduled() = setup(object {
        val build = consumer()
        init {
            dir.resolve("previous.tgz").pack(Entry("package.json", """{"name":"before"}"""))
            dir.resolve("candidate.tgz").pack(Entry("package.json", """{"name":"after"}"""))
            dir.resolve("build.gradle").appendText(
                """
                |
                |tasks.register('jsPublish')
                |tasks.register('publish') { dependsOn('jsPublish') }
                """.trimMargin(),
            )
        }
    }) exercise {
        build.build()
    } verify { result ->
        result.task(":publish").assertIsEqualTo(null)
        result.task(":jsPublish").assertIsEqualTo(null)
        dir.resolve("build/npm/changes.json").readText().assertIsEqualTo("""["package.json"]""")
        dir.resolve("build/npm/manifest.json").readText().contains("package.json").assertIsEqualTo(true)
    }

    @Test
    fun reportsContentAndEachExecuteBitChangeButIgnoresReadWriteAndReleaseVersion() = setup(object {
        val report = dir.resolve("build/npm/changes.json")
        val build = consumer()
        init {
            dir.resolve("previous.tgz").pack(
                Entry("package.json", """{"name":"example","version":"1.0.0"}"""),
                Entry("README.md", "draft"),
                Entry("bin/run", "run", "0755"),
                Entry("owner-only", "run", "0755"),
                Entry("no-group", "run", "0755"),
                Entry("no-other", "run", "0755"),
                Entry("no-owner", "run", "0755"),
                Entry("read-only", "run", "0644"),
                Entry("unchanged", "run", "0755"),
            )
            dir.resolve("candidate.tgz").pack(
                Entry("bin/run", "run", "0644"),
                Entry("owner-only", "run", "0744"),
                Entry("no-group", "run", "0745"),
                Entry("no-other", "run", "0754"),
                Entry("no-owner", "run", "0655"),
                Entry("read-only", "run", "0444"),
                Entry("unchanged", "run", "0755"),
                Entry("package.json", """{"version":"2.0.0","name":"example"}"""),
                Entry("README.md", "ready"),
            )
        }
    }) exercise {
        build.build()
    } verify {
        val manifest = ObjectMapper().readTree(dir.resolve("build/npm/manifest.json"))
        val runDigest = "acba25512100f80b56fc3ccd14c65be55d94800cda77585c5f41a887e398f9be"
        manifest["unchanged"].toString().assertIsEqualTo("""{"executable":true,"sha256":"$runDigest"}""")
        manifest["bin/run"].toString().assertIsEqualTo("""{"executable":false,"sha256":"$runDigest"}""")
        manifest["owner-only"].toString().assertIsEqualTo("""{"executable":true,"sha256":"$runDigest","partialExecuteBits":64}""")
        report.readText().trim().assertIsEqualTo("""["README.md","bin/run","no-group","no-other","no-owner","owner-only"]""")
    }

    @Test
    fun standaloneManifestSurvivesRepackingAndNestedObjectReordering() = setup(object {
        val build = consumer("")
        val manifest = dir.resolve("build/npm/manifest.json")
        val archive = dir.resolve("candidate.tgz")
        val readme = Entry("README.md", "same bytes")
        init {
            archive.pack(Entry("package.json", """{"version":"1","scripts":{"a":"a","b":"b"}}"""), readme)
        }
    }) exercise {
        build.build()
        val original = manifest.readText()
        archive.pack(readme.copy(owner = 42, modified = 123000L), Entry("package.json", """{ "scripts": {"b":"b","a":"a"}, "version":"2" }"""))
        original to build.build()
    } verify { (original, result) ->
        result.output.contains("Reusing configuration cache").assertIsEqualTo(true)
        result.task(":compareNpmPackages")?.outcome.assertIsEqualTo(TaskOutcome.SUCCESS)
        manifest.readText().assertIsEqualTo(original)
        dir.resolve("build/npm/changes.json").readText().assertIsEqualTo("null")
    }

    @Test
    fun changedDevDependenciesCountUnlessExplicitlyExcluded() = setup(object {
        val report = dir.resolve("build/npm/changes.json")
        val build = consumer()
        init {
            dir.resolve("candidate.tgz").pack(Entry("package.json", """{"devDependencies":{"ts":"2"}}"""))
            dir.resolve("previous.tgz").pack(Entry("package.json", """{"devDependencies":{"ts":"1"}}"""))
        }
    }) exercise {
        build.build()
        val byDefault = report.readText()
        dir.resolve("build.gradle").appendText("\ncompareNpmPackages.excludedFields.add('devDependencies')")
        build.build()
        byDefault to report.readText()
    } verify { changes ->
        changes.assertIsEqualTo("""["package.json"]""" to "[]")
    }

    @Test
    fun reportsBothPathsOfARenameAndPreservesNestedVersionChanges() = setup(object {
        val build = consumer()
        init {
            dir.resolve("candidate.tgz").pack(Entry("package.json", """{"tool":{"version":"2"}}"""), Entry("new.js", "same"))
            dir.resolve("previous.tgz").pack(Entry("package.json", """{"tool":{"version":"1"}}"""), Entry("old.js", "same"))
        }
    }) exercise {
        build.build()
    } verify {
        dir.resolve("build/npm/changes.json").readText().assertIsEqualTo("""["new.js","old.js","package.json"]""")
    }

    @Test
    fun rejectsPackagesThatWouldOverwriteAnotherEntry() = setup(object {
        val build = consumer("")
        init {
            dir.resolve("candidate.tgz").pack(Entry("package.json", "{}"), Entry("index.js", "a"), Entry("index.js", "b"))
        }
    }) exercise {
        build.buildAndFail()
    } verify { result ->
        result.output.contains("Duplicate npm path: index.js").assertIsEqualTo(true)
    }

    @Test
    fun rejectsAnArchiveWithAFileInPlaceOfAParentDirectory() = setup(object {
        val build = consumer("")
        init {
            dir.resolve("candidate.tgz").pack(Entry("package.json", "{}"), Entry("bin/app", "run"), Entry("bin", "file"))
        }
    }) exercise {
        build.buildAndFail()
    } verify { result ->
        result.output.contains("Conflicting npm path: bin").assertIsEqualTo(true)
    }

    @Test
    fun rejectsAFifoInsteadOfHashingItAsAnEmptyFile() = setup(object {
        val archive = dir.resolve("fifo.tgz")
        init {
            archive.pack(Entry("package.json", "{}"), Entry("pipe", "", type = TarConstants.LF_FIFO))
        }
    }) exercise {
        runCatching { archive.packageManifest(emptySet()) }
    } verify { result ->
        result.exceptionOrNull()?.message.assertIsEqualTo("Invalid npm entry: package/pipe")
    }

    @Test
    fun rejectsHiddenDataFollowingTheTarEndMarkers() = setup(object {
        val archive = dir.resolve("padding.tgz")
        init {
            archive.pack(Entry("package.json", "{}"))
            val contents = java.util.zip.GZIPInputStream(archive.inputStream()).use { it.readBytes() }
            GZIPOutputStream(archive.outputStream()).use { it.write(contents + 1.toByte()) }
        }
    }) exercise {
        runCatching { archive.packageManifest(emptySet()) }
    } verify { result ->
        result.exceptionOrNull()?.message.assertIsEqualTo("Unexpected data after npm archive")
    }

    @Test
    fun downstreamConsumerReceivesANewManifestWhenOnlyReadmeChanges() = setup(object {
        val build = consumer("").withArguments("consume", "--offline", "--configuration-cache")
        val archive = dir.resolve("candidate.tgz")
        val output = dir.resolve("downstream/manifest.json")
        init {
            dir.resolve("build.gradle").appendText(
                """
                |
                |tasks.register('consume', Copy) {
                |    from(compareNpmPackages.manifest)
                |    into('downstream')
                |}
                """.trimMargin(),
            )
            archive.pack(Entry("package.json", "{}"), Entry("README.md", "draft"))
        }
    }) exercise {
        build.build()
        val original = output.readText()
        archive.pack(Entry("package.json", "{}"), Entry("README.md", "ready"))
        build.build()
        original to output.readText()
    } verify { (original, updated) ->
        (original != updated).assertIsEqualTo(true)
        updated.contains("README.md").assertIsEqualTo(true)
    }

    private fun consumer(baseline: String = "baseline.set(file('previous.tgz'))"): GradleRunner {
        dir.resolve("settings.gradle").writeText("rootProject.name = 'consumer'")
        dir.resolve("build.gradle").writeText(
            """
            plugins { id 'com.zegreatrob.tools.npm-package' }
            compareNpmPackages {
                candidate.set(file('candidate.tgz'))
                $baseline
            }
            """.trimIndent(),
        )
        return GradleRunner.create().withProjectDir(dir).withPluginClasspath()
            .withArguments("compareNpmPackages", "--offline", "--configuration-cache")
    }
}

internal data class Entry(
    val name: String,
    val text: String,
    val mode: String = "0644",
    val type: Byte = TarConstants.LF_NORMAL,
    val owner: Int = 0,
    val modified: Long = 0,
)

internal fun File.pack(vararg files: Entry) {
    TarArchiveOutputStream(GZIPOutputStream(outputStream())).use { tar ->
        files.forEach { file ->
            val bytes = file.text.toByteArray()
            val entry = TarArchiveEntry("package/${file.name}", file.type).apply {
                size = bytes.size.toLong()
                mode = file.mode.toInt(8)
                setUserId(file.owner.toLong())
                setModTime(file.modified)
            }
            tar.putArchiveEntry(entry)
            tar.write(bytes)
            tar.closeArchiveEntry()
        }
    }
}
