# TOOL-269 — Check additional publication files before local staging

**Work card protocol: 7**

## Goal

Catch stale retention decisions in two requests. Following [TOOL-250](TOOL-250-selective-plan-inputs.md), target strict checking by default within root selective publication, with an explicit opt-out for owners who freeze custom inputs. Incubate as a compatible current-major opt-in under [TOOL-156](../work/TOOL-156-january-major-removals.md#possible-default-changes).

## Flow

1. Reuse existing Gradle declarations for main resources and generator inputs automatically in strict mode. Let authors supply additional files when discovery cannot see them. Show the full consumer change in the [local recipe](../../docs/fingerprint-plugin-bom.md#6-plan-and-stage-a-selective-update-locally), including what still must stay fixed.
2. Root planning binds file membership, paths and contents to the receipt for participating producers, including retained ones.
3. Root staging rechecks before any selective upload across builds. If a covered input changes or cannot be verified, identify the producer and input and stop with recovery guidance. Keep assigned versions out of the authored file comparison.

## Constraints and acceptance evidence

- Reproduce each TOOL-250 miss separately with the packaged plugin. Edit a main resource outside src or the template copied into the JAR. At the comparison version verify changed JAR content, changed module checksum and a fresh advance. With the stale plan require the diagnostic and zero upload tasks or repository changes even with another build ready to publish in parallel. Cover additions and removals.
- From a clean consumer with only documented inputs, unchanged replay stages the other advance despite its assigned version. Two requests, no nested builds, manual snapshots or retained producer execution. Keep record, selection, dependency script and src/main/resources/build checks. State that test edits can still invalidate the plan.
- Verify ordinary publication, direct helpers and callers without the opt-in. No claim about undeclared environment values, generated outputs or changes during execution.

- Exercise strict mode without extra paths for both demonstrated Gradle declarations. Verify an unreadable covered input fails before any upload. Document the supported discovery boundary. Verify explicit opt-out skips only the extra coverage and cannot bypass the existing guard or downgrade an already strict plan.

## Outcome

The [local recipe](../../docs/fingerprint-plugin-bom.md#6-plan-and-stage-a-selective-update-locally) uses `-PstrictSelectiveInputs=true` on both requests. Omission and explicit false retain the current default. TOOL-156 owns the proposed default change.

### Component map

1. [Producer declarations](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/SelectiveInputs.kt) reuse publication project and Maven selection. The included root supplies a lazy reader for Java main resources and direct Copy dependencies of jar outside the producer build directory. Producers can add a Gradle FileCollection through `extra["selectivePublicationInputs"]`. Reading only main sources would miss the template. Reading JAR outputs would require retained work.
2. [Root planning](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/RootSelectivePublication.kt) reads those declarations when the graph is ready, before execution, and binds sorted producer paths and file digests to staging.txt after successful planning.
3. Root staging checks mode, then compares the current files at graph readiness before the general receipt check and any upload. This uses the existing two requests without scheduling retained work. The caller still freezes other inputs and keeps files stable during execution.

### Test walkthrough

The [packaged root suite](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/RootSelectivePublicationFunctionalTest.kt) exercises these boundaries.

- Producer declarations → root planning → root staging. `strict replay from clean build directories stages only the independent advance` deletes included build outputs between requests. Only other publishes at 2. Neither retained project executes tasks.
- `strict staging rejects a changed retained main resource before parallel uploads` and `strict staging rejects a changed retained generator template before parallel uploads` each start with plugin retained and other advancing. Changing one file stops parallel staging even with continue enabled. Both assert the path and recovery advice, no upload tasks and identical repository bytes. Fresh planning at 1 changes the JAR entry and matching module checksum and advances plugin.
- `strict staging rechecks membership of an owner declared file tree` isolates addition and removal. `strict staging cannot verify an unreadable retained resource` requires the same actionable failure for a properties file also covered by the original scan.
- `strict staging still rejects a dependency script edit with unchanged authored resources` exercises the broader guard. `opting out skips extra files only after replanning and preserves the source guard` rejects a downgrade and a test edit but stages after restoring the test. Unchanged callers retain `source changes after planning stop staging before any upload` for src/main/resources/build. The [direct helper suite](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/SelectivePublicationFunctionalTest.kt) checks ordinary publish and `cross-build BOM constrains advanced and retained plugins and stages only once`.

## Execution log

- 2026-12-22 — Proposed from the disposable task input comparison. No public API or adoption approved.
- 2026-12-22 — RoB accepted optional checks and favors strict defaults. The probe named tasks manually. Delivery must show what works automatically and what remains owner-managed.
- 2026-12-22 — Reproduced both stale successes separately. Selected direct Copy sources and a producer file collection as the bounded discovery contract. No general task graph scan or extra builds. Reviewed the full change for Testmints, Gradle scheduling, API scope and documentation. IDEA formatted and inspected the recipe. Independent review (about 20 seconds, token count unavailable) caught a build name collision and masked diagnostics. Separated receipt sections with a colon-prefixed marker and reproduced the overlap with an unreadable properties resource before reordering checks.
