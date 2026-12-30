# TOOL-298 — Decide how Tools should detect changed delivery status before tagging

**Work card protocol: 8**

## Goal

Decide whether the Tools release owner needs a second GitHub status check before tagging a stable release that reuses a publication from a previous version.

## Outcome

Keep the staged receipt and the existing single publisher. RoB confirmed on 2026-12-30 that GitHub Actions is the only publishing system and releases run one at a time. No additional reads, workflow changes, Gradle tasks, Fingerprint API changes or publication permissions. Revisit before introducing a second writer, including an independent recovery job or status updater.

## Flow

1. [Planning](../../build.gradle.kts) runs [stageDistributionHistory](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/DistributionHistory.kt). A deferred origin qualifies for retention under [Tools policy](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PublicationPayload.kt).
2. [Tagger](../../.tagger) selects `main` for release. The [Build job](../../.github/workflows/main.yml) holds its workflow/ref concurrency group across planning, checks, stable tagging and distribution. Pushes, auto-merges, dispatches and reruns on that ref share the group. Other refs can run concurrently. An external status change or upload would bypass this boundary.
3. [Archive approval](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/archive/ArchiveRelease.kt) compares the evidence it receives. [Tools](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/ReleaseEvidence.kt) rereads the staged file. A newly pending item would block [a fresh plan](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/archive/ArchivePublication.kt), yet the previous receipt can still match. Delivery checks live history later, after tagging.
4. After the quota pause the first eligible stable run handles [deferred Tools delivery](../context/GITHUB_ACTIONS_PLAYBOOK.md#deferred-tools-delivery). [TOOL-325](../work/TOOL-325-verify-5x-delivery.md) still needs evidence of public 5.x availability. A snapshot or read-only preview cannot deliver it.

## Execution log

- 2026-12-26 — [TOOL-277](../work/TOOL-277-fingerprint-github-delivery-adapter.md) traced the staged input at `82724c21`. The gap is visible in wiring. No concurrent release incident or duplicate upload was observed.
- 2026-12-30 — At `0daa4d23` the Build job owns one workflow/ref group through distribution. No repository-wide exclusion for recovery or trusted status edits was evident. Both [dependency updates](../../.github/workflows/gradle-update.yml) and [wrapper updates](../../.github/workflows/update-gradle-wrapper.yml) can enable auto-merge. Checking the queue once or asking people to stop pushing cannot exclude a later run.
- 2026-12-30 — After reviewing the competing-writer scenario, RoB confirmed that separate publishers are outside the operating model. Updated the release playbook and the migration handoff. Source review only. No rehearsal, registry write or workflow intervention.

## Decision evidence

- **Risk.** [Item evidence](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublishedDelivery.kt) overrides channel evidence. A Portal submission records pending before upload. An item that was deferred at planning can therefore become ineligible while the receipt still matches the staged files. The live distribution check can stop delivery after the Git tag exists. This is a possible interleaving, not an observed incident.
- **Single publisher (chosen).** Build owns the whole window, including the time after a last status lookup. The release owner can check the Build queue and must stop conflicting recovery. Actions concurrency cannot enforce the operating rule against an independent writer.
- **Refresh (alternative).** [Origin verification](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/MavenAssets.kt) already resolves the tag to a commit and checks the archive identity. Stage the verified SHA and asset ID and digest with the original receipt, then compare fresh tag targets and listings and all relevant status pages on those SHAs at stable approval. Two one-page origins would add six requests with the current helpers (two commit lookups, two listings, two status pages), more for pagination. This is a request estimate, not a latency measurement. Fail closed on moved tags, changed assets, uncertain history or incomplete responses. No repeat archive download needed. A later write can still race the tag.

**Independent review** — The review298 agent checked the approval path and recovery sequence against the source. Its findings clarified ownership, when the estimated requests would run and how to compare evidence if this decision changes.

- Keep any future recovery in the stable job’s concurrency group through fresh staging and status reconciliation. Until there is such a path, escalate unresolved delivery to RoB.
- The cost assumes one check immediately before stable tagging after prerequisites for both `release` and `releaseAndDistribute`. Adding it to `verifyPublicationPreview` would also affect [checkRelease](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PlannedPublication.kt) and could run too early.
- The current status lookup uses a mutable version. A refresh would need both reads pinned to verified SHAs and contexts filtered by origin version. Compare retained items separately without replacing staged evidence. Replacing the [whole history](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/archive/ReleaseEvidence.kt) would invalidate the receipt even for unrelated rows or a successful catch-up.

The final review took about 20 seconds in addition to the initial source review. Token counts were unavailable. No blockers remained. I clarified the hypothetical reader in TOOL-277 after review. The Work Cards reference report found four links to this archive across three files. Validation covers local links and source, not hosted permission settings or public availability.
