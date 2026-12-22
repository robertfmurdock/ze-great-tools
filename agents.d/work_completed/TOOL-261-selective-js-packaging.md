# TOOL-261 — Complete a broad selective KMP release

**Work card protocol: 7**

## Goal

Let the release owner stage all affected KMP projects in a single release. The Tools selective workflow maintainer owns reproduction and the fix at the boundary responsible.

## Flow

Reproduce A to B with the processor edit below. Follow release through Kotlin npm resolution, JS and Wasm package tasks, staging verification, Central and both Portal projects. Resume after partial staging.

## Constraints and acceptance evidence

Require all 107 planned coordinates exactly once across retries and matching proof. Verify both plugins, generated code, hooks and umbrella with the independent consumer adjusted to the new versions. Preserve the five-advance A control and zero unchanged replay. Use local destinations only.

## Outcome

The [selective release loop](../../docs/fingerprint-plugin-bom.md#run-the-composite-release-from-a-clean-checkout) now stages the broad release without adding package tasks or changing TestMints. Regenerate the plan with the updated plugin. RoB owns adoption. Local unsigned simulation only.

## Component map and defect escape

- [PublicationReferences](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationReferences.kt) validates POM and module references and separates dependencies (including BOM imports and target redirects) from constraints. [PublicationPlan](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationPlan.kt) propagates advances through both.
- [PublicationEvidence](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationEvidence.kt) retains the transitive upload closure for each direct dependency. For targets reachable only via constraints, a fifth prerequisites.txt field names the dependent staging task. [RootSelectivePublication](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/RootSelectivePublication.kt) limits those edges to that task. Four-field prerequisites still apply to the whole producer.
- The earlier narrow change retained the other KMP projects. In the broad case, configuring plugins-test builds Action before the main graph. Previously that required 32 library uploads before Action’s JAR. Kotlin 2.5.0’s KotlinCompilationNpmResolver.close returns only visited resolutions, KotlinProjectNpmResolver.close caches the map, and PublicPackageJsonTask.externalDependencies reads it. Minspy’s later jsMain was absent. Ordinary publication of the 12 library projects together succeeded. Removing all constraint edges fixed packaging but broke umbrella order, so the final graph preserves all 64 edges at staging.

## Test walkthrough

- Replay the [grouped two-path procedure](../selective-publication-ideas.md#fresh-runners-and-checkout-paths) with the original absolute-path KLIBs and JVM processor edit. Use the packaged plugin in all three builds. At B the previous plugin failed after 34 staging uploads. With the fix, clean 1.2.5 uploaded all 107 once to staging and local Central plus both simulated Portal projects.
- Repeat the same plan from the original repositories. Interrupt before libraries’ 35th selective upload with a disposable doFirst and one worker. Three plugin uploads also ran. Retry normally without replanning. The retry skipped all 37 completed uploads and staged the other 70, then delivered 107 to local Central and both simulated Portal projects. Compared the full task multiset against the plan, checked every hash against staging and its destination (474 Central and 12 Portal), and compared clean and retry proof byte for byte. Record SHA-256 `c018b72b16df6abc469796a79f0ff394d39a380df4cf4709a533d8d9eae947fc`, proof `82583377aeeece6960e3f28dd6858c41122e8ba3b30d248acc6e3986d9dba6a7`.
- Independent verifyMixed at all 1.2.5 including the three Action expectations applied both plugins, compiled AddDispatcherExecuteKt.kt, produced browser-mocha-mint-logs.js and karma-mint-logs.js and resolved the umbrella. No dispatcher execution. At A the edit advanced five, delivered Action alone to simulated Portal and matched the earlier record. A fresh unchanged 1.2.6 retained all 107 with zero uploads. Both proofs verified.
- [PublicationEvidenceTest](../../tools/fingerprint-plugin/src/test/kotlin/com/zegreatrob/tools/PublicationEvidenceTest.kt) — “a plugin constraint advances the plugin without requiring the library upload to build it” checks both the assignment and the targeted prerequisite. “module redirects and version constraints supply references absent from the POM” separates the dependency subset. “a BOM imported only in the POM remains a build dependency” protects a whitespace-padded import.
- [RootSelectivePublicationFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/RootSelectivePublicationFunctionalTest.kt) — “root stages the platform before the plugin and then the umbrella in the platform build” caught the missing ordering in the first fix. “a failed transitive platform upload blocks the plugin and tagging even with continue enabled” checks failure propagation.
- Reviewed staging consumers, lazy task selection, metadata and assertions. Independent review found the POM-only import gap (under one minute, token usage unavailable). No new public API or package wiring.

## Execution log

- 2026-12-22 — Proposed from the [two-path TestMints rehearsal](../selective-publication-ideas.md#fresh-runners-and-checkout-paths). RoB owns adoption.
- 2026-12-22 — [TOOL-262](../work_completed/TOOL-262-portable-klib-output.md) reproduced missing jsMain at Minspy and the example after 32 staging uploads in a 105-advance migration. Realizing all package tasks at projectsEvaluated still failed. In the disposable libraries build, making each jsPublicPackageJson and wasmJsPublicPackageJson depend on **all projects’ jsPackageJson and wasmJsPackageJson** let the next run stage the remaining 73. After restoring the fixture's missing .git directory for Tagger input validation, retry skipped all 105 staged publications, uploaded 105 to local Central and ran both simulated Portal projects. Proof covered 474 Central and 12 Portal files. Isolate the necessary edges and owner before adopting this broad dependency. The two processor coordinates were retained, so the clean and resumed 107 cases remain open.

- 2026-12-22 — Traced early staging to cross-build constraints and retained ordering only for the affected uploads. In one retry the simulator copied both markers with Action and left a partial Mint Logs group. Scoped each simulated Portal copy to its own implementation and marker and repeated clean and interrupted delivery with fresh destinations. No hosted release.
