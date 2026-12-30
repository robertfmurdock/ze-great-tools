package com.zegreatrob.tools.fingerprint

internal const val OMITTED_STRICT_SELECTIVE_INPUTS = "strictSelectiveInputs is omitted, so selective staging skips checks for additional producer inputs. " +
    "The next major release will check these inputs by default. " +
    "To keep today's behavior, pass -PstrictSelectiveInputs=false when planning and staging. " +
    "To adopt the new default now, pass -PstrictSelectiveInputs=true on both requests."

internal const val OMITTED_PUBLICATION_MANIFEST = "The publicationManifest default was used. It covers production files only. " +
    "The next major release will include the Maven inventory by default, which changes the aggregate digest. " +
    "Choose before the first read. " +
    "To keep today's behavior, set tasks.aggregateFingerprints { publicationManifest.unsetConvention() }. " +
    "To adopt the new default now, set " +
    "tasks.aggregateFingerprints { publicationManifest.set(tasks.generatePublicationFingerprints.flatMap { it.manifest }) }."

internal const val OMITTED_PUBLICATION_PROJECTS = "The publicationProjects default was used. It follows includedProjects for the Maven inventory. " +
    "The next major release will select every subproject by default. " +
    "Choose before the first read. " +
    "To keep today's behavior, set fingerprintConfig { publicationProjects.set(includedProjects) }. " +
    "To adopt the new default now, set fingerprintConfig { publicationProjects.set(emptySet()) }."
