# TOOL-253 — Let CI plan a selective release without extracting the comparison version

**Work card protocol: 7**

## Goal

Let a release owner supply the trusted previous tag and the candidate from existing policy without maintaining a record download, a `calculateVersion` callback or a comparison-version file in CI. Deliver a runnable [consumer guide](../../docs/fingerprint-plugin-bom.md#run-the-composite-release-from-a-clean-checkout) and compatible opt-in under [TOOL-156](TOOL-156-january-major-removals.md#compatible-additions). Keep ordinary publication and explicit local planning available.

## Flow

1. Keep Tagger’s previous tag, aggregate comparison, snapshot decision and candidate calculation. Today the [TOOL-249 rehearsal](../work_completed/TOOL-249-selective-release-workflow.md) also downloads the record before calculation, reads the libraries version and passes it back as `-Pversion` to planning.
2. With the root opt-in, the release owner requests `planSelectivePublication` for a trusted tag and candidate. Supply the recorded comparison version before the participating producers capture their versions. [Planning](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/SelectivePublication.kt) currently retrieves the published record during task execution, after project configuration.
3. The existing approved `release` request stages and delivers the plan at the candidate. A clean checkout can repeat the workflow against the delivered record.

## Constraints and acceptance evidence

- Show the complete root and CI diff against the current guide. Keep producer declarations unchanged. Count Gradle requests, nested processes, downloads and caller-maintained files. Keep planning and release at two requests and independent verification visible. Moving the same work into a customer script does not reduce adoption cost.
- Use a packaged plugin, simulated GitHub and local repositories. Start with tag 1.2.4, comparison 1.2.3 and candidate 1.2.5. Include an early-configured included build. Verify the generated inventories, selected uploads and resolved versions after an unrelated edit. Repeat unchanged from a clean checkout with a fresh candidate and expect zero uploads.
- Check how different recorded versions per build are handled. Preserve the existing supported scope and diagnose unsupported combinations before staging. Never silently choose the first build or substitute the tag.
- Preserve [published baseline verification](../work_completed/TOOL-247-verified-release-baseline.md), approval and pause gates. If an earlier read supplies configuration, show that a substituted record cannot authorize a plan using different inputs. Ordinary builds and snapshots must not acquire a new hosted lookup. Reuse existing failure evidence where the path is unchanged.

## Plan

1. Trace the earliest version read in both included builds and the latest point that trusted evidence can reach it. Compare using an existing policy request with obtaining the record during planning. Choose the smallest safe integration by caller edits, requests and failure behavior.
2. Deliver the handoff with a packaged composite regression and replace the manual guide steps. If neither route preserves verification and the request budget, bring RoB the concrete tradeoff before relaxing either.

## Execution log

- 2026-12-22 — RoB invited adoption-cost follow-up after TOOL-249. The previous tag, comparison version and candidate differed in the rehearsal. The extra file and callback are visible in the current guide. No change to release policy or hosted delivery was requested.
