package com.zegreatrob.tools.workcards

import com.zegreatrob.tools.InternalToolsApi
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.work.DisableCachingByDefault

/** Every Work Cards task reports its warnings through one channel that warningsAsErrors can escalate. */
@DisableCachingByDefault(because = "Each Work Cards task declares its own tracking")
abstract class WorkCardsTask : DefaultTask() {
    @get:Input
    abstract val warningsAsErrors: Property<Boolean>

    private val warnings = mutableListOf<String>()

    /** Not a supported API. Public only so builds can exercise escalation without relying on a production warning. */
    @InternalToolsApi
    fun warn(message: String) {
        logger.quiet("WARNING: $message")
        warnings += message
    }

    /** Prints [result] unless escalated warnings replace it. */
    protected fun report(result: String) {
        if (warningsAsErrors.get() && warnings.isNotEmpty()) {
            throw GradleException(
                "Warnings are errors because warningsAsErrors is enabled. Resolve the warnings above or set warningsAsErrors to false.",
            )
        }
        logger.quiet(result)
    }
}
