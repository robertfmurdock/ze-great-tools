package com.zegreatrob.tools.workcards

import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Optional
import javax.inject.Inject

/** Policy for a missing or blank value in [field]. */
abstract class WorkCardRuleSpec @Inject constructor(@get:Input val field: String) {
    /** One of report, warn or fail. */
    @get:Input
    abstract val onMissing: Property<String>

    /** One of active, archived or all. */
    @get:Input
    abstract val status: Property<String>

    /** Why the team needs the field. */
    @get:Input
    abstract val reason: Property<String>

    /** Include only this prefix and numbers starting at this ID. */
    @get:Input
    @get:Optional
    abstract val fromId: Property<String>

    internal fun toRule() = WorkCardRule(field, onMissing.get(), status.get(), reason.get(), fromId.orNull)
}
