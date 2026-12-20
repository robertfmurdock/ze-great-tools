package com.zegreatrob.tools.tagger.core

internal expect fun createRecord(path: String, content: String)

internal expect fun readRecord(path: String): String?

internal fun TaggerCore.calculationRecord(mode: String, file: String?) = when (mode) {
    "disabled" -> null
    "required" -> CalculationRecord(adapter.calculationPath(file))
    else -> error("Unknown provenance '$mode'. Choose disabled or required.")
}

internal class CalculationRecord(val path: String) {
    fun save(version: String, commit: String) {
        createRecord(path, "version=$version\ncommit=$commit\n")
        verify(version, commit)
    }

    fun verify(version: String, commit: String): String {
        val record = readRecord(path) ?: error(
            "Cannot verify $version. No calculation record found at $path. " +
                "Upload the file reported by calculation and restore it here from the same build with --provenance-file=<path>. " +
                "Do not recalculate to recreate it. For independent versions use --provenance=disabled.",
        )
        val match = Regex("""version=([^\r\n]+)\ncommit=([a-f0-9]{40}|[a-f0-9]{64})\n""").matchEntire(record)
            ?: error("Invalid calculation record at $path. Restore the original from the same build.")
        val (expectedVersion, expectedCommit) = match.destructured
        check(expectedVersion == version && expectedCommit == commit) {
            "Expected $expectedVersion at $expectedCommit from $path, got $version at $commit. " +
                "Restore the tested checkout and record or use a new path, calculate and rebuild."
        }
        return commit
    }
}
