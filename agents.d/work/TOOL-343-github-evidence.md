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

1. Extend the same evidence boundary to [one coordinated plan](../work_completed/TOOL-338-testmints-archive-producer.md) without splitting producer assignments. Bind the archive format to its verified [status semantics](https://github.com/robertfmurdock/testmints/blob/2b0539e2/gradle/registry.py#L17-L55). Keep unfamiliar pending descriptions ambiguous. Reuse [TOOL-342](TOOL-342-release-archives.md) for archive verification.
2. Exercise both original mixed and all-retained TestMints cases, including subsequent approval, without migrating the consumer. Reassess GitHub request cost against the same checks.
3. Have an independent reviewer attempt to mix baselines or approve ambiguous evidence.

## Execution log

- 2027-01-01 — The deployed two-build plan demonstrates a consumer outcome. Its topology and status strings remain design inputs.

- 2027-01-01 — [GitHubComparison](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/archive/GitHubComparison.kt) already binds the repository and sorted origin listings to evidence, verifies staged files and caches downloads by asset ID. [Preview verification](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/archive/ArchiveRelease.kt) reads evidence again. Tools' callback instead rereads local history. Let the reader own release.json for stable planning, retain the CLI record and origin checks in [CliPlan](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/CliPlan.kt), and check preview-only callers before retiring history staging. TestMints records `Awaiting first submission` where Tools uses `Deferred by Tools quota pause`. Scope recognition to the producer's contract. A generic pending state cannot prove deferral.

- 2027-01-01 — RoB chose to dogfood the supported reader and use measured friction to guide further improvements. [Tools registration](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/ReleaseEvidence.kt) replaces `archivePublication(... evidence = { toolsEvidence(...) })` with `archivePublication(... GitHubComparison(REPO, version, commit, directory) ...)`. The [workflow](../../.github/workflows/main.yml) no longer writes a separate listing. Stable planning drops `stageDistributionHistory`. [Diagnostic preview](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PreviewPublication.kt) retains this task and legacy absence handling, including the pre-archive [5.15.1](../work_completed/TOOL-186-always-plan-tools-releases.md) case. Stable approval requires a pinned published baseline with known origins or an explicitly confirmed first release with no previous inputs. The CLI still checks its recorded origins, archives and npm integrity using the verified listing. Dashboard still decides its own version using public metadata and delivery state.
- 2027-01-01 — [Tools planning test](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/PublicationPreviewTest.kt) reproduced a successful stale plan after a changed tag with local success history. The same input now fails on the tag and revokes the old receipt. [Interrupted pagination](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/ReleaseComparisonFunctionalTest.kt) also exposed dummy signing, Portal and Sonatype credentials in each read subprocess. [The reader](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/archive/GitHubComparison.kt) now excludes those environment variables, preserving the GitHub token. No publisher action was exercised.
- 2027-01-01 — Read-only local verification from 8acf5013 with the Tools registration against 6.1.1 at `ef333814`. The existing `previewPublication --require-listing` and new `planPublication` for a local 6.1.2 candidate matched every decision and reason (60 Maven/Portal entries retained across six origins, Dashboard advanced separately). Only the evidence identity differed. `verifyPublicationPreview` rejected a substituted 6.1.0 commit pin and accepted the original in 15.9 s. These checks used published data, without moving tags, releasing or testing hosted credentials.
- Cost model for that baseline, excluding CLI, Dashboard and comparison. Old listing plus six origin lookups, listings, downloads and status reads cost 25 nominal gh calls. The first read now loads seven annotated refs, tag objects, releases and paginated asset lists, six ZIPs and six status histories (40). It repeats all except cached, digest-verified ZIP downloads after the independent decisions, at checkRelease and before tagging (34 each). Total 142 gh invocations by code inspection, excluding additional HTTP pages. The observed API quota changed by 21 on one verification, which cannot measure process count. No throttling observed. Preserve fresh mutable checks even if reducing repeated work.
- With the credential fix changing Fingerprint itself, both routes again matched every assignment and reason. The implementation, marker and BOM advanced together, selecting 817,266 of 2,788,908 Central bytes. The Portal choices advanced Fingerprint and the independently selected Dashboard. The new plan took 77 s including CLI and Dashboard with fresh downloads. The API quota changed by 55 during this interval. The diagnostic preview omits CLI and Dashboard verification, so its time cannot isolate the reader's cost.
