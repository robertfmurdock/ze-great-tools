package com.zegreatrob.tools.plugins

import com.zegreatrob.testmints.setup
import org.gradle.testkit.runner.GradleRunner
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class RehearsePublicationTest {
    @TempDir
    lateinit var directory: File

    @Test
    fun stagesOnlyCandidatePomAlongsideRetainedPom() = setup(object {
        val repository = directory.resolve("repository")
        val retained = "com/zegreatrob/tools/base/1.0.0/base-1.0.0.pom"
        val addition = "com/zegreatrob/tools/app/2.0.0/app-2.0.0.pom"
        val base = pom("base", "1.0.0")
        val oldApp = row("app", "1.0.0", pom("app", "1.0.0"))
        val app = pom("app", "2.0.0")
        val runner = GradleRunner.create().withProjectDir(directory).withPluginClasspath()
            .withArguments("stage", "--repository=$repository", "--configuration-cache")

        init {
            base.copyTo(repository.resolve(retained))
            val preview = directory.resolve("preview.tsv")
            preview.writeText("publication-fingerprints-v1\t1.0.0\tdefault\tcomplete\n" + oldApp + row("base", "1.0.0", base))
            directory.resolve("generated.tsv").writeText("publication-fingerprints-v1\t2.0.0\tdefault\tcomplete\n" + row("app", "2.0.0", app) + row("base", "1.0.0", base))
            directory.resolve("plan.tsv").writeText(
                "publication-plan-v1\t2.0.0\t1.0.0\t${preview.digest()}\tlocal\tselective\t${app.length()}\t${app.length() + base.length()}\n" +
                    "Portal\t${dashboard.name}\t2.0.0\tadvance\tnew\n" +
                    "Central\tcom.zegreatrob.tools:app\t2.0.0\tadvance\tchanged pom\n" +
                    "Central\tcom.zegreatrob.tools:base\t1.0.0\tretain\tunchanged\n",
            )
            directory.resolve("settings.gradle.kts").writeText("rootProject.name = \"fixture\"")
            directory.resolve("build.gradle.kts").writeText(
                """
                plugins { id("com.zegreatrob.tools.plugins.publication-versions") }
                tasks.register<com.zegreatrob.tools.plugins.RehearsePublication>("stage") {
                    candidate.set("2.0.0")
                    plan.set(layout.projectDirectory.file("plan.tsv"))
                    preview.set(layout.projectDirectory.file("preview.tsv"))
                    generated.set(layout.projectDirectory.file("generated.tsv"))
                    toolsDirectory.set(layout.projectDirectory)
                }
                """.trimIndent(),
            )
        }
    }) exercise {
        runner.build()
    } verify {
        assertEquals(
            mapOf(retained to base.readText(), addition to app.readText()),
            repository.walk().filter { it.isFile }.associate { it.relativeTo(repository).path to it.readText() },
        )
    }

    private fun pom(name: String, version: String) = directory.resolve("$name/build/publications/main/pom-default.xml").apply {
        parentFile.mkdirs()
        writeText("<project><groupId>com.zegreatrob.tools</groupId><artifactId>$name</artifactId><version>$version</version></project>")
    }

    private fun row(name: String, version: String, pom: File) = ":tools\t:$name\tmain\tcom.zegreatrob.tools\t$name\t$version\tpom\t\t${pom.length()}\t${pom.digest()}\n"
}
