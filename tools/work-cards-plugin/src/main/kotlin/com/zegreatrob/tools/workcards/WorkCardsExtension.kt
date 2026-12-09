package com.zegreatrob.tools.workcards

import org.gradle.api.provider.Property

interface WorkCardsExtension {
    val activeDirectory: Property<String>
    val archivedDirectory: Property<String>
}
