package com.zegreatrob.tools.plugins

import com.zegreatrob.testmints.setup
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class PublicationAssignmentTest {
    @TempDir
    lateinit var directory: File

    @Test
    fun missingTargetCannotInheritCandidateVersion() = setup(object {
        val manifest = directory.resolve("inventory").apply {
            writeText("publication-fingerprints-v1\t1.0.0\tdefault\tcomplete\n")
            for (artifact in listOf("core", "core-jvm")) {
                appendText(":tools\t:core\tmain\tcom.zegreatrob.tools\t$artifact\t1.0.0\tpom\t\t42\t${"a".repeat(64)}\n")
            }
        }
        val plan = directory.resolve("plan").apply {
            writeText("publication-plan-v1\t2.0.0\t1.0.0\t${manifest.digest()}\tevidence\tselective\t0\t84\n")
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
        assertEquals("Unexpected Tools dependency version in com.zegreatrob.tools:bom", it?.message)
    }
}
