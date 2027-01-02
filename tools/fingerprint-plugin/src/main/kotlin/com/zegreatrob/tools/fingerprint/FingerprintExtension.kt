package com.zegreatrob.tools.fingerprint

import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.MapProperty
import org.gradle.api.provider.Property
import org.gradle.api.provider.SetProperty

interface FingerprintExtension : com.zegreatrob.tools.DeliveryInputs {
    override val assignedVersions: MapProperty<String, String>
    val includedProjects: SetProperty<String>
    val publicationProjects: SetProperty<String>
    val publicationNames: SetProperty<String>
    override val includedBuilds: SetProperty<String>
    val compareToFile: RegularFileProperty
    val warningsAsErrors: Property<Boolean>
}
