# TOOL-250 — Which inputs should invalidate a selective publication plan?

**Work card protocol: 7**

## Goal

Help RoB decide whether to keep, narrow or replace the [local staging guard](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/RootSelectivePublication.kt). Can Gradle’s declared inputs or Fingerprint’s existing input model detect changes that invalidate publication decisions before any upload, within two Gradle requests?

## Flow

1. An owner runs [planning](../../docs/fingerprint-plugin-bom.md#6-plan-and-stage-a-selective-update-locally) against a trusted baseline. Today the planner compares publication artifacts and descriptors. A separate scan records conventional source and configuration files alongside the plan.
2. An input changes before root staging. Included builds need assignments during configuration, before the root script can validate the plan.
3. Determine what staging can check before the first upload, including inputs of retained publications whose producer tasks would otherwise never run.

## Constraints and acceptance evidence

- Compare the current guard, Fingerprint input discovery and Gradle task inputs on the same small composite. Establish which changes actually affect publication bytes or references with an independent comparison at the original version.
- Probe a declared resource outside src, an input to a generated artifact, a changed dependency declaration and an unrelated edit. Include unchanged replay and the existing resource under src/main/resources/build. Record missed changes and needless rejections separately.
- Distinguish changes since planning from expected effects of assigned versions. Preserve record and selection checks, ordinary publication and direct helper behavior. Count actual Gradle requests, additional producer work and any required consumer declarations.
- Report what each approach can observe before configuration, before uploads and only after producing artifacts. Identify inputs the owner must still keep fixed. Keep adoption with RoB.

## Plan

1. Trace [TOOL-246](../work_completed/TOOL-246-root-selective-publication.md) and the existing production and publication input models against the same producer. Identify where their coverage and timing differ.
2. Exercise unresolved cases with the packaged plugin and local repository. Bring RoB the evidence, tradeoffs and decision. Create delivery cards for any warranted changes.

## Execution log

- 2026-12-22 — RoB asked whether the remaining stale-plan risk deserves a feature and clarified that follow-up work belongs on a card. The source directory named build is already covered. The open question is whether a separate scan can stay aligned with publication inputs.
