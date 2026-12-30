package com.zegreatrob.tools.tagger.core

import com.zegreatrob.tools.InternalToolsApi
import com.zegreatrob.tools.adapter.git.GitAdapter

data class TaggerCore @InternalToolsApi constructor(val adapter: GitAdapter) {
    @InternalToolsApi
    object Defaults {
        // Release commands share this policy. A version query never writes a calculation record.
        const val RELEASE_PROVENANCE = "disabled"
        const val FAIL_ON_TAG_CONFLICT = false
    }
}
