# TOOL-244 — Retry an interrupted local Maven stage safely

**Work card protocol: 7**

## Goal

Let a release owner rerun the same staging request after interruption without restoring a whole file repository or overwriting an existing release.

Design for v6. Incubate as a compatible opt-in under [TOOL-156](../work/TOOL-156-january-major-removals.md#compatible-additions). No change to ordinary publication defaults.

## Flow

1. Plan once and repeat the same root or included-build staging task after interruption.
2. Verify completed additions against the exact staged candidate, preserve retained versions and finish missing work. Isolate partial work so retry can discard only its own incomplete output.
3. Return success only for the complete verified selection. Identify conflicting coordinates and leave foreign files intact.

## Constraints and acceptance evidence

- Interrupt after one addition and during another. Retry to completion, then repeat. Verify the completed artifact stayed untouched, the missing artifact resolves and replay writes no publication again.
- Change a staged JAR without changing its name or size, then separately change the plan or producer input. Reject unsafe reuse. Comparison hashes at a different version cannot establish candidate identity.
- Exercise the existing local helper. No remote overwrite, registry retry policy or new release record is required.

## Outcome

Use the [local recipe](../../docs/fingerprint-plugin-bom.md#6-plan-and-stage-a-selective-update-locally) with a single writer. Keep the repository and local planning directory and repeat the staging command. Ordinary publishing and fresh-version planning are unchanged.

## Component map

1. [Planning](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationEvidence.kt) derives cross-build prerequisites from the comparison descriptors. [PlanSelectivePublication](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/SelectivePublication.kt) saves them so [root staging](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/RootSelectivePublication.kt) can check and reuse them after candidate generation replaces those descriptors.
2. [Included staging](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/StageSelectivePublication.kt) checks retained files, configures a private file repository and delegates each advancing publish task to [StagedCandidate](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/StagedCandidate.kt). Local evidence binds the plan, inventories, publication inputs and version files to their SHA-256 digests.
3. StagedCandidate verifies references before moving a version into place. A pending marker identifies the private directory and allows remaining index moves to finish on retry. The aggregate verifies the selected files and references.

## Test walkthrough

- [RootSelectivePublicationFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/RootSelectivePublicationFunctionalTest.kt) — `retry finishes an interrupted plugin upload without rewriting the platform and replay skips both` fails after writing a partial JAR. The retry preserves the platform timestamp and foreign file, removes the private attempt and lets an independent consumer resolve the new JAR. Replay skips both uploads. The test injects a task failure, not a process kill between index moves.
- [SelectivePublicationFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/SelectivePublicationFunctionalTest.kt) — `retry refuses a same-size replacement of the staged jar` defeats a size-only check. `retry refuses changed producer bytes even when the staged jar is intact` defeats checking only repository bytes. Both require the coordinate and unchanged on-disk contents.

## Execution log

- 2026-12-22 — RoB requested delivery cards for the [root release workflow](../work/TOOL-249-selective-release-workflow.md). Use small permanent examples for known behavior before experiments. The full TestMints rehearsal belongs to TOOL-249.
- 2026-12-22 — Saved prerequisites during planning because staging overwrites the comparison descriptors. The initial direct-write implementation exposed a partial JAR at its final location. Private staging prevents that exposure.
- Independent production review (under a minute, token count unavailable) changed the patch. Moving only the version lost Maven index updates and abandoned earlier scratch directories. The final retry preserves prior versions and cleans the recorded attempt. Testmints and Gradle wiring review kept one integrated interruption and two direct conflicts. They took 1.89 s, 0.49 s and 0.44 s in the module check. IDEA formatted and inspected the recipe. Repository check covers local links.
