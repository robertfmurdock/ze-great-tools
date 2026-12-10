package com.zegreatrob.tools.plugins.markdownlinks

import org.commonmark.node.Code
import org.commonmark.node.Heading
import org.commonmark.node.Image
import org.commonmark.node.Link
import org.commonmark.node.Node
import org.commonmark.node.Text
import org.commonmark.parser.IncludeSourceSpans
import org.commonmark.parser.Parser
import java.io.File
import java.net.URLDecoder

class MarkdownLinkChecker(
    private val root: File,
) {
    private val parser = Parser.builder().includeSourceSpans(IncludeSourceSpans.BLOCKS_AND_INLINES).build()
    private val anchorsByFile = mutableMapOf<File, Set<String>>()

    fun brokenLinks(markdownPaths: List<String>): List<BrokenLink> = markdownPaths.flatMap(::brokenLinksIn)

    private fun brokenLinksIn(path: String): List<BrokenLink> {
        val source = root.resolve(path)
        return parse(source).descendants()
            .mapNotNull(::linkReference)
            .filterNot { it.destination.isExternal() }
            .mapNotNull { link -> problemWith(source, link.destination)?.let { BrokenLink(path, link.line, link.destination, it) } }
            .toList()
    }

    private fun problemWith(
        source: File,
        destination: String,
    ): String? {
        val path = destination.substringBefore("#")
        val fragment = destination.substringAfter("#", "")
        val target = if (path.isEmpty()) source else resolve(source, path.decoded())
        return when {
            !target.exists() -> "missing file"
            fragment.isEmpty() || target.extension != "md" -> null
            fragment.decoded() in headingAnchors(target) -> null
            else -> "missing heading"
        }
    }

    private fun resolve(
        source: File,
        path: String,
    ): File = if (path.startsWith("/")) root.resolve(path.removePrefix("/")) else source.parentFile.resolve(path)

    private fun headingAnchors(file: File): Set<String> = anchorsByFile.getOrPut(file.canonicalFile) {
        parse(file).descendants()
            .filterIsInstance<Heading>()
            .map { githubSlug(it.textContent()) }
            .toList()
            .withDuplicateSuffixes()
            .toSet()
    }

    private fun parse(file: File): Node = parser.parse(file.readText())
}

private data class LinkReference(
    val line: Int,
    val destination: String,
)

private fun linkReference(node: Node): LinkReference? = when (node) {
    is Link -> LinkReference(node.line(), node.destination)
    is Image -> LinkReference(node.line(), node.destination)
    else -> null
}

private fun Node.line() = sourceSpans.first().lineIndex + 1

private fun Node.children(): Sequence<Node> = generateSequence(firstChild) { it.next }

private fun Node.descendants(): Sequence<Node> = children().flatMap { sequenceOf(it) + it.descendants() }

private fun Node.textContent(): String = when (this) {
    is Text -> literal
    is Code -> literal
    else -> children().joinToString("") { it.textContent() }
}

private val scheme = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*:")

private fun String.isExternal() = startsWith("//") || scheme.containsMatchIn(this)

private fun String.decoded() = URLDecoder.decode(replace("+", "%2B"), Charsets.UTF_8)

private val nonSlugCharacters = Regex("[^\\p{L}\\p{M}\\p{N}\\p{Pc} -]")

private fun githubSlug(text: String) = text.lowercase().replace(nonSlugCharacters, "").replace(' ', '-')

private fun List<String>.withDuplicateSuffixes(): List<String> = mapIndexed { index, slug ->
    val earlier = take(index).count { it == slug }
    if (earlier == 0) slug else "$slug-$earlier"
}
