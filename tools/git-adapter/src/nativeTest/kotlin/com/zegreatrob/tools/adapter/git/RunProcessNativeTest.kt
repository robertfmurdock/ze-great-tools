@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.zegreatrob.tools.adapter.git

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.test.git.createTempDirectory
import com.zegreatrob.tools.test.git.removeDirectory
import platform.posix.F_GETFD
import platform.posix.fcntl
import platform.posix.symlink
import kotlin.test.Test

class RunProcessNativeTest {

    @Test
    fun runsGitFromOverriddenPathWithLiteralArguments() = setup(object {
        val directory = createTempDirectory()
        val args = listOf("git", "-c", "printf '%s|%s' \"\$1\" \"\$2\"", "git", "茶 with milk", "%n")
    }) {
        check(symlink("/bin/sh", "$directory/git") == 0)
    } exercise {
        runProcess(args, directory, mapOf("PATH" to "/missing:$directory"))
    } verifyAnd { output ->
        output.assertIsEqualTo("茶 with milk|%n")
    } teardown {
        removeDirectory(directory)
    }

    @Test
    fun repeatedGitLaunchesReleaseTheirDescriptors() = setup(object {
        val args = listOf("git", "--version")
    }) exercise {
        runProcess(args, ".")
        val afterFirst = openDescriptors()
        repeat(16) { runProcess(args, ".") }
        afterFirst to openDescriptors()
    } verify { (afterFirst, afterRepeated) ->
        afterRepeated.assertIsEqualTo(afterFirst)
    }

    private fun openDescriptors() = (0..255).count { fcntl(it, F_GETFD) >= 0 }
}
