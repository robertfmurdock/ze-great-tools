# TOOL-273 — Use Fingerprint for Tools Maven version selection

**Work card protocol: 7**

## Goal

Let the Tools build remove its transitive advance calculation without losing new or retired publications, deferred origins, previous TSVs or Dashboard decisions. Follow-up from [TOOL-272](../work_completed/TOOL-272-plugin-release-orchestration.md). Keep existing plugin callers compatible with [TOOL-156](TOOL-156-january-major-removals.md).

## Flow

[Tools preview](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PreviewPublication.kt) verifies the GitHub record and Maven comparison. [Fingerprint planning](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationEvidence.kt) currently expects identical inventory keys and an available destination. Give the preview access to the [shared decision](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationPlan.kt) while keeping release-specific evidence checks and Portal mapping at the caller.

## Constraints and acceptance evidence

Replay a mixed Tools record, an added module, a removed module and a broken remaining reference. Compare selected bytes, project versions, marker targets and BOM constraints. Keep uncertain history blocking retention. Preserve strict unchanged-inventory checks for existing selective staging. Use local destinations only.

## Plan

1. Characterize the smallest common decision using PublicationPreviewTest and the plugin planner. Compare a shared calculation against translating Tools releases into portable records, including how to verify deferred uploads.
2. Replace the duplicate selector, run the same preview against staged release inputs and verify assigned metadata with generatePublicationVersions.

## Execution log

- 2026-12-22 — Current Fingerprint rejects inventory changes before planning. Tools can also retain an origin with confirmed quota deferral before it exists in the destination. A direct switch would change both contracts.
