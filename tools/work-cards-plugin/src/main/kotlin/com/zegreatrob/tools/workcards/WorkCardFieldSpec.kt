@file:OptIn(com.zegreatrob.tools.InternalToolsApi::class)

package com.zegreatrob.tools.workcards

import org.gradle.api.Named
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Optional
import javax.inject.Inject

/** A `listWorkCards` field read from either [frontmatterKey] or the combination of [section] and [pattern]. */
abstract class WorkCardFieldSpec @Inject constructor(private val name: String) : Named {
    @Input
    override fun getName() = name

    @get:Input
    @get:Optional
    abstract val section: Property<String>

    @get:Input
    @get:Optional
    abstract val pattern: Property<String>

    @get:Input
    @get:Optional
    abstract val frontmatterKey: Property<String>

    @get:Input
    @get:Optional
    abstract val missing: Property<String>

    internal fun toField() = WorkCardField.from(name, missing.orNull, section.orNull, pattern.orNull, frontmatterKey.orNull)
}
