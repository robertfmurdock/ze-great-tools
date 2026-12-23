# TOOL-273 — Use Fingerprint for Tools Maven version selection

**Work card protocol: 7**

## Goal

Let the Tools build remove its transitive advance calculation without losing new or retired publications, deferred origins, previous TSVs or Dashboard decisions. Follow-up from [TOOL-272](TOOL-272-plugin-release-orchestration.md). Keep existing plugin callers compatible with [TOOL-156](../work/TOOL-156-january-major-removals.md).

## Flow and component map

1. [Tools preview](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PreviewPublication.kt) validates the current references, prior TSVs and comparison. It supplies direct changes, including additions, or every publication on a full release.
2. [Fingerprint planning](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationPlan.kt) propagates advance reasons through references until stable. Tools formats the chain and Fingerprint names the immediate dependency. [Build wiring](../../tools-plugins/build.gradle.kts) uses the already loaded bootstrap artifact for compilation and TestKit. The root applies Fingerprint at runtime.
3. Tools preview records removals, checks retained origins against staged history, maps markers to Portal and prepares Dashboard separately. [generatePublicationVersions](../../build.gradle.kts) checks [assigned metadata](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/RehearsePublication.kt) before emitting the record.

## Outcome and test walkthrough

- Tools preview — [PublicationPreviewTest](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/PublicationPreviewTest.kt) exercises the task. newRuntimeAdvancesDependentsAndExcludesRetiredModuleFromPayload checks selected bytes, removal, retention and the marker chain. A single pass missed the marker. removedRuntimeStillReferencedByPluginBlocksSelectiveAndFullPlans rejects the dangling reference before either plan.
- Fingerprint planning — [PublicationPlanTest](../../tools/fingerprint-plugin/src/test/kotlin/com/zegreatrob/tools/PublicationPlanTest.kt) follows a processor change through the platform to a plugin while retaining a library. In [PublicationEvidenceTest](../../tools/fingerprint-plugin/src/test/kotlin/com/zegreatrob/tools/PublicationEvidenceTest.kt), “replacing a publication blocks selective staging even with the same inventory size” caught a size-only comparison. “a retained publication needs its JAR even when its POM is available” protects destination checks.
- Tools preview and assignment — deferredOriginsRemainReusableWithoutRegistrySuccess retains every verified origin. unconfirmedRetentionBlocksPlanningWithoutRepublishingUnchangedModules leaves no plan. [advancedBomCannotConstrainRetainedPluginToSkippedVersion](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/PublicationAssignmentTest.kt) rejects a candidate constraint on a retained implementation.

## Execution log

- 2026-12-22 — Current Fingerprint rejects inventory changes before planning. Tools can also retain an origin with confirmed quota deferral before it exists in the destination. A direct switch would change both contracts.
- 2026-12-22 — Shared the calculation only. Translating TSVs into [portable records](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationEvidence.kt) would still need separate evidence for inventory changes and deferred origins. Quota deferral confirms a decision to postpone delivery, never a registry upload. No DSL or record changes.
- 2026-12-22 — A direct bootstrap project dependency led GitHub Checks to register services on already executed verification tasks during saveCandidateFingerprints. Reusing the script classpath avoided that task edge. TestKit needed the bootstrap on its isolated plugin classpath.
- 2026-12-22 — Disposable checkout with staged 5.23.0 listing, inventories and distribution.tsv, Linux CLI inputs and candidate 9.9.8. Replayed both selectors with --prepare --require-listing and skipped history refresh to hold evidence constant. Plans matched byte for byte, including Dashboard and 758914 of 2388312 Central bytes. Both generatePublicationVersions runs passed. The version TSV matched TOOL-272. Fingerprint and Certifier marker targets and BOM constraints were 9.9.8 and 5.16.0 respectively. No publishing or live history refresh.
