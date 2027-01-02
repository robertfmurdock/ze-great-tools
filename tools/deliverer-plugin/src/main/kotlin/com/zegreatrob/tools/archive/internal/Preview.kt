package com.zegreatrob.tools.archive.internal

import com.zegreatrob.tools.archive.ArchiveEvidence
import com.zegreatrob.tools.archive.ArchivePublication
import java.io.File

// Tools diagnostics can inspect a local comparison, but cannot issue an approval receipt.
fun writePublicationPreview(policy: ArchivePublication, next: String, manifest: File, producer: File, evidence: ArchiveEvidence, checkDelivery: Boolean, output: File): String {
    val result = if (checkDelivery) policy.plan(next, manifest, producer, evidence, next) else policy.compare(next, manifest, producer, evidence, next)
    output.writeText(result.record())
    return result.preview()
}
