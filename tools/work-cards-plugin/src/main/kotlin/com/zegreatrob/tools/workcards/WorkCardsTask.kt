package com.zegreatrob.tools.workcards

import com.zegreatrob.tools.InternalToolsApi
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Internal
import org.gradle.work.DisableCachingByDefault

/** Every Work Cards task reports its warnings through one channel that warningsAsErrors can escalate. */
@DisableCachingByDefault(because = "Each Work Cards task declares its own tracking")
abstract class WorkCardsTask : DefaultTask() {
    @get:Input
    abstract val warningsAsErrors: Property<Boolean>

    /** Not a supported API. Warnings decided at configuration time, reported before the task's work. */
    @InternalToolsApi
    @get:Internal
    abstract val configurationWarnings: ListProperty<String>

    private val warnings = mutableListOf<String>()

    init {
        warningsAsErrors.convention(false)
        @OptIn(InternalToolsApi::class)
        configurationWarnings.convention(emptyList())
    }

    /** Reports configuration warnings and fails before the task's work when they escalate. */
    @OptIn(InternalToolsApi::class)
    internal fun reportConfigurationWarnings() {
        configurationWarnings.get().forEach(::warn)
        failIfEscalated()
    }

    /** Not a supported API. Reports a warning raised during the task's work, before [report]. */
    @InternalToolsApi
    protected fun warn(message: String) {
        val line = "WARNING: $message"
        // Quiet runs hide warn. Error is the level Gradle sends to stderr, which keeps stdout for the result.
        if (logger.isWarnEnabled) logger.warn(line) else logger.error(line)
        warnings += message
    }

    /** Prints [result] unless escalated warnings replace it. */
    protected fun report(result: String) {
        failIfEscalated()
        logger.quiet(result)
    }

    internal fun failIfEscalated() {
        if (warningsAsErrors.get() && warnings.isNotEmpty()) {
            throw GradleException("Warnings escalated to errors because warningsAsErrors is enabled: ${warnings.joinToString("; ")}")
        }
    }
}
