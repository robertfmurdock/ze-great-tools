package com.zegreatrob.tools.plugins.markdownlinks

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.TaskAction
import org.gradle.process.ExecOperations
import org.gradle.work.DisableCachingByDefault
import java.io.ByteArrayOutputStream
import javax.inject.Inject

@DisableCachingByDefault(because = "Link targets are checked against the current working tree")
abstract class CheckMarkdownLinks : DefaultTask() {
    @get:Inject
    abstract val execOperations: ExecOperations

    @get:Internal
    abstract val repositoryRoot: DirectoryProperty

    @TaskAction
    fun check() {
        val root = repositoryRoot.get().asFile
        val brokenLinks = MarkdownLinkChecker(root).brokenLinks(trackedMarkdown())
        if (brokenLinks.isNotEmpty()) {
            logger.error(brokenLinks.joinToString("\n") { "${it.source}:${it.line}: ${it.problem} `${it.target}`" })
            throw GradleException("Found ${brokenLinks.size} broken Markdown links.")
        }
    }

    private fun trackedMarkdown(): List<String> {
        val output = ByteArrayOutputStream()
        execOperations.exec {
            workingDir(repositoryRoot)
            commandLine("git", "ls-files", "-z", "--", "*.md")
            standardOutput = output
        }
        return output.toString(Charsets.UTF_8).split('\u0000').filter(String::isNotEmpty)
    }
}
