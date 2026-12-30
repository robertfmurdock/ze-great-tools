# TOOL-298 — Decide how Tools should detect changed delivery status before tagging

**Work card protocol: 8**

## Goal

**Proposed, awaiting RoB's decision.** A Tools release owner should know whether a new tag can retain a publication whose delivery became uncertain after planning. Decide whether to refresh the relevant GitHub statuses before the stable tag or rely on exclusive operator coordination. Keep the current public API, retention policy, quota pause and release order. No implementation or hosted operation approved.

## Flow

1. [Planning](../../build.gradle.kts) runs [stageDistributionHistory](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/DistributionHistory.kt). A deferred origin qualifies for retention under [Tools policy](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PublicationPayload.kt).
2. Once the pause ends, an authorized [catch-up](../context/GITHUB_ACTIONS_PLAYBOOK.md#deferred-tools-delivery) outside Actions could record a pending attempt during verification. The [workflow](../../.github/workflows/main.yml) serializes its jobs per ref. That does not serialize an operator's separate invocation. Only trusted status writers can produce this transition.
3. [Archive approval](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/archive/ArchiveRelease.kt) compares the evidence it receives. [Tools](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/ReleaseEvidence.kt) rereads the staged file. A newly pending item would block [a fresh plan](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/archive/ArchivePublication.kt), yet the previous receipt can still match. Delivery checks live history later, after tagging.

## Constraints and acceptance evidence

- Compare an operator exclusion covering the entire plan-to-release window with reading every status page per relevant origin once at final approval. For two origins with one page each the latter adds two status reads, assuming already verified target SHAs. Current staging retains only origin version, channel, state and item. Include the cost of binding verified SHAs and asset identities to the initial receipt and comparing them again. Test a moved tag with unchanged status. Neither a single read nor a receipt prevents a subsequent concurrent write.
- If a refresh is chosen, exercise the existing Tools approval path with unchanged staged files and a changed status source. A newer pending item must override the deferred origin and stop the tag. An unavailable later page must block approval. An unchanged state permits approval. Keep unrelated contexts and other tags on the same commit independent. Preserve receipt checks and ordinary offline diagnostics. Avoid new CLI steps, archive downloads and registry credentials for reading statuses.
- If operator coordination suffices, identify who enforces it across CI and manual recovery and how release owners learn of conflicting work. No new GitHub contract for Fingerprint.

## Plan

1. Confirm whether concurrent manual delivery is already excluded operationally and who owns that guarantee. Bring RoB the residual risk and cost before changing the workflow or adding reads.
2. If approved, verify the chosen approach with an independent review of the approval gate and recovery sequence. No rehearsal or live writes.

## Execution log

- 2026-12-26 — [TOOL-277](TOOL-277-fingerprint-github-delivery-adapter.md) traced the staged input at `82724c21`. The gap is visible in wiring. No concurrent release incident or duplicate upload was observed.
- 2026-12-30 — At `0daa4d23` the Build job owns one workflow/ref group through distribution. No repository-wide exclusion for recovery or trusted status edits was evident. Both [dependency updates](../../.github/workflows/gradle-update.yml) and [wrapper updates](../../.github/workflows/update-gradle-wrapper.yml) can enable auto-merge. Checking the queue once or asking people to stop pushing cannot exclude a later run.

## Decision evidence

- **Risk.** [Item evidence](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublishedDelivery.kt) overrides channel evidence. A Portal submission records pending before upload. An item that was deferred at planning can therefore become ineligible while the receipt still matches the staged files. The live distribution check can stop delivery after the Git tag exists. This is a possible interleaving, not an observed incident.
- **Coordination.** Leave Build in control by default. Before exceptional writes, one owner must exclude new starts, drain outstanding work, confirm other writers are idle and communicate handback. This covers writes after the last read without adding release requests. It depends on control of every writer.
- **Refresh.** [Origin verification](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/MavenAssets.kt) already resolves the tag to a commit and checks the archive identity. Stage the verified SHA and asset ID and digest with the original receipt, then compare fresh tag targets and listings and all relevant status pages on those SHAs at stable approval. Two one-page origins would add six requests with the current helpers (two commit lookups, two listings, two status pages), more for pagination. This is a request estimate, not a latency measurement. Fail closed on moved tags, changed assets, uncertain history or incomplete responses. No repeat archive download needed. A later write can still race the tag.

**Independent review** — A second agent reviewed the approval path and recovery procedure against the source. It identified three conditions for the options above.

- Hold exclusion through the entire recovery, including fresh staging, status reconciliation and explicit handback. If a trusted writer cannot be excluded, stop exceptional writes. Existing publishing permissions still apply.
- The cost assumes one check immediately before stable tagging after prerequisites for both `release` and `releaseAndDistribute`. Adding it to `verifyPublicationPreview` would also affect [checkRelease](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PlannedPublication.kt) and could run too early.
- The current status lookup uses a mutable version. A refresh would need both reads pinned to verified SHAs and contexts filtered by origin version. Compare retained items separately without replacing staged evidence. Replacing the [whole history](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/archive/ReleaseEvidence.kt) would invalidate the receipt even for unrelated rows or a successful catch-up.
