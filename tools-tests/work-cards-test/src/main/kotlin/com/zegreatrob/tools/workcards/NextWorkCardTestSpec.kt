package com.zegreatrob.tools.workcards

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

interface NextWorkCardTestSpec {
    var workspace: File
    fun configure()
    fun suggest(prefix: String): Result<String>

    @BeforeTest fun createWorkspace() {
        workspace = createTempDirectory("work-cards").toFile()
    }

    @AfterTest fun deleteWorkspace() {
        workspace.deleteRecursively()
    }

    @Test fun findsMaximumAcrossConfiguredLocations() = setup(object {}) {
        configure()
        workspace.resolve("cards").mkdirs()
        workspace.resolve("done").mkdirs()
        workspace.resolve("cards/tool-0011-a.md").writeText("")
        workspace.resolve("done/TOOL-10-a.md").writeText("")
        workspace.resolve("cards/TOOL-10-duplicate.md").writeText("")
        workspace.resolve("cards/OTHER-99999999999999999999-a.md").writeText("")
    } exercise { suggest("TOOL") } verify { it.getOrNull().assertIsEqualTo("TOOL-12") }

    @Test fun emptyLocationsStartAtOne() = setup(object {}) {
        configure()
        workspace.resolve("cards").mkdirs()
        workspace.resolve("done").mkdirs()
    } exercise { suggest("tool") } verify { it.getOrNull().assertIsEqualTo("tool-1") }

    @Test fun missingDirectoryFails() = setup(object {}) {
        configure()
        workspace.resolve("cards").mkdirs()
    } exercise { suggest("TOOL") } verify { it.exceptionOrNull()?.message?.contains("done").assertIsEqualTo(true) }

    @Test fun invalidPrefixFails() = setup(object {}) {
        configure()
        workspace.resolve("cards").mkdirs()
        workspace.resolve("done").mkdirs()
    } exercise { suggest("TOOL-1") } verify { it.exceptionOrNull()?.message?.contains("Invalid work card prefix").assertIsEqualTo(true) }

    @Test fun overflowFails() = setup(object {}) {
        configure()
        workspace.resolve("cards").mkdirs()
        workspace.resolve("done").mkdirs()
        workspace.resolve("done/TOOL-2147483647-limit.md").writeText("")
    } exercise { suggest("TOOL") } verify { it.exceptionOrNull()?.message?.contains("exceeds supported range").assertIsEqualTo(true) }
}
