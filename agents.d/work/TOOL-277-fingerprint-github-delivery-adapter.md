# TOOL-277 — Investigate opt-in GitHub delivery history for Fingerprint

**Work card protocol: 7**

## Goal

Can a build author use GitHub commit statuses for published-release recovery without writing a status reader and writer or adopting Tools’ release conventions? Give RoB a recommendation on whether to offer an adapter and the smallest useful opt-in. Judge it by the work removed across two consumers, safe recovery and the conventions Fingerprint would have to support. RoB owns adoption.

[TOOL-278](TOOL-278-fingerprint-archive-planning-api.md) owns the planning API cleanup. Use its evidence boundary when available. Neither card requires the other to land first.

## Flow

1. Start with [Tools at TOOL-276](../work_completed/TOOL-276-fingerprint-delivery-api.md). Trace the [workflow](../../.github/workflows/main.yml) through [history staging and status writes](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/DistributionHistory.kt), [Central](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/RecoverMaven.kt), [Portal](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/Distribution.kt) and [operator recovery](../context/GITHUB_ACTIONS_PLAYBOOK.md#deferred-tools-delivery). Include previews and retained origins.
2. Sketch first delivery and a retry from a clean checkout with `fingerprint { delivery { github() } }` as a design probe. Compare a Kotlin adapter passed directly to the [existing recovery API](../../tools/fingerprint-plugin/README.md#retry-delivery-from-a-published-release). Show how each reaches the actual publisher tasks. Identify what the build can infer about repository and authentication in Actions and locally, and how verified release evidence supplies each origin tag and commit SHA.
3. Trace a paginated status read into typed evidence and a pending or successful write back to the right commit. After Central succeeds and Portal rejects one plugin, show how an operator records authorized clearance and retries only that ID. Compare the existing manual command with adapter assistance for recording clearance.

## Constraints and acceptance evidence

- Repeat both examples in a second consumer with different release conventions. Consider the [TestMints rehearsal](../../docs/fingerprint-plugin-bom.md#what-changed-in-the-testmints-rehearsal). Check whether its publication order and trust model fit first. Use another consumer if necessary. Distinguish actual usage from simulated changes. Identify which assumptions about tags, archive layout, status names or CI would leak into either caller.
- Show the complete customer diff for each option against today’s path. Count added and removed lines, required settings, callbacks, credentials, permissions, commands and manual interventions. Separate migration from recurring work. Include remaining local glue, any dependency on the GitHub CLI and effects on [minimal release configuration](../work_completed/TOOL-275-tools-selective-publication.md).
- Replay locally with simulated GitHub and registry responses. Verify exact reads and writes across pages, item overrides, quota deferral, retained origins and two tags sharing a commit. Failed or incomplete reads, ambiguous targets, interrupted writes and missing replay history must never grant permission to publish. Check that rejected attempts stay pending until explicit clearance and a consumed clearance cannot be reused. No live writes.
- Fingerprint owns retry decisions. Keep archive verification, publisher credentials, quota policy and authorization with their existing owners. Preserve the protected-attempt boundary, old Tools statuses, independent Dashboard and npm delivery, and callers without GitHub. Identify any compatibility or rollout commitments before recommending a new supported surface.

## Plan

1. Inventory what can actually disappear from Tools and select the contrasting consumer. Write both caller examples before proposing types or configuration.
2. Rehearse the paths, compare costs and failure behavior, and bring RoB the recommendation with its limits. If delivery is warranted, draft a separate implementation card with adoption and replay checks. This investigation authorizes no shipping API or default change.

## Execution log

- 2026-12-22 — RoB requested a write-up after TOOL-276 moved retry decisions into Fingerprint but left GitHub status handling in Tools. The opt-in spelling and adapter scope remain open.
