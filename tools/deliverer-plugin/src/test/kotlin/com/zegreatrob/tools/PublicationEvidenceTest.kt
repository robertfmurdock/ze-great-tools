package com.zegreatrob.tools

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.security.MessageDigest

class PublicationEvidenceTest {
    @TempDir
    lateinit var directory: File

    @Test
    fun `a fresh checkout restores a Fingerprint attempt and pushes only its candidate before resume`() = setup(object {
        val origin = directory.resolve("origin.git")
        val producer = directory.resolve("first/checkout")
        val runner = directory.resolve("second/checkout")
        val stage = directory.resolve("stage")
        val approved = directory.resolve("approved")
        val ring = directory.resolve("trusted.gpg")
        val outputs = producer.resolve("build")
        val id = Coordinate("sample", "lib")
        val assignment = Assignment(PublicationOwner(":libraries", ":lib", "main"), "2", PublicationAction.ADVANCE, "changed")

        val legacy = System.getProperty("legacy.plugins").split(File.pathSeparator).map(::File)
        val original = legacy.single { it.name.startsWith("fingerprint-plugin-") }
        fun File.attempt(plugin: File) = SelectiveAttempt(this, resolve("build"), approved, stage, ring, setOf("libraries"), "1", attemptToolchain("9.9.4", plugin))

        fun saveOriginal() {
            java.net.URLClassLoader(legacy.map { it.toURI().toURL() }.toTypedArray(), ClassLoader.getPlatformClassLoader()).use { loader ->
                val type = loader.loadClass("com.zegreatrob.tools.SelectiveAttempt")
                val writer = type.constructors.single().newInstance(producer, outputs, approved, stage, ring, setOf("libraries"), "1", listOf("9.9.4", System.getProperty("java.runtime.version"), System.getProperty("java.vendor"), original.fileDigest()).joinToString())
                type.getMethod("save", String::class.java).invoke(writer, "2")
            }
        }

        fun File.git(vararg args: String): String {
            val process = ProcessBuilder("git", *args).directory(this).redirectErrorStream(true).start()
            val output = process.inputStream.bufferedReader().readText()
            check(process.waitFor() == 0) { output }
            return output.trim()
        }

        fun File.contents() = walkTopDown().filter { it.isFile }.associate { it.relativeTo(this).path to it.readText() }
    }) {
        origin.mkdirs()
        origin.git("init", "--bare")
        producer.mkdirs()
        producer.git("init")
        producer.git("remote", "add", "origin", origin.path)
        producer.git("-c", "user.name=Test", "-c", "user.email=test@example.org", "commit", "--no-gpg-sign", "--allow-empty", "-m", "candidate")
        producer.git("push", "origin", "HEAD:main")
        ring.writeText("trusted")
        stage.mavenDirectory(id, "2").apply { mkdirs() }.resolve("lib-2.jar").writeText("staged")
        listOf(
            "candidate/aggregate-fingerprint.txt", "candidate/aggregate-fingerprint-manifest.log",
            "verified/release.record", "verified/delivery.tsv",
            "selective/plan.tsv", "selective/prerequisites.txt", "selective/destinations.tsv", "selective/staging.txt",
            "selective/local/sample/lib/2/candidate", "selective/local/sample/lib/2/metadata",
        ).forEach { name ->
            val file = outputs.resolve(name)
            file.parentFile.mkdirs()
            file.writeText("approved $name")
        }
        val inventory = libraryInventory().copyTo(outputs.resolve("selective/libraries.tsv"))
        outputs.resolve("selective/release.record").writeReleaseRecord("2", mapOf(id to assignment), mapOf("libraries" to inventory))
        runner.mkdirs()
        runner.git("clone", "-b", "main", origin.path, ".")
        runner.git("tag", "2")
        runner.git("tag", "unrelated")
    } exercise {
        val original = outputs.contents()
        saveOriginal()
        check(producer.deleteRecursively())
        val wrongJar = runCatching { runner.attempt(ring).verify("2", restore = true) }
        val recovery = runner.attempt(this.original)
        recovery.verify("2", restore = true)
        val prematureResume = runCatching { recovery.verifyForDelivery("2", resuming = true) }
        recovery.verifyForDelivery("2", resuming = false)
        recovery.ensurePushed("2")
        val firstPush = origin.git("rev-parse", "refs/tags/2")
        recovery.ensurePushed("2")
        recovery.verifyForDelivery("2", resuming = true)
        Triple(original, firstPush, prematureResume) to wrongJar
    } verify { (restored, wrongJar) ->
        val (original, firstPush, prematureResume) = restored
        wrongJar.exceptionOrNull()?.message.assertIsEqualTo("Missing or changed approved attempt for 2")
        prematureResume.exceptionOrNull()?.message.assertIsEqualTo("Missing remote tag 2")
        firstPush.assertIsEqualTo(runner.git("rev-parse", "HEAD"))
        runner.resolve("build").contents().assertIsEqualTo(original)
        origin.git("tag", "--list").assertIsEqualTo("2")
        origin.git("rev-parse", "refs/tags/2").assertIsEqualTo(firstPush)
    }

