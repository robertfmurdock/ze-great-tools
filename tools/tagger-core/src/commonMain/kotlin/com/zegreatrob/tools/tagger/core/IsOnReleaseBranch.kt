package com.zegreatrob.tools.tagger.core

import com.zegreatrob.tools.InternalToolsApi

@InternalToolsApi
fun TaggerCore.isOnReleaseBranch(
    releaseBranch: String?,
) = adapter.status().head == releaseBranch
