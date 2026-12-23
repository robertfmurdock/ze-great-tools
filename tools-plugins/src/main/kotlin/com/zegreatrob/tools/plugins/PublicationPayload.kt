package com.zegreatrob.tools.plugins

import com.zegreatrob.tools.archive.ArchivePublication
import com.zegreatrob.tools.archive.internal.moduleReferences
import com.zegreatrob.tools.archive.internal.pomReferences
import com.zegreatrob.tools.archive.internal.publicationFiles
import java.io.File

val archive = ArchivePublication("tools", "com.zegreatrob.tools", independentPlugin = dashboard.name, allowDeferred = true)
internal fun publicationFiles(file: File, version: String, assigned: (String) -> String? = { version }) = archive.publicationFiles(file, version, assigned)
internal fun pomReferences(file: File, name: String, version: String, assigned: (String) -> String?) = archive.pomReferences(file, name, version, assigned)
internal fun moduleReferences(file: File, assigned: (String) -> String?) = archive.moduleReferences(file, assigned)
