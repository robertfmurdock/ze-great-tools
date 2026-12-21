package com.zegreatrob.tools.tagger

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.gradle.testfixtures.ProjectBuilder
import kotlin.io.path.createTempDirectory
import kotlin.test.Test

class GithubReleaseUploadCommandTest {
    @Test
    fun retryAfterConcurrentUploadListsOncePerRunAndSkipsOnlyExactNames() = setup(UploadFixture()) {
        gh(
            """
            case "$2" in
                view) cat inventory ;;
                upload)
                    [ "$#" = 4 ] || exit 2
                    printf '%s\n' "${'$'}{4##*/}" >> inventory
                    if [ "$4" = "other.zip" ]; then exit 1; fi
                    ;;
            esac
            """.trimIndent(),
        )
    } exercise {
        List(3) { upload("cli 1X2.zip", "other.zip", "cli 1.2.zip", "copy/cli 1.2.zip") }
    } verify { attempts ->
        calls.readLines().assertIsEqualTo(
            listOf(
                "view",
                "upload cli 1X2.zip",
                "upload other.zip",
                "view",
                "upload cli 1.2.zip",
                "view",
            ),
        )
        attempts.assertIsEqualTo(listOf(1, 0, 0))
    }

    @Test
    fun failedListingStopsBeforeAnyUpload() = setup(UploadFixture()) {
        gh("""if [ "$2" = view ]; then exit 1; fi""")
    } exercise {
        upload("cli.zip")
    } verify { status ->
        calls.readLines().assertIsEqualTo(listOf("view"))
        status.assertIsEqualTo(1)
    }

    private class UploadFixture : AutoCloseable {
        private val directory = createTempDirectory().toFile().canonicalFile
        private val project by lazy { ProjectBuilder.builder().withProjectDir(directory).build() }
        val calls = directory.resolve("calls")

        fun gh(response: String) {
            directory.resolve("inventory").createNewFile()
            directory.resolve("gh").apply {
                writeText("#!/bin/sh\nif [ \"$2\" = view ]; then echo view; else echo \"$2 $4\"; fi >> calls\n$response\n")
                check(setExecutable(true))
            }
        }

        fun upload(vararg files: String): Int {
            val arguments = project.objects.newInstance(GithubReleaseUploadArguments::class.java).apply {
                version.set("1.2.3")
                projectDirectory.set(directory)
                assets.from(files.map(directory::resolve))
            }
            val process = ProcessBuilder(listOf("sh") + arguments.asArguments())
                .directory(directory)
                .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .redirectError(ProcessBuilder.Redirect.INHERIT)
                .apply { environment()["PATH"] = "$directory:${System.getenv("PATH")}" }
            return process.start().waitFor()
        }

        override fun close() {
            directory.deleteRecursively()
        }
    }
}
