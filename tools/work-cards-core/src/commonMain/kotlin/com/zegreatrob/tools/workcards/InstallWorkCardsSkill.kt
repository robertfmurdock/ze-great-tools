@file:OptIn(com.zegreatrob.tools.InternalToolsApi::class)

package com.zegreatrob.tools.workcards

import com.zegreatrob.tools.InternalToolsApi

@InternalToolsApi
fun installWorkCardsSkill(workspace: WorkspaceFile, markdown: String, target: String = "agents", force: Boolean = false): String {
    val path = skillPath(target)
    val file = workspace.skillFile(path)
    return try {
        file.install(path, markdown, force)
    } catch (failure: WorkspaceFailure) {
        throw IllegalArgumentException("Cannot install $path: ${failure.message}", failure)
    }
}

private fun skillPath(target: String) = when (target) {
    "agents" -> ".agents/skills/work-cards/SKILL.md"
    "claude" -> ".claude/skills/work-cards/SKILL.md"
    else -> "${target.trimEnd('/')}/SKILL.md"
}

private fun WorkspaceFile.install(path: String, markdown: String, force: Boolean): String {
    if (isFile) {
        if (readText() == markdown) return "Unchanged $path"
        require(force) { "$path differs from the generated skill. Review it and use --force to replace it." }
        replaceSkillFile(markdown)
        return "Updated $path"
    }
    createSkillFile(markdown)
    return "Installed $path"
}

private fun WorkspaceFile.skillFile(path: String): WorkspaceFile {
    val parts = path.split('/')
    require(parts.none { it.isBlank() || it == "." || it == ".." || '\\' in it || ':' in it }) {
        "Use a project-relative skill directory with forward slashes: $path"
    }
    return parts.fold(this) { parent, name ->
        val file = parent.resolve(name)
        require(!file.isSymbolicLink()) { "Cannot install through a symbolic link: $path" }
        file
    }
}
