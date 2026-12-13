package com.zegreatrob.tools.workcards

data class IncomingReference(val source: String, val line: Int, val target: String)

data class IncomingReferenceReport(val cardId: String, val references: List<IncomingReference>) {
    fun toText(): String {
        val matches = references.map { "${it.source}:${it.line} → ${it.target}" }
            .ifEmpty { listOf("No matching Markdown links found.") }
        return (listOf("Incoming references to $cardId") + matches).joinToString("\n")
    }
}

fun WorkCardLayout.incomingReferences(card: WorkCard): IncomingReferenceReport {
    val root = workspace.absoluteFile.normalize()
    val targets = listOf(activeDirectory, archivedDirectory)
        .map { root.resolve(it).resolve(WorkspaceFile(card.path).name).normalize() }
        .toSet()
    val files = root.workspaceFiles()
        .filter(::isMarkdownFile)
    val cardFiles = listOf(activeDirectory, archivedDirectory).asSequence()
        .map { root.resolve(it).normalize() }
        .filterNot { it.isSymbolicLink() }
        .flatMap { it.listFiles().orEmpty().asSequence() }
        .filter(::isMarkdownFile)
    val references = (files + cardFiles).distinct()
        .sortedBy { it.relativeTo(root).invariantSeparatorsPath }
        .flatMap { file -> referencesIn(file, root, targets).asSequence() }
        .toList()
    return IncomingReferenceReport(card.id, references)
}

private fun isMarkdownFile(file: WorkspaceFile) = file.isFile && !file.isSymbolicLink() && file.extension.equals("md", ignoreCase = true)

private val inlineLink = Regex("""\]\(<?([^\s>)]+)>?\)""")

private fun referencesIn(file: WorkspaceFile, root: WorkspaceFile, targets: Set<WorkspaceFile>): List<IncomingReference> = file.readLines().flatMapIndexed { index, line ->
    inlineLink.findAll(line).mapNotNull { match ->
        val destination = match.groupValues[1]
        val path = destination.substringBefore('#')
        if (path.isEmpty() || path.startsWith("//") || ':' in path) return@mapNotNull null
        val target = if (path.startsWith('/')) root.resolve(path.removePrefix("/")) else file.parentFile.resolve(path)
        val normalized = target.normalize()
        if (normalized !in targets) return@mapNotNull null
        IncomingReference(
            file.relativeTo(root).invariantSeparatorsPath,
            index + 1,
            normalized.relativeTo(root).invariantSeparatorsPath + destination.substring(path.length),
        )
    }.toList()
}

private fun WorkspaceFile.workspaceFiles(): Sequence<WorkspaceFile> = listFiles().orEmpty().asSequence().flatMap { file ->
    when {
        !file.isDirectory -> sequenceOf(file)
        file.name.startsWith('.') || file.name == "build" || file.isSymbolicLink() -> emptySequence()
        else -> file.workspaceFiles()
    }
}
