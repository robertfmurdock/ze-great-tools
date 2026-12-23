package com.zegreatrob.tools.plugins

import com.zegreatrob.tools.archive.ArchivePublication
import com.zegreatrob.tools.archive.moduleReferences
import com.zegreatrob.tools.archive.pomReferences
import com.zegreatrob.tools.archive.publicationFiles
import java.io.File

val archive = ArchivePublication("tools", "com.zegreatrob.tools", independentPlugin = dashboard.name, allowDeferred = true)
internal fun publicationFiles(file: File, version: String, assigned: (String) -> String? = { version }) = archive.publicationFiles(file, version, assigned)
internal fun pomReferences(file: File, name: String, version: String, assigned: (String) -> String?) = archive.pomReferences(file, name, version, assigned)
internal fun moduleReferences(file: File, assigned: (String) -> String?) = archive.moduleReferences(file, assigned)
