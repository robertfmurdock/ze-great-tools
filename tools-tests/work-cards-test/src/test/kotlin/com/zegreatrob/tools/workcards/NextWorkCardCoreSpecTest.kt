package com.zegreatrob.tools.workcards

import java.io.File

class NextWorkCardCoreSpecTest : NextWorkCardTestSpec {
    override lateinit var workspace: File
    override fun configure() = Unit
    override fun suggest(prefix: String) = runCatching {
        WorkCardLayout(workspace, "cards", "done").suggestNextWorkCardId(prefix)
    }
}
