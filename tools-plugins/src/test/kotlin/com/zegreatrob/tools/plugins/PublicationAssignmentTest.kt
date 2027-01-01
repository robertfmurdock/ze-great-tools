package com.zegreatrob.tools.plugins

import com.zegreatrob.testmints.setup
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class PublicationAssignmentTest {
    @TempDir
    lateinit var directory: File

    @Test
    fun checkReleaseUsesTheRetainedLibraryVersionInsteadOfTheCandidate() = setup(
        plannedRelease(approvedGroup = "com.zegreatrob.tools"),
    ) exercise {
        root.plannedPublication(root.rootDir)?.assign(root)
    } verify {
        assertEquals("1.0.0", core.version)
    }

    @Test
    fun producerCannotApplyAPlanApprovedForAnotherManagedGroup() = setup(
        plannedRelease(approvedGroup = "other.group"),
    ) exercise {
        runCatching { root.plannedPublication(root.rootDir)?.assign(root) }.exceptionOrNull()
    } verify { failure ->
        assertEquals("Archive policy changed since planning", failure?.message)
        assertEquals("2.0.0", core.version)
    }

    private fun plannedRelease(approvedGroup: String) = object {
        val root = ProjectBuilder.builder().withProjectDir(directory).build()
        val core = ProjectBuilder.builder().withParent(root).withName("core").build()

        init {
            root.version = "2.0.0"
            core.version = root.version
            root.gradle.startParameter.setTaskNames(listOf("checkRelease"))
            directory.writeApprovedPublication(approvedGroup)
        }
    }

    @Test
    fun missingTargetCannotInheritCandidateVersion() = setup(object {
        val manifest = directory.resolve("inventory").apply {
            writeText("publication-fingerprints-v1\t1.0.0\tdefault\tcomplete\n")
            for (artifact in listOf("core", "core-jvm")) {
                appendText(":tools\t:core\tmain\tcom.zegreatrob.tools\t$artifact\t1.0.0\tpom\t\t42\t${"a".repeat(64)}\n")
            }
        }
        val plan = directory.resolve("plan").apply {
            writeText("publication-plan-v1\t2.0.0\t1.0.0\t${manifest.digest()}\tevidence\tselective\t0\t84\nPortal\t${dashboard.name}\t2.0.0\tadvance\tnew\n")
            appendText("Central\tcom.zegreatrob.tools:core\t1.0.0\tretain\tunchanged\n")
        }
    }) exercise {
        runCatching { publicationAssignment(plan, manifest, "2.0.0") }.exceptionOrNull()
    } verify {
        assertEquals("Missing assignment for com.zegreatrob.tools:core-jvm", it?.message)
    }

    @Test
    fun advancedBomCannotConstrainRetainedPluginToSkippedVersion() = setup(object {
        val versions = mapOf("com.zegreatrob.tools:plugin" to "1.0.0")
        val bom = directory.resolve("bom.pom").apply {
            writeText(
                """
                <project>
                  <groupId>com.zegreatrob.tools</groupId><artifactId>bom</artifactId><version>2.0.0</version>
                  <dependencyManagement><dependencies><dependency>
                    <groupId>com.zegreatrob.tools</groupId><artifactId>plugin</artifactId><version>2.0.0</version>
                  </dependency></dependencies></dependencyManagement>
                </project>
                """.trimIndent(),
            )
        }
    }) exercise {
        runCatching { pomReferences(bom, "com.zegreatrob.tools:bom", "2.0.0", versions::get) }.exceptionOrNull()
    } verify {
        assertEquals("Unexpected managed dependency version in com.zegreatrob.tools:bom", it?.message)
    }
}

internal fun File.writeApprovedPublication(approvedGroup: String) {
    val manifest = resolve("build/planned/publication-fingerprints.tsv")
    manifest.parentFile.mkdirs()
    manifest.writeText(
        "publication-fingerprints-v1\t1.0.0\tdefault\tcomplete\n" +
            ":tools\t:core\tmain\texample\tcore-jvm\t1.0.0\tpom\t\t42\t${"a".repeat(64)}\n",
    )
    resolve("build/publication-plan.tsv").writeText(
        "publication-plan-v1\t2.0.0\t1.0.0\t${manifest.digest()}\tevidence\tselective\t0\t42\n" +
            "Portal\t${dashboard.name}\t2.0.0\tadvance\tnew\n" +
            "Central\texample:core-jvm\t1.0.0\tretain\tunchanged\n",
    )
    resolve("build/planned/preview.sha256").writeText("tools\t$approvedGroup\t${dashboard.name}\ttrue\tchecksum")
}
