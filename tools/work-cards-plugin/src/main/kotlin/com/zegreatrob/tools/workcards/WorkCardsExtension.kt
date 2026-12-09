package com.zegreatrob.tools.workcards

import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property

interface WorkCardsExtension {
    val workspace: DirectoryProperty
    val activeDirectory: Property<String>
    val archivedDirectory: Property<String>
    val guidance: Property<String>
}
