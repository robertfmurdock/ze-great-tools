# TOOL-275 — Plan Tools Maven releases from one Fingerprint declaration

**Work card protocol: 7**

## Goal

Let Tools maintainers declare the Maven release policy once and run the ordinary stable path with two selective Gradle requests, plan and release. Make Tools a working example of [the consumer contract](../../docs/fingerprint-plugin-bom.md#run-the-composite-release-from-a-clean-checkout) from [TOOL-249](../work_completed/TOOL-249-selective-release-workflow.md). A new client should be able to follow the example without copying a planner, assignment reader or verification tasks from Tools.

## Flow

1. Today the [workflow](../../.github/workflows/main.yml) resolves the previous release, compares fingerprints and asks Tagger for a candidate. Stable preparation then confirms the listing and runs CLI input collection, `saveCandidateFingerprints`, `previewPublication` and `generatePublicationVersions` before `checkRelease` and `releaseAndDistribute`.
2. Target one [root declaration](../../build.gradle.kts) alongside the existing producer declarations. Supply the trusted baseline, release policy and destinations through supported Fingerprint configuration. The plan request compares at the previous version and reports candidate and retained versions, reasons and selected bytes. Fingerprint carries verified assignments into the candidate build without CI copying or interpreting intermediate files.
3. The [Tools build](../../tools/build.gradle.kts) consumes those assignments before producer configuration. Verify generated metadata and the release record before any tag or upload. Keep independent verification and approval gates. The release request uses the approved plan and preserves GitHub publication before distribution. [TOOL-274](TOOL-274-fingerprint-tools-distribution.md) owns staging and retry from the published archive. Exercise the handoff with the existing delivery path until that changes.

## Constraints and acceptance evidence

- Show the complete runnable client example and use it in Tools. Compare the full customer diff, including workflow, root and included builds, conventions, adapters and producer edits, as in the [TestMints rehearsal](../../docs/fingerprint-plugin-bom.md#what-changed-in-the-testmints-rehearsal). Name the removed decisions and their new owners. Count customer lines added and removed separately from plugin code and tests. Moving the existing planner behind a local wrapper leaves the goal open.
- Trace a clean stable run from the workflow. Show one root opt-in and two selective requests with no nested builds or manual evidence handoffs. List all other invocations and their purposes separately, including version selection, CLI preparation and independent checks. Count any extra invocation required solely for Maven planning, assignment or verification against the target. If a safety requirement prevents the target, keep the gap visible and bring the tradeoff to RoB.
- Replay [TOOL-273](../work_completed/TOOL-273-fingerprint-tools-planning.md) locally against the same staged inputs before and after adoption. Compare selected bytes, project versions, marker targets, BOM constraints and the published TSV format. Cover first release, additions, safe removal, dangling references, mixed versions, successful and explicitly deferred origins. Uncertain history or changed evidence must block unsafe reuse before publication.
- Preserve snapshot behavior, signing, quota policy, CLI and Dashboard choices, old release readers and strict inventory and destination checks for existing Fingerprint callers. Use local destinations and simulated writes. Incubate any new API as a compatible opt-in under [TOOL-156](TOOL-156-january-major-removals.md).

## Plan

1. Capture the current client code and request graph. Write the desired customer example first. Trace [preview](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PreviewPublication.kt), [assignment](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PublicationAssignment.kt) and [preflight](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PlannedPublication.kt) to identify the smallest missing supported capability and which policy inputs Tools must supply.
2. Adopt Fingerprint planning and assignment in Tools together. Remove displaced decisions and wiring, verify compatibility against the baseline and preserve the existing delivery handoff.
3. Consolidate remaining Maven-only requests into the plan and release path. Publish the tested client example in the consumer guide and verify the workflow and customer diff against it.

## Execution log

- 2026-12-22 — RoB requested a card for the uncovered part of the original minimal-client goal. TOOL-273 shared transitive advancement but left Tools responsible for constructing and applying the plan. TOOL-274 covers the published archive onward. Neither requires the ordinary Tools caller to meet the original example.
