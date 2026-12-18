package com.zegreatrob.tools

@RequiresOptIn(
    message = "This implementation API is unsupported and may change without notice. Use the Gradle plugin or CLI.",
    level = RequiresOptIn.Level.WARNING,
)
@Retention(AnnotationRetention.BINARY)
annotation class InternalToolsApi
