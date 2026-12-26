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
