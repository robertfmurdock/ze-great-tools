package com.zegreatrob.tools.fingerprint

internal const val OMITTED_PUBLICATION_MANIFEST = "aggregateFingerprints omits publicationManifest, so its digest covers production files only. " +
    "The next major release will include the Maven inventory by default, which changes the aggregate digest. " +
    "To keep today's behavior, set tasks.aggregateFingerprints { publicationManifest.unsetConvention() }. " +
    "To adopt the new default now, set " +
    "tasks.aggregateFingerprints { publicationManifest.set(tasks.generatePublicationFingerprints.flatMap { it.manifest }) }."

internal const val OMITTED_PUBLICATION_PROJECTS = "fingerprintConfig omits publicationProjects, so the Maven inventory follows includedProjects. " +
    "The next major release will select every subproject by default. " +
    "To keep today's behavior, set fingerprintConfig { publicationProjects.set(includedProjects) }. " +
    "To adopt the new default now, set fingerprintConfig { publicationProjects.set(emptySet()) }."
