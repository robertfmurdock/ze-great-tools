package com.zegreatrob.tools.adapter.git

import com.zegreatrob.tools.InternalToolsApi

@InternalToolsApi
expect fun runProcess(args: List<String>, workingDirectory: String, env: Map<String, String> = mapOf()): String
