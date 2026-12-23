package com.zegreatrob.tools.fingerprint

internal const val OMITTED_PUBLICATION_MANIFEST = "Fingerprint: the next major release (January 2027) will include the Maven inventory " +
    "in aggregateFingerprints when publicationManifest is omitted, which changes the aggregate digest. To adopt it, set " +
    "tasks.aggregateFingerprints { publicationManifest.set(tasks.generatePublicationFingerprints.flatMap { it.manifest }) }. " +
    "To keep the production-only digest, use tasks.aggregateFingerprints { publicationManifest.unsetConvention() }."

internal const val OMITTED_PUBLICATION_PROJECTS = "Fingerprint: the next major release (January 2027) will select every subproject " +
    "for the Maven inventory when fingerprintConfig.publicationProjects is omitted, instead of following includedProjects. " +
    "To adopt it, set fingerprintConfig { publicationProjects.set(emptySet()) }. " +
    "To keep Maven selection tied to production, set fingerprintConfig { publicationProjects.set(includedProjects) }."