    @Test
    fun `uniform plugin capture requires Portal evidence even with complete Maven delivery`() = setup(object {
        val marker = Coordinate("sample", "sample.gradle.plugin")
        val owner = PublicationOwner(":plugins", ":${marker.artifact}", "main")
        val record = directory.resolve("uniform.record")
        val repository = directory.resolve("repo")
        val central = directory.resolve("central")
    }) {
        val inventory = libraryInventory("plugins", marker.artifact)
        record.writeReleaseRecord("1", mapOf(marker to Assignment(owner, "1", PublicationAction.RETAIN, "uniform release")), mapOf("plugins" to inventory))
        val module = repository.mavenDirectory(marker, "1")
        module.mkdirs()
        module.resolve("${marker.artifact}-1.pom").writeText("<project/>")
        module.resolve("${marker.artifact}-1.jar").writeText("original")
        repository.copyRecursively(central)
    } exercise {
        runCatching { record.recordDelivery(repository, mapOf("central" to central)) }
    } verify { result ->
        result.exceptionOrNull()?.message.assertIsEqualTo("Missing Plugin Portal destination")
        directory.resolve("delivery.tsv").exists().assertIsEqualTo(false)
    }

    @Test
    fun `tag 2 cannot retain substituted bytes at version 1`() = rejectedDelivery("Delivery mismatch at central for sample:lib:1 (jar)") { jar, _ -> jar.writeText("replaced") }

    @Test
    fun `tag 2 cannot retain a missing version 1 JAR`() = rejectedDelivery("Delivery mismatch at central for sample:lib:1 (jar)") { jar, _ -> check(jar.delete()) }

    @Test
    fun `a populated mirror still needs its own proof of delivery`() = rejectedDelivery("Missing delivery at mirror for sample:lib:1 (pom)", mirror = true) { _, _ -> }

    @Test
    fun `destinations must agree on the retained JAR even with individually matching receipts`() = rejectedDelivery("Conflicting delivery at central, mirror for sample:lib:1 (jar)", mirror = true) { jar, proof ->
        jar.writeText("different")
        proof.appendText(
            "mirror\tsample/lib/1/lib-1.pom\t${jar.resolveSibling("lib-1.pom").evidence().digest}\n" +
                "mirror\tsample/lib/1/lib-1.jar\t${jar.evidence().digest}\n",
        )
    }

