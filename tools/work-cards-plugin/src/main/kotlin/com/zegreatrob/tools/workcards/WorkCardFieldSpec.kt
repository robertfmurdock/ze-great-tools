package com.zegreatrob.tools.workcards

import org.gradle.api.GradleException
import org.gradle.api.Named
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Optional
import javax.inject.Inject

/** A `listWorkCards` field read from either [frontmatterKey], or [section] and [pattern]; see [WorkCardFieldSource]. */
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
    abstract val missing: Property<String>

    internal fun toField() = WorkCardField(name, source(), missing.get())

    private fun source(): WorkCardFieldSource = when {
        frontmatterKey.isPresent && !section.isPresent && !pattern.isPresent ->
            WorkCardFieldSource.FrontmatterKey(frontmatterKey.get())

        !frontmatterKey.isPresent && section.isPresent && pattern.isPresent ->
            WorkCardFieldSource.SectionPattern(section.get(), Regex(pattern.get()))

        else -> throw GradleException("Work card field '$name' needs either frontmatterKey, or both section and pattern.")
    }
}
