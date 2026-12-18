package com.zegreatrob.tools.tagger.core

import com.zegreatrob.tools.InternalToolsApi
import com.zegreatrob.tools.adapter.git.GitAdapter

data class TaggerCore @InternalToolsApi constructor(val adapter: GitAdapter)