    private fun rejectedDelivery(expected: String, mirror: Boolean = false, change: (File, File) -> Unit) = setup(object {
        val inputs = mapOf("libraries" to libraryInventory())
        val record = directory.resolve("release.record")
        val repository = directory.resolve("repo")
        val retained = Assignment(PublicationOwner(":libraries", ":lib", "main"), "1", PublicationAction.RETAIN, "unchanged")
        val jar = repository.resolve("sample/lib/1/lib-1.jar")
        val proof = directory.resolve("delivery.tsv")
        val replica = directory.resolve("mirror")
        val destinations = if (mirror) mapOf("central" to repository, "mirror" to replica) else mapOf("central" to repository)
    }) {
        record.writeReleaseRecord("2", mapOf(Coordinate("sample", "lib") to retained), inputs)
        jar.parentFile.mkdirs()
        jar.resolveSibling("lib-1.pom").writeText("<project/>")
        jar.writeText("original")
        proof.writeText(
            "delivered-v1\t${record.evidence().digest}\n" +
                "central\tsample/lib/1/lib-1.pom\t${jar.resolveSibling("lib-1.pom").evidence().digest}\n" +
                "central\tsample/lib/1/lib-1.jar\t${jar.evidence().digest}\n",
        )
        if (mirror) repository.copyRecursively(replica)
        change(if (mirror) replica.resolve(jar.relativeTo(repository)) else jar, proof)
    } exercise {
        runCatching { planFromInventories(inputs, record, null, "3", repository, destinations) }
    } verify { result ->
        result.exceptionOrNull()?.message
            .assertIsEqualTo(expected)
    }

    @Test
    fun `module redirects and version constraints supply references absent from the POM`() = setup(object {
        val root = Coordinate("sample", "root")
        val jvm = Coordinate("sample", "root-jvm")
        val library = Coordinate("sample", "library")
        val versions = mapOf(root to "1", jvm to "1", library to "2")
        val pom = descriptor("pom-default.xml", "<project/>")
        val module = descriptor(
            "module.json",
            """
            {
              "component": {"group":"sample","module":"root","version":"1"},
              "variants": [
                {"available-at":{"group":"sample","module":"root-jvm","version":"1"}},
                {"dependencyConstraints":[{"group":"sample","module":"library","version":{"requires":"2"}}]}
              ]
            }
            """.trimIndent(),
        )
        val publication = Publication(
            "1",
            mapOf(Role("pom", "") to pom, Role("module", "") to module),
            PublicationOwner(":libraries", ":root", "kotlinMultiplatform"),
        )
    }) exercise {
        publication.references(root, directory, versions)
    } verify { targets ->
        targets.all.assertIsEqualTo(setOf(jvm, library))
        targets.dependencies.assertIsEqualTo(setOf(jvm))
    }

    @Test
    fun `replacing a publication blocks selective staging even with the same inventory size`() = setup(object {
        val previous = directory.resolve("previous").apply { mkdirs() }
        val original = libraryInventory(artifact = "retired").copyTo(previous.resolve("libraries.tsv"))
        val candidate = libraryInventory(artifact = "replacement")
    }) exercise {
        runCatching { planFromInventories(mapOf("libraries" to candidate), previous, "1", "2", directory.resolve("repo")) }
    } verify { result ->
        result.exceptionOrNull()?.message
            .assertIsEqualTo("Inventory changed in libraries")
    }

    @Test
    fun `a missing previous inventory stops planning even with a complete candidate`() = setup(object {
        val previous = directory.resolve("previous").apply { mkdirs() }
        val candidate = libraryInventory()
    }) exercise {
        runCatching { planFromInventories(mapOf("libraries" to candidate), previous, "1", "2", directory.resolve("repo")) }
    } verify { result ->
        result.exceptionOrNull()?.message
            .assertIsEqualTo("Missing comparison inventory for libraries: ${previous.resolve("libraries.tsv")}")
    }

    @Test
    fun `a retained publication needs its JAR even when its POM is available`() = setup(object {
        val previous = directory.resolve("previous").apply { mkdirs() }
        val candidate = libraryInventory()
        val repository = directory.resolve("repo")
        val retained = repository.resolve("sample/lib/1")
    }) {
        candidate.copyTo(previous.resolve("libraries.tsv"))
        retained.mkdirs()
        retained.resolve("lib-1.pom").writeText("<project/>")
    } exercise {
        runCatching { planFromInventories(mapOf("libraries" to candidate), previous, "1", "2", repository) }
    } verify { result ->
        result.exceptionOrNull()?.message
            .assertIsEqualTo("Missing artifact ${retained.resolve("lib-1.jar")}")
    }

