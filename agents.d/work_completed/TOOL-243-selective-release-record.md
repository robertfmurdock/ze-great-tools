# TOOL-243 — Carry a selective release into the next plan

**Work card protocol: 7**

## Goal

Let a composite build owner carry one portable record between Gradle runs without copying individual TSVs or supplying previous assignments by hand.

Design for v6. Incubate as a compatible opt-in under [TOOL-156](../work/TOOL-156-january-major-removals.md#compatible-additions). No change to ordinary publication defaults.

## Flow and component map

1. On the verified uniform checkout, [captureUniformRelease](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/SelectivePublication.kt) runs the selected inventory producers, checks the requested version throughout and writes `build/uniform.record`.
2. Give [planSelectivePublication](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/SelectivePublication.kt) a previous record or directory and a fresh candidate. [PublicationEvidence](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationEvidence.kt) compares the same builds, targets and coordinates, then checks local destinations. The [record codec](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/SelectiveReleaseRecord.kt) binds the candidate, [assignments](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationPlanTsv.kt) and comparison inventories under one versioned checksum. The [staging receipt](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/RootSelectivePublication.kt) covers both records.
3. After independent delivery verification, carry `build/selective/release.record` to the next checkout. Read each build’s comparison version with `selectiveComparisonVersion` and plan again against the populated repository.

## Outcome

[Local capture and replay](../../docs/fingerprint-plugin-bom.md#6-plan-and-stage-a-selective-update-locally) are opt-in. The checksum detects corruption. [TOOL-247](../work/TOOL-247-verified-release-baseline.md) owns trusted delivery verification and [TOOL-248](../work/TOOL-248-selective-release-delivery.md) owns distribution.

## Execution log

- 2026-12-22 — RoB requested delivery cards for the [root release workflow](../work/TOOL-249-selective-release-workflow.md). Use small permanent examples for known behavior before experiments. The full TestMints rehearsal belongs to TOOL-249.
- Independent compatibility review (~30s, token count unavailable) changed the patch. Explicit planning invalidates old outputs before Gradle validates inputs, an all-retained release still consumes its candidate, and comparison versions remain per build. TestMints and whole-change review kept the existing two composite examples and used direct planner tests for record errors. A directory alone required copying individual inventories at bootstrap and did not bind them to a candidate.
- IDEA formatting and inspections passed for the guide. The composite cases took 1.41s and 1.74s with the same Gradle request counts as before. The extra 0.76s failure case needs Gradle validation before the action. Direct record tests cannot exercise that boundary.

## Test walkthrough

1. [advanced plugin publishes and injects the retained platform in an independent build](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/RootSelectivePublicationFunctionalTest.kt#L78) captures version 1, plans and stages 2, replaces the baseline with the new record and deletes the output. A plugin edit yields plugin 3 with platform 2 in its POM and in the consumer.
2. [missing candidate invalidates both outputs before the planner runs](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/SelectivePublicationFunctionalTest.kt#L10) starts with both files present and requires both absent after failure. [listing tasks preserves the plan for staging](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/RootSelectivePublicationFunctionalTest.kt#L234) still stages successfully.
3. [cross-build BOM constrains advanced and retained plugins and stages only once](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/SelectivePublicationFunctionalTest.kt#L25) starts from a uniform directory, removes both directories and replays the record. The exact rows retain client and lib at 2 and other at 1 with zero upload tasks.
4. [PublicationEvidenceTest](../../tools/fingerprint-plugin/src/test/kotlin/com/zegreatrob/tools/PublicationEvidenceTest.kt) checks distinct comparison versions after a shared advance, prior directory assignments and candidate reuse. The substituted inventory, future format, extra build and different target cases require their specific rejection messages before repository checks.
