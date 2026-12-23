package com.zegreatrob.tools.plugins

import com.zegreatrob.tools.archive.internal.assignment
import java.io.File

internal fun publicationAssignment(plan: File, manifest: File, candidate: String) = archive.assignment(plan, manifest, candidate)