    @Test
    fun `an all-retained release still consumes its candidate version`() = setup(object {
        val inputs = mapOf("libraries" to libraryInventory())
        val record = directory.resolve("previous.record")
        val retained = Assignment(PublicationOwner(":libraries", ":lib", "main"), "1", PublicationAction.RETAIN, "unchanged")
    }) {
        record.writeReleaseRecord("2", mapOf(Coordinate("sample", "lib") to retained), inputs)
    } exercise {
        runCatching { planFromInventories(inputs, record, null, "2", directory.resolve("repo")) }
    } verify { result ->
        result.exceptionOrNull()?.message
            .assertIsEqualTo("Expected a fresh candidate version")
    }

    @Test
    fun `different comparison versions remain usable per build but cannot be exported as one version`() = setup(object {
        val library = libraryInventory()
        val client = libraryInventory("clients", "client", "2")
        val record = directory.resolve("previous.record")
        val assignments = listOf("libraries" to "lib", "clients" to "client").associate { (build, artifact) ->
            Coordinate("sample", artifact) to Assignment(PublicationOwner(":$build", ":$artifact", "main"), "3", PublicationAction.ADVANCE, "files jar")
        }
    }) exercise {
        record.writeReleaseRecord("3", assignments, mapOf("libraries" to library, "clients" to client))
        val versions = listOf("libraries", "clients").associateWith(record::selectiveComparisonVersion)
        versions to runCatching { record.readReleaseRecord().sharedComparisonVersion() }
    } verify { (versions, export) ->
        versions.assertIsEqualTo(mapOf("libraries" to "1", "clients" to "2"))
        export.exceptionOrNull()?.message
            .assertIsEqualTo("Cannot export one comparison version for {clients=2, libraries=1}. Configure each build explicitly.")
    }

    @Test
    fun `a substituted inventory fails the record checksum`() = rejectedRecord(
        "Selective release record checksum mismatch",
    ) { record, _ -> record.writeText(record.readText().replace("a".repeat(64), "b".repeat(64))) }

    @Test
    fun `a future record format cannot supply assignments`() = rejectedRecord(
        "Unsupported selective release record",
    ) { record, _ -> record.writeText(record.readText().replace("selective-release-v1", "selective-release-v2")) }

    @Test
    fun `an extra included build changes the record scope`() = rejectedRecord(
        "Release record build selection mismatch",
    ) { _, inputs -> inputs["clients"] = libraryInventory("clients", "client") }

    @Test
    fun `a different target cannot reuse the comparison inventory`() = rejectedRecord(
        "target mismatch (default vs linux)",
    ) { _, inputs ->
        val inventory = inputs.getValue("libraries")
        inventory.writeText(inventory.readText().replace("default", "linux"))
    }

    private fun rejectedRecord(message: String, change: (File, MutableMap<String, File>) -> Unit) = setup(object {
        val inputs = mutableMapOf("libraries" to libraryInventory())
        val record = directory.resolve("previous.record")
        val assignment = Assignment(PublicationOwner(":libraries", ":lib", "main"), "2", PublicationAction.ADVANCE, "files jar")
    }) {
        record.writeReleaseRecord("2", mapOf(Coordinate("sample", "lib") to assignment), inputs)
        change(record, inputs)
    } exercise {
        runCatching { planFromInventories(inputs, record, null, "3", directory.resolve("repo")) }
    } verify { result ->
        result.exceptionOrNull()?.message.assertIsEqualTo(message)
    }

