# TOOL-241 — Can published constraints guide selective releases across builds?

**Work card protocol: 7**

## Goal

Help a release owner decide whether a plugin needs custom dependency declarations for selective publication. Can a planner use Fingerprint comparisons and published metadata to deliver an independently updated processor through a plugin while retaining unrelated versions? Add a worked answer and its limits to the [planner design notes](../selective-publication-ideas.md#what-can-a-planner-infer-from-published-constraints). RoB owns adoption and product scope.

## Flow

1. Reuse the [plugin BOM recipe](../../docs/fingerprint-plugin-bom.md) in a disposable producer. Prefer the published design from [TestMints #706](https://github.com/robertfmurdock/testmints/issues/706) if available. The local recipe is enough to start. Keep the plugin and platform in separate builds and retain the marker and JVM/JS variants.
2. Stage a baseline, save its assignments and [compare publication fingerprints](../../tools/fingerprint-plugin/README.md#compare-saved-maven-publications) after a processor-only edit at the same comparison versions. Inspect the candidate descriptors. Trace what the [Tools reader](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PublicationPayload.kt) and [selection algorithm](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PreviewPublication.kt) can reuse and what depends on group or build layout.
3. Starting with inventory membership, changed rows, prior assignments and candidate version, derive the advance and retain decisions. Show the published path behind each advance. Keep producer-specific names and expected paths out of the traversal. Stage just the additions and verify an independent consumer against the assignments.

## Constraints and acceptance evidence

- Distinguish the [earlier manual rehearsal](../work_completed/TOOL-238-selective-distribution-consumer.md) from a derived plan. Record which declarations or manual steps remain. No new supported API, live upload, client migration or permanent prototype.
- Show whether the change reaches the platform, implementation and marker while the three unchanged libraries retain their versions. Compare with an unchanged rerun. Count extra publications attributable to following constraints and explain which users benefit.
- Check [metadata discovery and consumer resolution independently](../../docs/fingerprint-plugin-bom.md#5-verify-two-independent-contracts). Show how a missing published reference affects discovery even if plugin execution still succeeds. Distinguish what the planner can infer from what only a producer's expected dependency list can detect.
- Verify that KSP gets the new processor while the application runtime omits it. Report any first failing handoff and the smallest remedy. A forced omission demonstrates check sensitivity only.

## Outcome and component map

The [worked plan](../selective-publication-ideas.md#deriving-the-assignments) derives the update without a plugin-specific planning list. The producer owns expected coverage and release policy. The trial left application of the plan and selection of publish tasks to the operator. RoB retains adoption and product scope.

1. The recipe publishes the generated BOM coordinate across the plugin and library builds. The earlier manual trial supplied assignments.
2. Two Fingerprint comparisons supply one changed coordinate. Candidate POM and module readers join by inventory membership. The reverse walk assigns five advances and retains 30.
3. [Staging and consumer checks](../selective-publication-ideas.md#checking-the-plan) separate the release owner's manual application of the map from forward discovery and plugin execution.

## Evidence walkthrough

- The JVM edit changed three file roles. The root redirect, constraint, import and marker dependency explain each subsequent advance. An unchanged replay retained the mixed map after separating comparison and delivery versions.
- Marker-only discovery recovered all 35 assignments. Removing both implementation references left two reachable and failed the map comparison. JVM KSP still ran with 1.2.4 in both cases. JS and JVM selected the three libraries at 1.2.3 and JVM runtime omitted the processor.
- Whole-change review checked the selection path and counts against the staged files, comparisons and resolution output. The trial covers the feature subset and local delivery. No maintained code or tests changed.

## Execution log

- 2026-12-22 — The plugin BOM trial verified consumer resolution. The operator supplied assignments. TOOL-237 addresses inventory membership separately.
- 2026-12-22 — TestMints #706 remained open. Used the local recipe in a disposable copy. Following the constraint added three publications beyond the processor pair. The missing-reference control demonstrated sensitivity only.
- 2026-12-22 — Closeout correction after RoB asked when the findings would be applied. [TOOL-242](../work_completed/TOOL-242-stage-selective-plugin-update.md) proposes automating assignment and staging for Gradle callers. RoB flagged a [recurring closeout concern](../failure-log.md#tool-241). Adoption remains open.
