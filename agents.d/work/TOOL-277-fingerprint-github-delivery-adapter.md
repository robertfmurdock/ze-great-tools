# TOOL-277 — Investigate GitHub release evidence for Fingerprint planning, delivery and recovery

**Work card protocol: 7**

## Goal

Can a build author declare their publications, GitHub as the evidence source and their release policy, then plan, verify, deliver and retry a selective release without writing GitHub integration code or adopting Tools’ conventions? Find out what can safely disappear from the build and CI, from confirming a first release to recovering a partially delivered one.

Recommend to RoB whether to offer a combined GitHub opt-in, separate capabilities, status handling alone or keep the existing APIs. Judge each by recurring work removed across two consumers, safety and the conventions Fingerprint would have to support. Show the smallest useful caller setup and its limits. RoB owns adoption.

## Flow

1. **Discover the baseline.** Start from the [Tools workflow](../../.github/workflows/main.yml) at `e89fd03a`. Trace how Tagger identifies the previous version, how the caller confirms a first release, and how [compareRelease](../../tools/fingerprint-plugin/README.md#compare-a-release) informs the snapshot decision. Show what GitHub can establish about the repository, tag, commit and published release, and what needs a trusted caller decision. Check both Actions and local use.
2. **Plan and approve.** Follow [listing and asset verification](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/ReleaseEvidence.kt) and [origin history](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/DistributionHistory.kt) into [TOOL-278’s evidence boundary](../work_completed/TOOL-278-fingerprint-archive-planning-api.md). Explore fetching and verifying the uniform fingerprints and version record, resolving retained origins and supplying current delivery facts directly. Show what can be reused from comparison, what must be read again before approval, and how the [root](../../build.gradle.kts) and [producer](../../tools/build.gradle.kts) reach verified assignments before tagging.
3. **Deliver and recover.** Follow the published archive through [TOOL-276](../work_completed/TOOL-276-fingerprint-delivery-api.md), [Central](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/RecoverMaven.kt) and [Portal](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/Distribution.kt). Trace paginated status reads into typed evidence and pending and successful writes to the correct origin commit. After Central succeeds and Portal rejects one plugin, compare [manual clearance](../context/GITHUB_ACTIONS_PLAYBOOK.md#deferred-tools-delivery) with adapter assistance. Show how a clean checkout would retry only the cleared ID.
4. **Use the published result.** Trace how a fresh checkout could plan the next release using only the documented inputs and retain an item whose selecting tag predates the previous release. Account for every file, status and permission needed to recover that history without the previous runner’s workspace.

## Constraints and acceptance evidence

- Write the caller examples first. Compare today’s setup, a single GitHub declaration covering planning and recovery, and independently usable planning and status adapters. Include the original `fingerprint { delivery { github() } }` probe and a Kotlin adapter passed to the [recovery API](../../tools/fingerprint-plugin/README.md#retry-delivery-from-a-published-release). Show the planning-only case with read access. No DSL spelling is settled.
- Compare the same options against a second consumer with different conventions. Check the [TestMints rehearsal](../../docs/fingerprint-plugin-bom.md#what-changed-in-the-testmints-rehearsal) for publication order and trust model first. Use another consumer if necessary. Distinguish actual usage from simulation. Identify assumptions about tags, release order, archive layout, status names and CI.
- Show the complete customer diff for each option across root, shared conventions, producers, publisher tasks, CI and operator commands. Count added and removed lines separately, settings, callbacks, credentials, permissions, GitHub requests and Gradle invocations. Separate migration from recurring work. Account for remaining CLI dependencies, staging files, manual transfers and `archive.internal` calls. Check whether Tools keeps [one root opt-in and two selective requests](../work_completed/TOOL-275-tools-selective-publication.md) and explain any extra work.
- Use existing tests, implementation and prior delivery evidence. Label proposed behavior and unverified assumptions. Distinguish confirmed first release and confirmed missing legacy assets from failed or incomplete discovery, drafts and inaccessible releases. Check tag and commit identity, complete listings, asset sizes and digests, partial downloads, stale data and evidence or policy changes between planning and approval. Compare assignments, reasons, selected bytes, markers and BOM constraints with the existing path. Uncertainty must block unsafe reuse, tagging and uploads. Diagnostic previews cannot confer approval.
- Trace the required status reads and writes across pages, item overrides, quota deferral, retained origins and two tags sharing a commit. Ambiguous targets, failed reads, interrupted writes and missing replay history must never grant permission to publish. Rejected attempts stay pending until explicit clearance. A consumed clearance cannot be reused. No live writes.
- Evaluate which GitHub verification steps Fingerprint can own and which trust decisions remain with the caller. Fingerprint owns planning and retry decisions. Keep release policy, publisher credentials, quota and clearance authorization with their existing owners. Preserve protected attempts, old Tools statuses, independent Dashboard and npm delivery, and callers without GitHub. Identify compatibility and rollout commitments for each proposed public surface.

## Plan

1. Inventory the current customer work from previous-version selection through the next clean checkout. Select the contrasting consumer and write both callers’ examples before proposing types or configuration.
2. Compare the complete paths and failure behavior. Report consequential gaps in the evidence and how they affect the recommendation. Bring RoB the recommendation, tradeoffs and adoption decision. Draft separate delivery cards for warranted outcomes with customer migration and regression tests. This investigation authorizes no shipping API or default change.

## Execution log

- 2026-12-22 — RoB requested a write-up after TOOL-276 moved retry decisions into Fingerprint but left GitHub status handling in Tools. The opt-in spelling and adapter scope remain open.
- 2026-12-22 — After reviewing TOOL-278, RoB broadened the investigation to the full GitHub evidence path. A status adapter alone would still leave release discovery, first-release handling, downloads and verification with each caller.
- 2026-12-22 — After [TOOL-278](../failure-log.md#tool-278), RoB reserved rehearsal decisions for the maintainer. Retained the two-consumer comparison and safety questions. Removed the mandatory simulated replay.
