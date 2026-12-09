package com.zegreatrob.tools.workcards

import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.provider.SetProperty

interface WorkCardsExtension {
    val workspace: DirectoryProperty
    val activeDirectory: Property<String>
    val archivedDirectory: Property<String>
    val idPrefix: Property<String>
    val idAliases: SetProperty<String>
    val guidance: Property<String>
}
