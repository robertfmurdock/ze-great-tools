# TOOL-246 — Plan and stage a composite from the root

**Work card protocol: 7**

## Goal

Let an owner opt into selective publication at the root and run planning followed by one root staging request. Remove per-build staging code and CI knowledge of build order.

Design for v6. Incubate as a compatible opt-in under [TOOL-156](../work/TOOL-156-january-major-removals.md#compatible-additions). No change to ordinary publication defaults.

## Flow

1. Reuse `fingerprintConfig.includedBuilds` and the selected publications. Follow the [two-command recipe](../../docs/fingerprint-plugin-bom.md#6-plan-and-stage-a-selective-update-locally).
2. Run `./gradlew planSelectivePublication` with local baseline and candidate inputs. The plan must be available before the next configuration assigns producer versions.
3. Run `./gradlew stageSelectivePublication` at the root. Participating plugins apply the matching plan before coordinates are captured. Gradle makes the selected platform available before the dependent plugin resolves it.

## Constraints and acceptance evidence

- Use the packaged plugin on two included builds and a local repository. Show the entire consumer diff and actual Gradle invocation count. No nested wrapper calls, manual task lists, copied plans or per-build stage switches.
- Verify a changed platform reaches the plugin, failed upstream staging blocks its consumer, and unrelated retained publications schedule no upload. Missing or stale plans must stop staging.
- Keep ordinary builds and direct helper callers working. Use existing local records and explicit dependency declarations. Hosted retrieval and release gates are separate.

## Outcome

Two root requests from a prepared baseline, no nested Gradle calls. The full consumer change from the former recipe is in the guide diff in the delivery commit. Keep settings, selections, local Maven repository and explicit platform dependency. Replace the planner import and build list with `selectivePublication(previous, repository, uniformVersion)`. Delete both included stage imports, switches, helper calls and extra-property handoff. Read `fingerprintConfig.assignedVersions` in the consuming subproject with the ordinary fallback. Replace the two ordered stage commands with one root command.

## Component map

- [Root opt-in and staging](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/RootSelectivePublication.kt) reuses [planning](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/SelectivePublication.kt). Included roots can configure first, so the planner leaves the repository location, input digest and build selection beside plan.tsv. The next root request checks these before execution. Applies to default layouts and conventional source trees. Keep external inputs fixed.
- [FingerprintPlugin](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/FingerprintPlugin.kt) registers participation. After included root defaults, [staging](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/StageSelectivePublication.kt) assigns producer versions, shares the map and selects guarded Maven uploads. Declared cross-build references in checked comparison descriptors connect consumer tasks to upstream staging. This requires acyclic build ordering and execution-time resolution.

## Test walkthrough

[RootSelectivePublicationFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/RootSelectivePublicationFunctionalTest.kt) injects the packaged JAR. Two initial fixture calls seed the uniform local repository and inventories. The measured update uses two further calls.

- `root stages the changed platform before the plugin resolves it and retains the independent library` lists the plugin first, disables substitution and checks the exact parallel upload sequence, resolved Maven component and plugin POM versions.
- `a failed platform upload blocks the plugin even with continue enabled` asserts the failed task and no consumer tasks. Removing the dependency let six run even though the happy path passed.
- `staging without a plan directs the owner to plan first` checks the recovery instruction. `source changes after planning stop staging before any upload` adds a resource under a directory named build. `listing tasks preserves the plan for staging` guards against task realization invalidating the receipt.
- [Direct helper test](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/SelectivePublicationFunctionalTest.kt) retains its prior staging and replay assertions.

## Execution log

- 2026-12-22 — RoB requested delivery cards for the root release workflow (TOOL-249). Use small permanent examples for known behavior before experiments. The full TestMints rehearsal belongs to TOOL-249.
- 2026-12-22 — TestMints and Gradle review confirmed failure sensitivity, lazy task listing and ordinary helper compatibility. Independent review (~20s, tokens unavailable) exposed the skipped build resource directory. Reproduced and fixed it, then repeated the affected checks. Five packaged cases took 14.3s together with cold Kotlin scripts. Warm individual update cases took under a second. IDEA formatting and inspection passed. Local link verification runs in check.
