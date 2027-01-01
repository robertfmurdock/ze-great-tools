package com.zegreatrob.tools.archive

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.DeliveryState
import com.zegreatrob.tools.archive.internal.PublicationFile
import com.zegreatrob.tools.archive.internal.releaseVersions
import groovy.json.JsonOutput
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class GitHubArchivesTest {
    @TempDir lateinit var root: File
    private val trusted = "a".repeat(40)
    private val policy = ArchivePublication("libraries", "example")

    @Test
    fun confirmedFirstReleaseNeedsNoGitHubHistory() = setup(History()) exercise {
        policy.plan("2.0.0", manifest, root, ArchiveEvidence.firstRelease())
    } verify { plan ->
        plan.mode.assertIsEqualTo("full: first-release")
        plan.selected.assertIsEqualTo(plan.full)
        plan.decisions.map { it.version }.distinct().assertIsEqualTo(listOf("2.0.0"))
    }

    @Test
    fun movedComparisonTagCannotAuthorizeReuse() = setup(object {
        val remote = "b".repeat(40)
        val comparison = GitHubComparison("owner/repo", "2.0.0", trusted, root, MissingArchive.MISSING_VERSIONS)
    }) exercise {
        runCatching { comparison.read(policy) { _, _ -> """{"object":{"type":"commit","sha":"$remote"}}""" } }.exceptionOrNull()
    } verify { failure ->
        failure?.message.assertIsEqualTo("Tag 2.0.0 no longer points to $trusted")
    }

    @Test
    fun retainedMarkerAndBomUseTheirOriginalReleaseAndMatchOfflinePlanning() = setup(History()) exercise {
        val remote = comparison.read(policy, ::get)
        val plan = policy.plan("3.0.0", manifest, root, remote)
        val expected = policy.plan("3.0.0", manifest, root, offline())
        plan to expected
    } verify { (plan, expected) ->
        plan.preview().assertIsEqualTo(expected.preview())
        plan.selected.assertIsEqualTo(0L)
        plan.decisions.associate { it.name to it.version }.assertIsEqualTo(
            mapOf("example:plugin" to "1.0.0", "demo:demo.gradle.plugin" to "1.0.0", "demo" to "1.0.0", "example:bom" to "2.0.0"),
        )
        statusRequests.assertIsEqualTo(1)
        downloads.assertIsEqualTo(listOf(10, 20))
    }

    @Test
    fun approvalRejectsReplacedOriginEvenWhenItsBytesAndDeliveryStatesMatch() = setup(object : History() {
        val output = root.resolve("build")
        val assignment = run {
            val plan = policy.plan("3.0.0", manifest, root, comparison.read(policy, ::get))
            manifest.copyTo(output.resolve("planned/publication-fingerprints.tsv"))
            output.resolve("publication-plan.tsv").writeText(plan.record())
            policy.assignment(root, "3.0.0").also {
                output.resolve("publication-versions.tsv").writeText(it.releaseVersions("3.0.0").record())
            }
        }
        val initial = comparison.listing.readText()
    }) exercise {
        originAsset = 11
        val fresh = GitHubComparison("owner/repo", "2.0.0", trusted, root)
        val changed = fresh.read(policy, ::get)
        runCatching { assignment.verifyRecord(root, "3.0.0", changed) }.exceptionOrNull()
    } verify { failure ->
        failure?.message.assertIsEqualTo("Release evidence changed since planning")
        comparison.listing.readText().assertIsEqualTo(initial)
        downloads.assertIsEqualTo(listOf(10, 20, 11))
        statusRequests.assertIsEqualTo(2)
    }

    @Test
    fun pendingPortalAttemptBlocksReuseDespiteSuccessAtTheSameCommitForAnotherTag() = setup(History()) {
        portalState = "pending"
    } exercise {
        val evidence = comparison.read(policy, ::get)
        runCatching { policy.plan("3.0.0", manifest, root, evidence) }.exceptionOrNull()
    } verify { failure ->
        failure?.message.assertIsEqualTo("Unconfirmed Portal delivery of demo:1.0.0. Check distribution before retaining.")
    }

    @Test
    fun missingRecordRequiresExplicitLegacyDecisionAndVerifiedRemainingFiles() = setup(History()) exercise {
        staged.removeAll { it["name"] == record.name }
        record.delete()
        val failure = runCatching { comparison.read(policy, ::get) }.exceptionOrNull()
        val legacy = GitHubComparison("owner/repo", "2.0.0", trusted, root, MissingArchive.MISSING_VERSIONS)
        failure to legacy.read(policy, ::get)
    } verify { (failure, legacy) ->
        failure?.message.assertIsEqualTo("Missing publication-versions.tsv at 2.0.0")
        policy.plan("3.0.0", manifest, root, legacy).mode.assertIsEqualTo("full: missing-versions")
        downloads.assertIsEqualTo(emptyList())
    }

    @Test
    fun aMarkerMustIdentifyItsManagedImplementation() = setup(History(markerGroup = "other")) exercise {
        runCatching { comparison.read(policy, ::get) }.exceptionOrNull()
    } verify { failure ->
        failure?.message.assertIsEqualTo("Invalid marker target for demo:demo.gradle.plugin")
    }

    @Test
    fun originMustContainAllFilesPromisedByTheComparison() = setup(History()) {
        val pom = manifest.readLines().first { it.contains("\texample\tplugin\t") }
        manifest.appendText("\n" + pom.replace("\tpom\t", "\tjar\t"))
        staged[0] = asset(21, manifest, manifest.name)
    } exercise {
        runCatching { comparison.read(policy, ::get) }.exceptionOrNull()
    } verify { failure ->
        failure?.message.assertIsEqualTo("Archive files differ from comparison for example:plugin")
    }

    @Test
    fun changedComparisonBytesCannotUseThePublishedDigest() = setup(History()) {
        val log = root.resolve("aggregate-fingerprint-manifest.log")
        log.writeText("e".repeat(64))
    } exercise {
        runCatching { comparison.read(policy, ::get) }.exceptionOrNull()
    } verify { failure ->
        failure?.message.assertIsEqualTo("Incomplete or corrupt aggregate-fingerprint-manifest.log")
        comparison.listing.exists().assertIsEqualTo(false)
    }

    @Test
    fun draftCannotStandInForAPublishedBaseline() = setup(History()) exercise {
        runCatching {
            comparison.read(policy) { path, target -> get(path, target).replace("\"draft\":false", "\"draft\":true") }
        }.exceptionOrNull()
    } verify { failure ->
        failure?.message.assertIsEqualTo("Expected published release 2.0.0")
    }

    @Test
    fun duplicateRecordIsAmbiguous() = setup(History()) {
        staged.add(asset(99, record, record.name))
    } exercise {
        runCatching { comparison.read(policy, ::get) }.exceptionOrNull()
    } verify { failure ->
        failure?.message.assertIsEqualTo("Duplicate assets at 2.0.0")
    }

    private open inner class History(private val markerGroup: String = "example") {
        val comparison = GitHubComparison("owner/repo", "2.0.0", trusted, root)
        var portalState = "success"
        var originAsset = 10
        var statusRequests = 0
        val downloads = mutableListOf<Int>()
        private val plugin = "example:plugin"
        private val marker = "demo:demo.gradle.plugin"
        private val bom = "example:bom"
        private val coordinates = listOf(plugin, marker, bom)
        private val origin = central("1.0.0", listOf(plugin, marker))
        private val previous = central("2.0.0", listOf(bom))
        val manifest = root.resolve("publication-fingerprints.tsv").apply {
            writeText("publication-fingerprints-v1\t2.0.0\tdefault\tcomplete\n" + coordinates.joinToString("\n") { row(it, "2.0.0") })
        }
        val record = root.resolve("publication-versions.tsv").apply {
            writeText(
                "publication-versions-v1\t2.0.0\nCentral\t$plugin\tretained\t1.0.0\t1.0.0\n" +
                    "Central\t$marker\tretained\t1.0.0\t1.0.0\nCentral\t$bom\tselected\t2.0.0\t2.0.0\nPortal\tdemo\tretained\t1.0.0\t1.0.0\n",
            )
        }
        val staged = (
            listOf(manifest, record) + listOf("aggregate-fingerprint.txt", "aggregate-fingerprint-manifest.log", "project-fingerprints.tsv")
                .map { root.resolve(it).apply { writeText("f".repeat(64)) } }
            )
            .mapIndexed { i, file -> asset(i + 21, file, file.name) }.toMutableList()

        fun offline() = ArchiveEvidence.published(
            "2.0.0",
            manifest.readText(),
            record.readText(),
            coordinates.map { ArchiveDelivery(if (it == bom) "2.0.0" else "1.0.0", Channel.Central, it, DeliveryState.SUCCESS) } +
                ArchiveDelivery("1.0.0", Channel.Portal, "demo", DeliveryState.SUCCESS),
        )

        private fun row(name: String, version: String, requested: String = version): String {
            val artifact = name.substringAfter(':')
            val project = if (name == marker) "plugin" else artifact
            val publication = if (name == marker) "demoPluginMarkerMaven" else "main"
            val file = root.resolve("$project/build/publications/$publication/pom-default.xml")
            file.parentFile.mkdirs()
            val dependency = if (name == plugin) {
                ""
            } else {
                val group = if (name == marker) markerGroup else "example"
                val ref = "<dependencies><dependency><groupId>$group</groupId><artifactId>plugin</artifactId><version>$requested</version></dependency></dependencies>"
                if (name == bom) "<dependencyManagement>$ref</dependencyManagement>" else ref
            }
            file.writeText("<project><groupId>${name.substringBefore(':')}</groupId><artifactId>$artifact</artifactId><version>$version</version>$dependency</project>")
            return ":libraries\t:$project\t$publication\t${name.replace(':', '\t')}\t$version\tpom\t\t${file.length()}\t${file.digest()}"
        }

        private fun central(version: String, names: List<String>): File {
            val rows = names.map { row(it, version, "1.0.0") }
            val files = rows.map { PublicationFile(it, "libraries") }.associate { it.mavenPath() to it.directory(root).resolve("pom-default.xml").readText() }
            val retained = if (version == "2.0.0") listOf(row(plugin, "1.0.0"), row(marker, "1.0.0")) else emptyList()
            return root.resolve("$version.zip").writeCentral(version, trusted, rows + retained, files)
        }

        fun asset(id: Int, file: File, name: String = "central.zip") = mapOf(
            "id" to id,
            "name" to name,
            "size" to file.length(),
            "digest" to "sha256:${file.digest()}",
            "state" to "uploaded",
        )

        fun get(path: String, target: File?): String = when (val resource = path.removePrefix("repos/owner/repo/")) {
            "git/ref/tags/1.0.0", "git/ref/tags/2.0.0" -> """{"object":{"type":"commit","sha":"$trusted"}}"""

            "releases/tags/1.0.0" -> """{"id":1,"tag_name":"1.0.0","draft":false}"""

            "releases/tags/2.0.0" -> """{"id":2,"tag_name":"2.0.0","draft":false}"""

            "releases/1/assets?per_page=100" -> JsonOutput.toJson(listOf(listOf(asset(originAsset, origin))))

            "releases/2/assets?per_page=100" -> JsonOutput.toJson(
                listOf(listOf(asset(20, previous)), staged),
            )

            "releases/assets/$originAsset", "releases/assets/20" -> {
                val id = resource.substringAfterLast('/').toInt()
                downloads.add(id)
                (if (id == originAsset) origin else previous).copyTo(requireNotNull(target), overwrite = true)
                ""
            }

            "commits/$trusted/statuses?per_page=100" -> {
                statusRequests++
                """[[{"context":"distribution/1.0.0/Central","state":"success"},{"context":"distribution/2.0.0/Portal/demo","state":"success"}],
                   [{"context":"distribution/2.0.0/Central","state":"success"},{"context":"distribution/1.0.0/Portal/demo","state":"$portalState"}]]"""
            }

            else -> error(resource)
        }
    }
}
