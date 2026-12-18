@file:OptIn(com.zegreatrob.tools.InternalToolsApi::class)

package com.zegreatrob.tools.workcards

class NextWorkCardCoreSpecTest : NextWorkCardTestSpec {
    override lateinit var workspace: TestWorkspace
    override fun configure() = Unit
    override fun suggest(prefix: String) = runCatching {
        WorkCardLayout(WorkspaceFile(workspace.path), "cards", "done").suggestNextWorkCardId(prefix)
    }
}
