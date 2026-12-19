# TOOL-147 — Explain differences between Maven publication manifests

**Work card protocol: 6**

## Goal

Let a [Fingerprint](../../tools/fingerprint-plugin/README.md) user compare two saved [publication manifests](../work_completed/TOOL-142-publication-fingerprints.md) locally without rebuilding either revision.

## Flow

1. A caller supplies baseline and candidate files to `comparePublicationFingerprints`. The plugin checks completeness, format, version and target compatibility.
2. Match publications by coordinate and files by role. Report added, removed, changed and unchanged publications with the file differences behind each result.
3. Expose the same findings as readable output and documented structured data. Leave baseline retrieval, dependency propagation and version choices to callers.

## Constraints and acceptance evidence

- In an unrelated Gradle build, compare saved manifests using the packaged plugin. Exercise a resource edit, a POM-only runtime dependency change with identical plugin bytes, a new marker, a removed publication and a test-only edit. Verify agreement between both outputs.
- Distinguish a complete empty inventory from missing, malformed or incomplete input. Mismatched targets or versions must explain why comparison is unavailable. Never report an unavailable comparison as unchanged.
- Compare without access to original projects, repositories or credentials. Preserve existing project and aggregate comparisons.

## Outcome

The root task `comparePublicationFingerprints --baseline=old.tsv --candidate=new.tsv` prints file changes and writes `build/publication-comparison.tsv`. Unavailable comparisons replace previous results with a reason.

## Execution log

- 2026-12-19 — [TOOL-137](../work_completed/TOOL-137-central-publication-savings.md) found version changes inside archives as well as descriptors. The comparison reports observed differences at comparable versions.

- 2026-12-19 — Used the packaged plugin JAR in a standalone Gradle plugin producer and an offline reader with only the plugin and saved TSVs. Editing a main resource changed the JAR and module metadata. Editing a test resource left all coordinates unchanged. Changing a runtime dependency in the POM changed only its digest, with the same 934-byte length and identical JAR and module. Adding a plugin ID added its marker POM and changed the implementation JAR and module. Removing a POM-only publication reported its removal.
- The reader accepted a complete header alone. Against a populated baseline this removed every publication and role. Two empty inventories printed `No publications` with a complete header. Format v1 cannot detect dropped rows that leave a structurally valid inventory.

## Closeout review

### Component map

1. [FingerprintPlugin](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/FingerprintPlugin.kt) registers `comparePublicationFingerprints` at the root with independent file options and no producer dependency. [ComparePublicationFingerprintsTask](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/ComparePublicationFingerprintsTask.kt) validates both files and replaces the report even on unavailable input.
2. In that file, `compareManifests` checks versions and targets and joins by group and artifact. `compareFiles` checks the matched version and compares byte counts and digests by extension and classifier. Comparing whole lines would treat owner changes as file changes.
3. `Finding` renders both the console and [TSV](../../tools/fingerprint-plugin/README.md#compare-saved-maven-publications). Gradle review confirmed lazy registration, path-independent inputs, a distinct report and fresh console output on repeat runs.

### Test walkthrough

1. [PublicationComparisonFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/PublicationComparisonFunctionalTest.kt) runs the task offline. `unusable candidates replace previous results with a reason` starts with a complete report and checks its exact replacement and the console reason. Before validation a duplicate role could report unchanged and an incomplete inventory could report removal.
2. `saved manifests explain POM and classifier differences independently of owner and row order` changes a POM digest, retains the binary and adds sources. Exact results catch conflating JAR roles, ignoring a same-size edit or matching the renamed marker by owner.
3. Testmints review traced both assertions through the same findings, including all added and removed roles. The packaged cases above checked both formats against generated manifests. The final TSV puts the classifier before file status so trimming trailing tabs preserves empty classifiers.
