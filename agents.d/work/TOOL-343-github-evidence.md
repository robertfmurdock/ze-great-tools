# TOOL-343 — Use verified GitHub evidence in a coherent release plan

**Work card protocol: 8**

## Goal

Let a release owner supply trusted GitHub evidence once and obtain consistent Maven assignments [#439](https://github.com/robertfmurdock/ze-great-tools/issues/439). Preserve [existing 6.x readers](../work_completed/TOOL-337-read-github-archives.md). Route default changes to [TOOL-345](TOOL-345-release-upgrades.md).

## Flow

Bind the repository and baseline to the whole plan. Resolve verified archive history and exact status contexts. Recheck mutable facts against the original receipt before approval. Report what stopped the plan and which evidence to restore. Keep registry writes, clearance and retry authority with the caller.

## Constraints and acceptance evidence

- Preserve the mixed assignments, BOM, markers and generated requests in [TOOL-338](../work_completed/TOOL-338-testmints-archive-producer.md). A caller cannot accidentally plan each half of the same dependency graph independently through the recommended path.
- Reject a moved tag, incomplete history, mismatched repository, partial status pagination and drift after planning. Distinguish proven deferral from an uncertain pending upload across both callers. Unknown descriptions cannot authorize retry. No remote writes during comparison.

### Tools dogfooding

Adopt the public reader in [Tools’ archivePublication call](../../build.gradle.kts). Show which toolsEvidence callback logic, stageDistributionHistory work and [workflow downloads](../../.github/workflows/main.yml) disappear and which inputs CLI and Dashboard still need. Compare assignments and request counts against the old plan on identical evidence. Demonstrate that a moved tag stops approval through Tools’ entry point. If callers must join independent receipts or interpret raw status text to stay safe, revisit the boundary.

If Tools cannot use part of the API, document the concrete mismatch, show equivalent evidence from another consumer and assess whether changing Tools or simplifying the public API would remove the mismatch safely.

## Plan

1. Trace Tools' callback and [TestMints status handling](https://github.com/robertfmurdock/testmints/blob/2b0539e2/gradle/registry.py#L17-L55). Compare reuse of the existing reader with a constrained planner integration. Use TOOL-338's layout decision before expanding public support. If one producer is essential, demonstrate the invariant and a migration path.
2. Exercise the chosen route in Tools and a representative consumer. Compare caller edits, requests and approval checks. Reuse [TOOL-342](TOOL-342-release-archives.md) where archive verification overlaps.
3. Have an independent reviewer attempt to mix baselines or approve ambiguous evidence.

## Execution log

- 2027-01-01 — The deployed two-build plan demonstrates a consumer outcome. Its topology and status strings remain design inputs.

- 2027-01-01 — [GitHubComparison](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/archive/GitHubComparison.kt) already binds the repository and sorted origin listings to evidence, verifies staged files and caches downloads by asset ID. [Preview verification](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/archive/ArchiveRelease.kt) reads evidence again. Tools' callback instead rereads local history. Let the reader own release.json for stable planning, retain the CLI record and origin checks in [CliPlan](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/CliPlan.kt), and check preview-only callers before retiring history staging. TestMints records `Awaiting first submission` where Tools uses `Deferred by Tools quota pause`. Scope recognition to the producer's contract. A generic pending state cannot prove deferral.
