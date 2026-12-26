package com.zegreatrob.tools.plugins

import com.zegreatrob.testmints.setup
import org.jetbrains.kotlin.konan.target.KonanTarget
import kotlin.test.Test
import kotlin.test.assertEquals

class NativeCliTest {
    @Test
    fun localCheckSelectsOnlyRunnableTargets() = setup(object {
        val tasks = listOf("check")
    }) exercise {
        listOf(
            nativeCliSelection(null, false, tasks, KonanTarget.MACOS_ARM64),
            nativeCliSelection(null, false, tasks, KonanTarget.LINUX_X64),
            nativeCliSelection(null, false, tasks, null),
            nativeCliSelection(null, false, tasks, KonanTarget.MACOS_X64),
            nativeCliSelection(null, false, tasks, KonanTarget.MINGW_X64),
        )
    } verify { targets ->
        assertEquals(listOf("macosArm64", "linuxX64", null, null, null), targets)
    }

    @Test
    fun actionsSelectsNativeOnlyWhenRequestedByTheWorkflow() = setup(object {
        fun actions(task: String, target: String? = null) = nativeCliSelection(target, true, listOf(task), KonanTarget.LINUX_X64)
    }) exercise {
        listOf(actions("releaseAndDistribute"), actions("release"), actions("build"), actions("checkRelease", "linuxX64"))
    } verify { targets ->
        assertEquals(listOf(null, null, null, "linuxX64"), targets)
    }

    @Test
    fun scopedChecksUseTheHostWhilePreviewUsesPublicationTargets() = setup(object {
        fun local(task: String) = nativeCliSelection(null, false, listOf(task), KonanTarget.LINUX_X64)
    }) exercise {
        listOf(local(":command-line-tools:digger-cli:check"), local("build"), local("planPublication"), local("aggregateFingerprints"))
    } verify { targets ->
        assertEquals(listOf("linuxX64", "linuxX64", null, null), targets)
    }
}
