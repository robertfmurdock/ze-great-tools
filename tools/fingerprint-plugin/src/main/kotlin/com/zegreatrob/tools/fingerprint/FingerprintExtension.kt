package com.zegreatrob.tools.fingerprint

import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.SetProperty

interface FingerprintExtension {
    val includedProjects: SetProperty<String>
    val publicationProjects: SetProperty<String>
    val publicationNames: SetProperty<String>
    val includedBuilds: SetProperty<String>
    val compareToFile: RegularFileProperty
}
