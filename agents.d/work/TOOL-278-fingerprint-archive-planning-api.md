# TOOL-278 — Narrow Fingerprint’s archive planning API while keeping setup small

**Work card protocol: 7**

## Goal

Let a build author plan and verify a selective Maven release without adopting Tools’ GitHub conventions or implementing release decisions. Give Fingerprint maintainers a small contract they can support as evidence sources and release conventions change. Deliver it in Tools and the [Maven-only example](../../docs/fingerprint-plugin-bom.md#plan-an-archive-before-registry-delivery). Preserve [TOOL-275](../work_completed/TOOL-275-tools-selective-publication.md)’s one root opt-in and two selective requests.

## Flow

1. Start with the [root declaration](../../build.gradle.kts), [shared policy](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PublicationPayload.kt) and [producer](../../tools/build.gradle.kts) at `5e2a873a`. Show the build author’s ordinary configuration and what changes when the same verified release and history come from another source.
2. Trace the trusted baseline through [listing verification](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/archive/ReleaseEvidence.kt), [planning](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/archive/ArchivePublication.kt) and [approval](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/archive/ArchiveRelease.kt). Isolate provider-specific parsing and storage. Keep verification of origin, completeness and freshness explicit. Fingerprint decides what advances, what can be retained and why. Tools owns quota policy and its independent CLI and Dashboard choices.
3. The included build applies [assignments](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/archive/PublicationAssignment.kt) before producer configuration. Fingerprint verifies metadata and the approved plan before tagging. Existing published records still feed [archive delivery and retries](../work_completed/TOOL-276-fingerprint-delivery-api.md).

## Constraints and acceptance evidence

- Show the supported surface before and after, including Gradle tasks, options, callback and return types, transitive types and documented file contracts. Trace each retained public choice to a caller. Check raw TSV rows, XML helpers, paths, task names and preview overrides. Make it impossible for a diagnostic preview to stand in for verified release evidence.
- Separate choices that affect correctness from conventions that can stay private. Examine Central and Portal names, three-part versions, one managed group, default directories and the independent plugin slot. For each, justify keeping the constraint, hiding it or exposing a choice. A probe alone does not justify a new setting, provider framework or promise to support more layouts.
- Compare the complete customer diff for Tools and the Maven-only example, including shared build logic, producer edits, CI, credentials and manual steps. Count added and removed lines separately from plugin code and tests. List required settings, callbacks and commands before and after. Preserve the simple path without a customer-written planner, assignment reader, verification tasks, nested builds or manual evidence transfers. Explain any added recurring work and what it buys.
- Replay both clients locally. Use a contrasting source of equivalent evidence without GitHub JSON, Tools status strings or a customer-generated copy of its staging files. Show which code changes and compare assignments, reasons, selected bytes, marker targets and BOM constraints. A local fixture suffices. Preserve first release, additions, safe removal, dangling-reference rejection, mixed versions, success and explicit deferral. Missing, conflicting or changed evidence and a changed policy must block unsafe reuse before any tag or upload. Simulate writes.
- Check what actually shipped before changing signatures. Narrow unshipped experiments in place. Preserve shipped callers, legacy record readers, snapshots, signing and the stricter selective delivery path. Use compatible incubation and record any proposed removal under [TOOL-156](TOOL-156-january-major-removals.md). RoB owns breaking changes and default switches.
- [TOOL-277](TOOL-277-fingerprint-github-delivery-adapter.md) investigates GitHub status reads and writes for recovery. This cleanup can proceed independently. It does not authorize shipping a GitHub adapter or committing to a particular DSL.

## Plan

1. Inventory reachable commitments and release evidence. Write both caller examples first. Compare the smallest change that hides implementation details with a design that also isolates evidence acquisition. Judge both by safety, promises made and recurring caller work.
2. Implement the smallest supported boundary that passes the contrasting-source replay. Migrate Tools with it and remove displaced wiring. If safety requires more customer configuration or an additional request, bring RoB the concrete tradeoff before accepting it.
3. Run the clean consumer example and Tools release rehearsal, review the full customer diff and publish the tested setup, support limits and migration guidance in the consumer guide.

## Execution log

- 2026-12-22 — RoB requested cleanup after reviewing TOOL-275’s coupling and the risk of committing to more public API than maintainers want to support. Minimal configuration remains a goal. The suggested GitHub DSL was illustrative.
