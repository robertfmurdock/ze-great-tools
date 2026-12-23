package com.zegreatrob.tools.plugins

import com.zegreatrob.tools.PublishedCentralPlan
import com.zegreatrob.tools.PublishedDelivery
import java.time.LocalDate

internal typealias CentralPlan = PublishedCentralPlan<MavenArchive>

internal fun writeStatus(archive: MavenArchive, context: String, state: String) {
    val fields = if (state == "deferred") arrayOf("-f", "state=pending", "-f", "description=$DEFERRAL") else arrayOf("-f", "state=$state")
    gh("api", "repos/$REPO/statuses/${archive.sha}", "--silent", "-f", "context=distribution/${archive.version}/$context", *fields)
}

internal fun centralPlan(
    required: List<RequiredPublication>,
    date: LocalDate,
    fresh: String?,
    stagingClear: Boolean,
    history: (String) -> DeliveryHistory,
    remote: (String) -> String?,
) = PublishedDelivery.central(
    required,
    date.isBefore(MavenReleasesPaused.resumeOn),
    fresh,
    stagingClear,
    { history(it).states },
    remote,
)
