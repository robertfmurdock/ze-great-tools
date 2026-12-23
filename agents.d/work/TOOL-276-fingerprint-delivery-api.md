# TOOL-276 — Narrow Fingerprint’s delivery API while keeping configuration minimal

**Work card protocol: 7**

## Goal

Let a build author recover a published release without learning Tools’ status keys or implementing a retry policy. Give Fingerprint maintainers a small, explicit contract they can support as storage and publishing conventions change. Preserve the customer simplification from [TOOL-274](../work_completed/TOOL-274-fingerprint-tools-distribution.md) and fit the [minimal client goal](TOOL-275-tools-selective-publication.md). This card owns delivery and can proceed against today’s planning output.

## Flow

1. Start with the [documented Kotlin API](../../tools/fingerprint-plugin/README.md#retry-delivery-from-a-published-release) and the [Tools operator path](../context/GITHUB_ACTIONS_PLAYBOOK.md#deferred-tools-delivery). Tools verifies the published archive and reads [origin history](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/DistributionHistory.kt). Today [PublishedDelivery](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublishedDelivery.kt) expects callers to encode keys such as `Portal/plugin.id`, normalize status strings and sequence status writes around delivery.
2. Write the smallest caller example for first delivery and for resuming after Central succeeds and Portal rejects one plugin. Show what Fingerprint can infer from existing declarations, which evidence the caller must supply and who can authorize another write. Trace each public type, callback, option and default to a caller need.
3. Adopt the chosen contract in [Central](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/CentralPlan.kt) and [Portal](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PortalCatchUp.kt). Fingerprint decides what is due and which successes can be recorded. The operator can retry the cleared plugin without repeating Central delivery.

## Constraints and acceptance evidence

- Compare a focused Central and Plugin Portal API with a destination-independent decision model using the same examples. Identify which Maven conventions, status precedence, origin grouping and lifecycle rules deserve a support promise. Show what stays internal. A second history source is a design probe only. Change the storage keys or represent the same facts as records and show what caller code changes. Avoid building a new backend or extension point solely for the probe.
- Compare the complete Tools caller before and after, including workflow, Gradle declarations, adapters, evidence translation and manual recovery. Count required settings, callbacks, commands and customer lines added and removed separately from plugin code and tests. Separate migration work from recurring work. Keep the ordinary path free of extra configuration and manual steps. A local wrapper that reconstructs the old map or moves retry decisions back to Tools leaves the goal open.
- Replay the [recovery scenarios](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/MavenRecoveryTest.kt) with local destinations and fresh checkout state. Verify exact signed bytes, reads and writes for fresh, retained and quota-deferred origins. Partial visibility, missing history on replay and an interrupted attempt must block unsafe writes. Confirm only the delivered subset, never before success. After Portal rejection, require explicit clearance and retry only that plugin. Preserve the distinct trust requirements of protected attempts and published releases. No live writes.
- Check which API shipped before planning migration. Preserve supported current-major callers and old release readers. Demonstrate the unchanged and migrated examples, document the supported surface in the plugin guide and carry any proposed deprecations or removals to [TOOL-156](TOOL-156-january-major-removals.md). No breaking change or default switch is approved here.

## Plan

1. Inventory the support commitments at `ab548c64` and sketch both caller examples before introducing types. Compare the smallest viable alternatives on safety, recurring configuration and long-term compatibility. Bring RoB any unresolved tradeoff that would expand the support promise or increase ordinary caller work.
2. Deliver the narrower compatible path with Tools adoption and local replay evidence. Remove displaced wiring, publish the tested example and record the remaining commitments and migration cost.

## Execution log

- 2026-12-22 — RoB requested less coupling and a smaller support commitment while keeping configuration minimal. The choice between destination-specific and general recovery remains open.
