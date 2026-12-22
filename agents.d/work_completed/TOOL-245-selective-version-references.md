# TOOL-245 — Use assigned versions in cross-build dependencies

**Work card protocol: 7**

## Goal

Let a BOM or plugin author declare a dependency by coordinate once and obtain its assigned version during selective publication, including when another build owns it.

Design for v6. Incubate as a compatible opt-in under [TOOL-156](../work/TOOL-156-january-major-removals.md#compatible-additions). No change to ordinary publication defaults.

## Flow

1. In a subproject, use [publicationDependency](../../docs/fingerprint-plugin-bom.md#6-plan-and-stage-a-selective-update-locally) for a managed coordinate. Ordinary builds and planning use the root version.
2. During staging, the included root supplies assignments before subprojects configure their BOM constraints, published dependencies and generated plugin resources.
3. An independent consumer resolves the BOM or applies the published plugin. Producers still declare the relationships.

## Outcome

Delivered the opt-in lookup for both staging entry points. No TestMints migration or default change. Full rehearsal belongs to TOOL-249.

## Component map

- [FingerprintPlugin](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/FingerprintPlugin.kt) registers [root participation](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/RootSelectivePublication.kt). Both this path and the direct helper call [stagePublications](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/StageSelectivePublication.kt), which exposes the validated plan through the existing extension and preserves the direct return value.
- In the same file, `publicationDependency` returns one Gradle dependency string. Staging requires a nonempty local assignment set, so an empty map identifies ordinary configuration. Missing keys in a populated map fail with the coordinate.

## Test walkthrough

- [cross-build BOM constrains advanced and retained plugins and stages only once](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/SelectivePublicationFunctionalTest.kt) starts with uniform publication and changes one plugin. The independent consumer resolves 2 and 1 through BOM 2. The POM pairs both artifacts with those versions and replay uploads nothing.
- [advanced plugin publishes and injects the retained platform in an independent build](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/RootSelectivePublicationFunctionalTest.kt) stages platform 2, then changes only the plugin. Applying plugin 3 resolves platform 2, matching its POM. Using the comparison version 1 or plugin version 3 would fail.
- In the same suite, `missing assignment names the managed coordinate instead of using the uniform version` supplies a populated map without the requested entry and checks the configuration error. The changed-platform test still checks ordering and resolution, with stale inputs, failed uploads, task listing and absent plans covered by the existing scenarios.

## Execution log

- 2026-12-22 — RoB requested delivery cards for the root release workflow (TOOL-249). Use small permanent examples for known behavior before experiments. The full TestMints rehearsal belongs to TOOL-249.
- 2026-12-22 — A uniform fallback produced sample:lib:1 where staging required 2. Centralized assignment exposure and removed the example handoffs. Testmints and Gradle review led to distinct root, platform and plugin versions and a shared [packaged producer and independent consumer fixture](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/FingerprintFunctionalTestBase.kt). IDEA formatting and inspections passed for the recipe.
