package com.zegreatrob.tools.digger.cli

import com.zegreatrob.tools.digger.core.DiggerCore
import com.zegreatrob.tools.digger.json.DiggerConfig
import com.zegreatrob.tools.digger.json.toJsonString

class CurrentContributionData internal constructor(injectedWarnings: List<String>) :
    ContributionCommand(
        injectedWarnings,
        "help/current-contribution-data.md",
        "currentContributionData.json",
    ) {
    constructor() : this(emptyList())

    override fun report(core: DiggerCore, config: DiggerConfig) = core.currentContributionData().toJsonString()
}
