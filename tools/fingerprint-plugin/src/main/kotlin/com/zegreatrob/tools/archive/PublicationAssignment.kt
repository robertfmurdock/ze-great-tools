package com.zegreatrob.tools.archive

import com.zegreatrob.tools.archive.internal.Publication
import com.zegreatrob.tools.archive.internal.PublicationFile

class PublicationAssignment internal constructor(
    internal val policy: ArchivePublication,
    internal val candidate: String,
    internal val projects: Map<String, String>,
    internal val versions: Map<String, String>,
    internal val publications: Map<Publication, String>,
    internal val selectedBytes: Long,
    internal val files: List<PublicationFile>,
)
