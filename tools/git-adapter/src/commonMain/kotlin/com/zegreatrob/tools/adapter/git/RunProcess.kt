package com.zegreatrob.tools.adapter.git

import com.zegreatrob.tools.InternalToolsApi

@InternalToolsApi
expect fun runProcess(args: List<String>, workingDirectory: String, env: Map<String, String> = mapOf()): String

@InternalToolsApi
class PublisherTimeout : Exception("Publisher query timed out")

internal expect fun runPublisher(args: List<String>, directory: String, env: Map<String, String>, timeoutMillis: Int): String
