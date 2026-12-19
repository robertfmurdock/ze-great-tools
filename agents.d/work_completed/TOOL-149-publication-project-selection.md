# TOOL-149 — Select publication projects independently in Fingerprint

**Work card protocol: 6**

## Goal

Let a [Fingerprint](../../tools/fingerprint-plugin/README.md) consumer inventory all Maven publications while tracking production inputs for a smaller set of projects. Preserve existing selections when callers omit the new setting.

## Flow and component map

1. The [Tools build](../../tools/build.gradle.kts) sets `publicationProjects` to an empty set for all subprojects while keeping its production input list.
2. [FingerprintExtension](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/FingerprintExtension.kt) exposes names as a set. [FingerprintPlugin](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/FingerprintPlugin.kt) gives it a provider convention from `includedProjects` so omitted settings follow later configuration.
3. [generatePublicationFingerprints](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationFingerprintsTask.kt) maps that set through the existing path selector and variant resolution once. Root and included-build inputs remain separate.

## Outcome and test walkthrough

- Tools inventories all 50 default-target Maven publications without naming a private variant. See the release comparison below.
- In [PublicationFingerprintFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/PublicationFingerprintFunctionalTest.kt), `publication selection after task realization is independent of tracked project inputs` realizes the task before setting either selection. Exact publisher lists catch an eager default, additive selection or duplicate rows. Deleting the manifest forces regeneration on cache reuse. Root and api participation, unchanged project rows and equal aggregate digests guard input selection.
- In the same suite, `early task realization respects later included build and subproject selections` checks the exact api POM row from lib under Isolated Projects with the override omitted.

## Execution log

- 2026-12-19 — [Dogfooding](../fingerprint-dogfooding.md#covering-the-release-graph) exposed 18 missing publications when the inventory inherited the production input selection.
- 2026-12-19 — A standalone consumer loaded the 5.11.1 plugin JAR with two publishers. Default, other, empty set and cached repeat yielded api, other, both and both respectively. Project manifests and aggregate hashes matched throughout.
- 2026-12-19 — Compared `:tools:generatePublicationFingerprints -Pversion=5.11.1` against b11238db without nativeCli. Only Fingerprint’s implementation JAR, sources JAR and module metadata containing artifact checksums changed. With the new plugin held constant, removing the workaround gave byte-identical manifests. All 228 files map to exactly the 50 project/publication pairs in `:tools:release -Pversion=5.11.1 --dry-run` as in [TOOL-146](TOOL-146-release-fingerprint-assets.md). This checks selection, not remote publication.
- 2026-12-19 — Whole-change review covered TestMints assertion sensitivity, Gradle laziness, extension ownership and documentation. The convention keeps one selection rule without an extra resolution path. No further refactor identified.
