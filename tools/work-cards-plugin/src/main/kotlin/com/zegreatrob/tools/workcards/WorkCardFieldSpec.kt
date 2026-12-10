package com.zegreatrob.tools.workcards

import org.gradle.api.Named
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import javax.inject.Inject

/** A `listWorkCards` field; see [WorkCardField] for how its value is read. */
abstract class WorkCardFieldSpec @Inject constructor(private val name: String) : Named {
    @Input
    override fun getName() = name

    @get:Input
    abstract val section: Property<String>

    @get:Input
    abstract val pattern: Property<String>

    @get:Input
    abstract val missing: Property<String>

    internal fun toField() = WorkCardField(name, section.get(), Regex(pattern.get()), missing.get())
}