    @Test
    fun `a previous directory still supplies assignments distinct from the comparison version`() = setup(object {
        val previous = directory.resolve("previous")
        val inputs = mapOf("libraries" to libraryInventory())
        val repository = directory.resolve("repo")
        val id = Coordinate("sample", "lib")
        val owner = PublicationOwner(":libraries", ":lib", "main")
    }) {
        inputs.getValue("libraries").copyTo(previous.resolve("libraries.tsv"))
        previous.resolve("plan.tsv").writeDecisions(mapOf(id to Assignment(owner, "2", PublicationAction.ADVANCE, "files jar")))
        val retained = repository.resolve("sample/lib/2").apply { mkdirs() }
        retained.resolve("lib-2.jar").createNewFile()
        retained.resolve("lib-2.pom").createNewFile()
    } exercise {
        planFromInventories(inputs, previous, null, "3", repository)
    } verify { plan ->
        plan.assignments.assertIsEqualTo(mapOf(id to Assignment(owner, "2", PublicationAction.RETAIN, "unchanged")))
    }

    @Test
    fun `a BOM imported only in the POM remains a build dependency`() = setup(object {
        val plugin = Coordinate("sample", "plugin")
        val bom = Coordinate("sample", "bom")
        val pom = descriptor(
            "pom-default.xml",
            """
            <project><dependencyManagement><dependencies><dependency>
              <groupId>sample</groupId><artifactId>bom</artifactId><version>1</version>
              <type>pom</type><scope> import </scope>
            </dependency></dependencies></dependencyManagement></project>
            """.trimIndent(),
        )
        val publication = Publication("1", mapOf(Role("pom", "") to pom), PublicationOwner(":plugins", ":plugin", "main"))
    }) exercise {
        publication.references(plugin, directory, mapOf(bom to "1"))
    } verify { targets ->
        targets.dependencies.assertIsEqualTo(setOf(bom))
        targets.all.assertIsEqualTo(setOf(bom))
    }

    @Test
    fun `a plugin constraint advances the plugin without requiring the library upload to build it`() = setup(object {
        val previous = directory.resolve("previous")
        val plugin = libraryInventory(
            "plugins",
            "plugin",
            pomText = """
                <project><dependencyManagement><dependencies><dependency>
                  <groupId>sample</groupId><artifactId>lib</artifactId><version>1</version>
                </dependency></dependencies></dependencyManagement></project>
            """.trimIndent(),
        )
        val inputs = mapOf("libraries" to libraryInventory(), "plugins" to plugin)
    }) {
        inputs.forEach { (build, file) -> file.copyTo(previous.resolve("$build.tsv")) }
        val library = inputs.getValue("libraries")
        library.writeText(library.readText().replace("a".repeat(64), "b".repeat(64)))
    } exercise {
        planFromInventories(inputs, previous, "1", "2", directory.resolve("repo"))
    } verify { plan ->
        plan.assignments.getValue(Coordinate("sample", "plugin")).action.assertIsEqualTo(PublicationAction.ADVANCE)
        plan.prerequisites.assertIsEqualTo(
            listOf(":plugins\t:plugin\t:libraries\t:lib:publishMainPublicationToSelectiveRepository\tpublishMainPublicationToSelectiveRepository"),
        )
    }

    private fun libraryInventory(build: String = "libraries", artifact: String = "lib", version: String = "1", pomText: String = "<project/>"): File {
        val pom = directory.resolve("$build/$artifact/build/publications/main/pom-default.xml")
        pom.parentFile.mkdirs()
        pom.writeText(pomText)
        val digest = pom.evidence().digest
        val prefix = ":$build\t:$artifact\tmain\tsample\t$artifact\t$version"
        return directory.resolve("$build/build/publication-fingerprints.tsv").apply {
            parentFile.mkdirs()
            writeText(
                "publication-fingerprints-v1\t$version\tdefault\tcomplete\n" +
                    "$prefix\tpom\t\t${pom.length()}\t$digest\n" +
                    "$prefix\tjar\t\t10\t${"a".repeat(64)}\n",
            )
        }
    }

    private fun descriptor(name: String, text: String) = directory.resolve(name).apply { writeText(text) }.evidence()

    private fun File.evidence() = Evidence(length(), MessageDigest.getInstance("SHA-256").digest(readBytes()).toHexString())
}
