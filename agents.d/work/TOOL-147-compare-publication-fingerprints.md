# TOOL-147 — Explain differences between Maven publication manifests

**Work card protocol: 6**

## Goal

Let a [Fingerprint](../../tools/fingerprint-plugin/README.md) user compare two saved [publication manifests](../work_completed/TOOL-142-publication-fingerprints.md) locally without rebuilding either revision.

## Flow

1. A caller supplies baseline and candidate files to a Gradle task. The plugin checks completeness, format, version and target compatibility.
2. Match publications by coordinate and files by role. Report added, removed, changed and unchanged publications with the file differences behind each result.
3. Expose the same findings as readable output and documented structured data. Leave baseline retrieval, dependency propagation and version choices to callers.

## Constraints and acceptance evidence

- In an unrelated Gradle build, compare saved manifests using the packaged plugin. Exercise a resource edit, a POM-only runtime dependency change with identical plugin bytes, a new marker, a removed publication and a test-only edit. Verify agreement between both outputs.
- Distinguish a complete empty inventory from missing, malformed or incomplete input. Mismatched targets or versions must explain why comparison is unavailable. Never report an unavailable comparison as unchanged.
- Compare without access to original projects, repositories or credentials. Preserve existing project and aggregate comparisons.

## Plan

1. Use paired local examples of the manifest format to implement comparison and reporting. Verify with actual generated manifests once the producer is available.

## Execution log

- 2026-12-19 — [TOOL-137](../work_completed/TOOL-137-central-publication-savings.md) found version changes inside archives as well as descriptors. The comparison reports observed differences at comparable versions.
