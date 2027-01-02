package com.zegreatrob.tools.archive

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.archive.internal.assignment
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class MavenGenerationTest {
    @TempDir lateinit var root: File

    @Test
    fun wrongManagedGroupCannotDisableDependencyVerification() = setup(object {
        val stage = Stage()
        val wrong = ArchivePublication("libraries", "exampl")
        val archive = stage.write()
    }) exercise {
        runCatching { wrong.readMavenArchive("2.0.0", archive) }.exceptionOrNull()
    } verify { failure ->
        failure?.message.assertIsEqualTo("Unexpected managed group for example:app")
    }

    @Test
    fun staleChecksumCannotEnterTheDeliveryArchive() = setup(Stage()) {
        File("$pom.sha256").writeText("0".repeat(64))
    } exercise {
        runCatching { write() }.exceptionOrNull()
    } verify { failure ->
        failure?.message.assertIsEqualTo("Wrong checksum for example/app/2.0.0/app-2.0.0.pom.sha256")
        output.exists().assertIsEqualTo(false)
    }

    @Test
    fun replacingTheInventoryAndRepositoryAfterMetadataVerificationCannotChangeTheArchive() = setup(Stage()) {
        pom.appendText("\n")
        capture()
    } exercise {
        runCatching { write() }.exceptionOrNull()
    } verify { failure ->
        failure?.message.assertIsEqualTo("Corrupt Maven file example/app/2.0.0/app-2.0.0.pom")
        output.exists().assertIsEqualTo(false)
    }

    private inner class Stage {
        val output = root.resolve("central.zip")
        val repository = root.resolve("repository")
        val pom = repository.resolve("example/app/2.0.0/app-2.0.0.pom").apply {
            parentFile.mkdirs()
            writeText("<project><groupId>example</groupId><artifactId>app</artifactId><version>2.0.0</version></project>")
            File("$this.asc").writeText("signature")
            copyTo(root.resolve("app/build/publications/main/pom-default.xml"))
        }
        val inventory = root.resolve("inventory.tsv")

        fun capture() {
            inventory.writeText(
                "publication-fingerprints-v1\t2.0.0\tdefault\tcomplete\n" +
                    ":libraries\t:app\tmain\texample\tapp\t2.0.0\tpom\t\t${pom.length()}\t${pom.digest()}\n",
            )
        }

        private val plan = root.resolve("plan.tsv").apply {
            capture()
            writeText(
                "publication-plan-v1\t2.0.0\t0.0.0\t${inventory.digest()}\tevidence\tfull: first-release\t${pom.length()}\t${pom.length()}\n" +
                    "Central\texample:app\t2.0.0\tadvance\tnew\n",
            )
        }
        val approved = ArchivePublication("libraries", "example").assignment(plan, inventory, "2.0.0")
        private val generation = approved.verifyMavenGeneration(inventory, root)
        fun write() = output.also { generation.writeMavenArchive(repository, "a".repeat(40), it) }
    }
}
