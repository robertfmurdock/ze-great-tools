package com.zegreatrob.tools.plugins

import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.DeliveryEvidence
import com.zegreatrob.tools.DeliveryState
import com.zegreatrob.tools.PublishedDelivery
import org.gradle.testkit.runner.GradleRunner
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MavenRecoveryTest {
    @TempDir
    lateinit var directory: File

    @Test
    fun interruptedReleaseRestoresOnlyMissingCurrentAndRetainedModulesOnce() = setup(object {
        val base = publication("base", "1.0.0")
        val app = publication("app", "2.0.0")
        val core = publication("core", "2.0.0")
        val bom = publication(
            "tools-bom",
            "2.0.0",
            "<packaging>pom</packaging><dependencyManagement><dependencies>" +
                dependency("base", "1.0.0") + dependency("app", "2.0.0") + dependency("core", "2.0.0") + "</dependencies></dependencyManagement>",
        )
        val repository = directory.resolve("central")
        val assets = mapOf("1.0.0" to archive("1.0.0", base), "2.0.0" to archive("2.0.0", bom + app + core, base))
        val uploads = mutableListOf<String>()
        init {
            (app + bom).forEach { (path, file) -> file.copyTo(repository.resolve(path)) }
            directory.resolve("original").deleteRecursively()
        }
    }) exercise {
        val before = consumer("before", repository).buildAndFail()
        val counts = List(2) {
            val repair = recovery("2.0.0", assets::getValue, directory.resolve("verified")) { repository.resolve(it).takeIf(File::isFile)?.digest() }
            directory.resolve("verified").deleteRecursively()
            val files = repair.retryFiles()
            files.forEach { (path, file) ->
                uploads.add(path)
                val target = repository.resolve(path)
                target.parentFile.mkdirs()
                target.writeBytes(file)
            }
            files.size
        }
        Triple(before.output, counts, consumer("after", repository).build().output)
    } verify { (before, counts, after) ->
        assertTrue(before.contains("Could not find com.zegreatrob.tools:base:1.0.0"))
        assertTrue(before.contains("Could not find com.zegreatrob.tools:core:2.0.0"))
        assertEquals(listOf(base.size + core.size, 0), counts)
        assertEquals((base + core).keys.sorted(), uploads.sorted())
        assertEquals((base + app + bom + core).mapValues { it.value.name }, (base + app + bom + core).keys.associateWith { repository.resolve(it).digest() })
        assertTrue(after.contains("[app-2.0.0.jar, base-1.0.0.jar, core-2.0.0.jar]"))
    }

    @Test
    fun refusesToRetryWhenBomWasNeverDeployed() = setup(object {
        val bom = publication("tools-bom", "2.0.0", "<packaging>pom</packaging>")
        val asset = archive("2.0.0", bom)
    }) exercise {
        runCatching { recovery("2.0.0", { asset }, directory.resolve("verified")) { null }.retryFiles() }
    } verify { result ->
        assertEquals("Confirm the published BOM before repair", result.exceptionOrNull()?.message)
    }

    @Test
    fun missingRetainedArchiveIdentifiesBlockedCoordinate() = setup(object {
        val base = publication("base", "1.0.0")
        val bom = publication(
            "tools-bom",
            "2.0.0",
            "<packaging>pom</packaging><dependencyManagement><dependencies>" +
                dependency("base", "1.0.0") + "</dependencies></dependencyManagement>",
        )
        val current = archive("2.0.0", bom, base)
    }) exercise {
        val report = recovery("2.0.0", { if (it == "2.0.0") current else directory.resolve("missing.zip") }, directory.resolve("verified")) { bom.getValue(it).digest() }
        report.states to runCatching { report.retryFiles() }
    } verify { (states, retry) ->
        assertEquals(Availability.UNCERTAIN, states["com.zegreatrob.tools:base:1.0.0"])
        assertTrue(retry.isFailure)
    }

    @Test
    fun existingDirectoryWithNoExpectedFilesBlocksRetryAlongsideConflictAndTimeout() = setup(object {
        val modules = listOf("partial", "conflict", "timeout", "absent")
        val files = modules.flatMap { publication(it, "2.0.0").toList() }.toMap()
        val bom = publication(
            "tools-bom",
            "2.0.0",
            "<packaging>pom</packaging><dependencyManagement><dependencies>" +
                modules.joinToString("") { dependency(it, "2.0.0") } + "</dependencies></dependencyManagement>",
        )
        val current = archive("2.0.0", bom + files)
    }) exercise {
        val report = recovery("2.0.0", { current }, directory.resolve("verified")) { path ->
            when {
                path in bom -> bom.getValue(path).digest()
                path.endsWith("/partial/2.0.0/") -> "directory"
                "/conflict/" in path -> "different"
                "/timeout/" in path -> throw java.io.IOException("timeout")
                else -> null
            }
        }
        report.states to runCatching { report.retryFiles() }
    } verify { (states, retry) ->
        assertEquals(Availability.UNCERTAIN, states["com.zegreatrob.tools:partial:2.0.0"])
        assertEquals(Availability.CONFLICT, states["com.zegreatrob.tools:conflict:2.0.0"])
        assertEquals(Availability.UNCERTAIN, states["com.zegreatrob.tools:timeout:2.0.0"])
        assertEquals(Availability.MISSING, states["com.zegreatrob.tools:absent:2.0.0"])
        assertTrue(retry.isFailure)
    }

    @Test
    fun corruptDownloadedReleaseStopsBeforeAnyCentralRequest() = setup(object {
        val bom = publication("tools-bom", "2.0.0", "<packaging>pom</packaging>")
        val saved = archive("2.0.0", bom)
        val expected = saved.digest()
        val requests = mutableListOf<String>()
        init {
            saved.appendText("corrupt")
        }
    }) exercise {
        runCatching {
            recovery("2.0.0", { verifyDownload(it, saved, "sha256:$expected", "a".repeat(40)) }, directory.resolve("verified")) {
                requests.add(it)
                null
            }
        }
    } verify { result ->
        assertEquals("Check GitHub digest for central.zip at 2.0.0", result.exceptionOrNull()?.cause?.message)
        assertEquals(emptyList(), requests)
    }

    @Test
    fun onlyPublishedMatchingTagCanSupplyCentralAmongOtherAssets() = setup(object {
        val listing = """{"tag_name":"2.0.0","draft":false,"assets":[{"id":4,"name":"cli.zip"},{"id":8,"name":"central.zip","state":"uploaded","digest":"sha256:${"a".repeat(64)}"}]}"""
    }) exercise {
        val selected = releaseAsset(listing, "2.0.0", "central.zip")
        val draft = runCatching { releaseAsset(listing.replace("false", "true"), "2.0.0", "central.zip") }
        val wrongTag = runCatching { releaseAsset(listing, "1.0.0", "central.zip") }
        Triple(selected.id, draft.isFailure, wrongTag.isFailure)
    } verify { result ->
        assertEquals(Triple(8L, true, true), result)
    }

    @Test
    fun clearedRetryIncludesMissingBomAndNonBomPublicationsButSkipsDeliveredFiles() = setup(object {
        val bom = publication("tools-bom", "2.0.0", "<packaging>pom</packaging>")
        val delivered = publication("app", "2.0.0")
        val additional = publication("extra", "2.0.0")
        val retained = publication("old", "1.0.0")
        val asset = archive("2.0.0", bom + delivered + additional, retained)
    }) exercise {
        delivery(readArchive("2.0.0", asset, directory.resolve("verified")), DeliveryState.FAILED, stagingClear = true) { delivered[it]?.digest() }
    } verify { files ->
        assertEquals((bom + additional).keys, files.keys)
        files.forEach { (path, bytes) -> assertTrue((bom + additional).getValue(path).readBytes().contentEquals(bytes)) }
    }

    @Test
    fun freshDeliveryUsesArchiveWithoutRegistryReadsAndPendingAttemptBlocksReplay() = setup(object {
        val files = publication("tools-bom", "2.0.0", "<packaging>pom</packaging>")
        val asset = archive("2.0.0", files)
        val reads = mutableListOf<String>()
    }) exercise {
        val archive = readArchive("2.0.0", asset, directory.resolve("verified"))
        val remote = { path: String ->
            reads.add(path)
            null
        }
        val first = delivery(archive, null, stagingClear = false, remote)
        val replay = runCatching { delivery(archive, DeliveryState.PENDING, stagingClear = false, remote) }
        first.keys to replay.exceptionOrNull()?.message
    } verify { (paths, failure) ->
        assertEquals(files.keys, paths)
        assertEquals("Check pending Central delivery of com.zegreatrob.tools:tools-bom:2.0.0 before confirming --staging-clear", failure)
        assertEquals(emptyList(), reads)
    }

    @Test
    fun missingCentralHistoryOnReplayStopsBeforeReadsOrWrites() = setup(object {
        val asset = archive("1.0.0", publication("base", "1.0.0"))
        val reads = mutableListOf<String>()
        val writes = mutableListOf<DeliveryState>()
    }) exercise {
        val archive = readArchive("1.0.0", asset, directory.resolve("clean"))
        runCatching {
            PublishedDelivery.central(
                listOf(RequiredPublication("com.zegreatrob.tools:base", archive)),
                paused = false,
                fresh = null,
                stagingClear = false,
                history = { DeliveryEvidence(null, emptyMap()) },
                remote = {
                    reads.add(it)
                    null
                },
            ) { _, _, state -> writes.add(state) }
        }
    } verify { replay ->
        assertEquals("Missing Central history for com.zegreatrob.tools:base:1.0.0. Inspect staging before retry.", replay.exceptionOrNull()?.message)
        assertEquals(emptyList(), reads)
        assertEquals(emptyList(), writes)
    }

    @Test
    fun retainedReleaseNeedsOriginalDependencyBeforeNewBomAndSkipsSupersededBom() = setup(object {
        val base = publication("base", "1.0.0")
        val old = publication("tools-bom", "1.0.0", "<packaging>pom</packaging>")
        val bom = publication("tools-bom", "2.0.0", "<dependencyManagement><dependencies>" + dependency("base", "1.0.0") + "</dependencies></dependencyManagement>")
        val assets = mapOf("1.0.0" to archive("1.0.0", base + old), "2.0.0" to archive("2.0.0", bom, base))
        val record = PublicationVersions(
            "3.0.0",
            mapOf(
                Publication(Channel.Central, "com.zegreatrob.tools:tools-bom") to Version("2.0.0", "2.0.0"),
                Publication(Channel.Central, "com.zegreatrob.tools:base") to Version("1.0.0", "1.0.0"),
            ),
        )
    }) exercise {
        requiredPublications(record) { readArchive(it, assets.getValue(it), directory.resolve(it)) }
    } verify { required ->
        assertEquals(listOf("1.0.0", "2.0.0"), required.map { it.archive.version })
        assertEquals((base + bom).keys, required.flatMap { it.files.keys }.toSet())
    }

    @Test
    fun pausedThenEligibleDeliveryUsesOnlyDeferredBytesAndSkipsReplay() = setup(object {
        val files = publication("base", "1.0.0")
        val asset = archive("1.0.0", files)
        val history = mutableMapOf<String?, DeliveryState>()
        val writes = mutableListOf<String>()
    }) exercise {
        val item = RequiredPublication("com.zegreatrob.tools:base", readArchive("1.0.0", asset, directory.resolve("verified")))
        listOf("2026-12-31", "2027-01-01", "2027-01-02").mapIndexed { index, date ->
            val plan = PublishedDelivery.central(
                listOf(item),
                paused = java.time.LocalDate.parse(date).isBefore(MavenReleasesPaused.resumeOn),
                fresh = if (index == 0) "1.0.0" else null,
                stagingClear = false,
                history = { DeliveryEvidence(history[null], emptyMap()) },
                remote = { null },
            ) { _, name, state -> history[name] = state }
            writes.addAll(plan.files.keys)
            plan.released()
            plan.files.size to history.values.toSet()
        }
    } verify { attempts ->
        assertEquals(listOf(0 to setOf(DeliveryState.DEFERRED), files.size to setOf(DeliveryState.SUCCESS), 0 to setOf(DeliveryState.SUCCESS)), attempts)
        assertEquals(files.keys.toList(), writes)
    }

    @Test
    fun deferredOriginAndNewReleaseUploadOnceThenOnlyClearedPortalPluginRetries() = setup(object {
        val retained = publication("base", "1.0.0")
        val selected = publication("app", "2.0.0")
        val superseded = publication("app", "1.0.0", "<packaging>pom</packaging>")
        val assets = mapOf("1.0.0" to archive("1.0.0", retained + superseded), "2.0.0" to archive("2.0.0", selected, retained))
        val versions = PublicationVersions(
            "2.0.0",
            mapOf(
                Publication(Channel.Central, "com.zegreatrob.tools:base") to Version("1.0.0", "1.0.0"),
                Publication(Channel.Central, "com.zegreatrob.tools:app") to Version("2.0.0", "2.0.0"),
            ),
        )
        val origins = mutableMapOf("1.0.0" to DeliveryState.DEFERRED)
        val modules = mutableMapOf<String, MutableMap<String, DeliveryState>>()
        val plugins = mutableMapOf<String, DeliveryState>()
        val reads = mutableListOf<String>()
        val statuses = mutableListOf<String>()

        fun prepare(checkout: String, fresh: String?) = PublishedDelivery.central(
            requiredPublications(versions) { origin ->
                readArchive(origin, assets.getValue(origin), directory.resolve("$checkout/$origin"))
            },
            paused = false,
            fresh = fresh,
            stagingClear = false,
            history = { DeliveryEvidence(origins[it], modules[it].orEmpty()) },
            remote = {
                reads.add(it)
                null
            },
        ) { archive, name, state ->
            statuses.add("${archive.version} ${name ?: "all"} $state")
            if (name == null) origins[archive.version] = state else modules.getOrPut(archive.version) { mutableMapOf() }[name] = state
        }

        fun publishPlugins(fresh: Boolean, reject: String? = null) {
            val plan = PublishedDelivery.portal(setOf("done", "rejected"), DeliveryEvidence(null, plugins), fresh)
            plan.due.forEach { id ->
                plan.begin(id) { plugin, state ->
                    statuses.add("$plugin $state")
                    plugins[plugin] = state
                }
                statuses.add("publish $id")
                if (id != reject) plan.accepted(id)
            }
        }
    }) exercise {
        val first = prepare("first", "2.0.0")
        val uploads = first.files
        statuses.add("Central released")
        first.released()
        publishPlugins(fresh = true, reject = "rejected")
        val blocked = runCatching { publishPlugins(fresh = false) }
        plugins["rejected"] = DeliveryState.CLEARED
        val retry = prepare("clean", null)
        retry.released()
        publishPlugins(fresh = false)
        Triple(uploads, blocked.exceptionOrNull()?.message, retry.files.keys)
    } verify { (uploads, failure, retry) ->
        assertEquals((retained + selected).keys, uploads.keys)
        uploads.forEach { (path, bytes) -> assertTrue((retained + selected).getValue(path).readBytes().contentEquals(bytes)) }
        assertEquals(retained.keys.toList() + "com/zegreatrob/tools/base/1.0.0/", reads)
        val base = "1.0.0 com.zegreatrob.tools:base"
        assertEquals(
            listOf(
                "$base PENDING", "2.0.0 all PENDING", "Central released", "$base SUCCESS", "2.0.0 all SUCCESS",
                "done PENDING", "publish done", "done SUCCESS",
                "rejected PENDING", "publish rejected",
                "rejected PENDING", "publish rejected", "rejected SUCCESS",
            ),
            statuses,
        )
        assertEquals("Inspect pending Portal delivery of rejected before retry.", failure)
        assertEquals(emptySet<String>(), retry)
    }

    @Test
    fun deferredModuleWithMissingRemoteSignatureBlocksStaging() = setup(object {
        val files = publication("base", "1.0.0")
        val asset = archive("1.0.0", files)
        val missing = files.keys.single { it.endsWith(".jar.asc") }
        val reads = mutableListOf<String>()
    }) exercise {
        val archive = readArchive("1.0.0", asset, directory.resolve("clean"))
        runCatching {
            delivery(archive, DeliveryState.DEFERRED, stagingClear = false) { path ->
                reads.add(path)
                if (path == missing) null else files[path]?.digest()
            }
        }
    } verify { result ->
        assertEquals(files.keys.sorted(), reads.sorted())
        assertEquals("UNCERTAIN com.zegreatrob.tools:base:1.0.0. Inspect Central and staging before retry.", result.exceptionOrNull()?.message)
    }

    private fun delivery(archive: MavenArchive, status: DeliveryState?, stagingClear: Boolean, remote: (String) -> String?): Map<String, ByteArray> {
        val selected = archive.versions.filterValues { it == archive.version }.keys.map { RequiredPublication(it, archive) }
        return PublishedDelivery.central(selected, false, archive.version, stagingClear, { DeliveryEvidence(status, emptyMap()) }, remote) { _, _, _ -> }.files
    }

    private fun dependency(name: String, version: String) = "<dependency><groupId>com.zegreatrob.tools</groupId><artifactId>$name</artifactId><version>$version</version></dependency>"

    private fun publication(name: String, version: String, management: String = ""): Map<String, File> {
        val prefix = "com/zegreatrob/tools/$name/$version/$name-$version"
        val pom = "<project><modelVersion>4.0.0</modelVersion><groupId>com.zegreatrob.tools</groupId><artifactId>$name</artifactId><version>$version</version>$management</project>"
        val payload = mutableMapOf("$prefix.pom" to pom)
        if (management.isEmpty()) payload["$prefix.jar"] = name
        return (payload + payload.keys.associate { "$it.asc" to "signature $it" }).mapValues { (_, content) ->
            val file = directory.resolve("original/file").apply {
                parentFile.mkdirs()
                writeText(content)
            }
            file.copyTo(file.resolveSibling(file.digest()))
        }
    }

    private fun archive(version: String, files: Map<String, File>, retained: Map<String, File> = emptyMap()): File {
        val rows = (files + retained).keys.filterNot { it.endsWith(".asc") }.map {
            val parts = it.split("/")
            val file = (files + retained).getValue(it)
            ":tools\t:${parts[3]}\tmain\tcom.zegreatrob.tools\t${parts[3]}\t${parts[4]}\t${it.substringAfterLast('.')}\t\t${file.length()}\t${file.digest()}"
        }
        return directory.resolve("$version.zip").also { writeArchive(it, version, "a".repeat(40), rows.map { PublicationFile(it, "tools") }, files) }
    }

    private fun consumer(name: String, repository: File): GradleRunner {
        val project = directory.resolve(name).apply { mkdirs() }
        project.resolve("settings.gradle").writeText("rootProject.name = '$name'")
        project.resolve("build.gradle").writeText(
            """
            plugins { id 'java' }
            repositories { maven { url = uri('$repository') } }
            dependencies {
                implementation platform('com.zegreatrob.tools:tools-bom:2.0.0')
                implementation 'com.zegreatrob.tools:base'
                implementation 'com.zegreatrob.tools:app'
                implementation 'com.zegreatrob.tools:core'
            }
            tasks.register('resolve') { doLast { println configurations.runtimeClasspath.files*.name.sort() } }
            """.trimIndent(),
        )
        return GradleRunner.create().withProjectDir(project).withArguments("resolve", "--offline")
    }
}
