# TOOL-341 — Distinguish a changed release from an incompatible fingerprint

**Work card protocol: 8**

## Goal

Let a release workflow decide whether to release after a Fingerprint upgrade without parsing manifest diffs. [#437](https://github.com/robertfmurdock/ze-great-tools/issues/437) reports an unnecessary stable release. Preserve existing 6.x consumers and incubate the safer decision through a compatible entry point. Hand any default change to [TOOL-345](../work/TOOL-345-release-upgrades.md).

## Flow

Run compareRelease against the previous release at its build version. Fingerprint determines whether the evidence is comparable, then compares all configured inputs. Give CI one documented decision for unchanged, changed or unable to compare. Stop an unresolved comparison before version selection and explain how to recover. Keep the producer version available for diagnosis.

## Constraints and acceptance evidence

- Establish the last comparable passing case and reproduce the [TestMints run](https://github.com/robertfmurdock/testmints/actions/runs/53213410319) at the workflow boundary. [FingerprintTask](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/FingerprintTask.kt) hashes pluginVersion. Check why the export path let absence of a match authorize release.
- A compatible tooling-only change skips release. A real change including a JS-only input advances it. Unknown semantics, corrupt evidence and missing history cannot silently choose either result. Distinguish an intentional first release. Exercise the actual shell handoff, including stale exports and nonzero exit handling.

### Tools dogfooding

Adopt the public comparison result in [Tools’ Build workflow](../../.github/workflows/main.yml). Replace the inference from continue-on-error, step outcome and FINGERPRINT_MATCHES_PREVIOUS with an explicit handoff to calculateVersion. Show the workflow diff and the policy still owned by Tools. Trace the actual handoff for a compatible upgrade, a genuine change and failed comparison. The last must stop before version selection even with a stale match. If callers must parse logs or duplicate compatibility rules, simplify the contract before closeout.

If Tools cannot use part of the API, document the concrete mismatch, show equivalent evidence from another consumer and assess whether changing Tools or simplifying the public API would remove the mismatch safely.

## Outcome

Tools' [Build workflow](../../.github/workflows/main.yml) uses the [opt-in comparison gate](../../tools/fingerprint-plugin/README.md#gate-a-release-in-github-actions). The old export remains available. Audit input selection, encoding and publication contributions before adding producer aliases. No new default is required.

**Component map and test walkthrough** — [ReleaseDecisionWorkflowTest](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/ReleaseDecisionWorkflowTest.kt) runs the workflow shell in `onlyAnExplicitDecisionFromASuccessfulComparisonReachesVersionSelection`. A unique successful output selects the snapshot or change path. Failed resolution, failed comparison, missing, unknown and duplicate outputs leave no invocation, even with a stale export. Inside [compareRelease](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/ReleaseComparison.kt), [compatibleUpgradeSkipsReleaseUntilOnlyTheJavascriptManifestChanges](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/ReleaseComparisonFunctionalTest.kt) exercises replay across version labels and a real JS change on cache reuse. In the same suite, `movingTheSameManifestToAnotherProducerCannotSuppressARelease` rejects a matching aggregate with changed ownership. The integrated repository check passed with all twelve comparison cases and the workflow test executed.

## Execution log

- 2027-01-01 — TestMints reports all 107 publications retained and npm unchanged. Matching publication reports alone cannot establish aggregate equality.

- 2027-01-01 — [Last matching Build](https://github.com/robertfmurdock/testmints/actions/runs/53160829916) forced snapshot. [Next Build](https://github.com/robertfmurdock/testmints/actions/runs/53200519928) changed Mint Logs Runs.kt and its JAR. The reported 12.9.4 comparison changed four producer versions only. The legacy TestKit reproduction printed a difference and wrote no match. Tools and TestMints had treated absence as permission to advance.
- [GitHub gate](../../tools/fingerprint-plugin/README.md#gate-a-release-in-github-actions) opts all builds into replay with `-PfingerprintReleaseDecision=true`. Legacy logs omit source bytes and per-build boundaries. [Replay](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/ReleaseDecision.kt) hashes the actual candidate under bounded historical aliases and includes the publication contribution. The 6.0.0 to 6.1.1 source diff leaves aggregate generation, input selection and publication contribution intact. Invalidate aliases and replay schema together on semantic changes. Historical labels alone cannot prove an old manual override. Use cross-version replay only for previously automatic labels. Keep custom labels unchanged. Existing calls keep the original digest and exports.
- [Composite TestKit](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/ReleaseComparisonFunctionalTest.kt) replays a frozen 6.0.0 aggregate at 6.1.0, then changes only the JS manifest on configuration-cache reuse. The early read and subsequent override initially escaped. Freeze the opted-in version on read. Missing requested assets also escaped before digest verification covered every requested file. [Workflow shell](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/ReleaseDecisionWorkflowTest.kt) observes the actual version invocation or its absence with stale exports and failed commands. Tools has existing releases and fails on missing history.
- Read-only Tools `:compareRelease --github` at 6.1.1 resolved the local implementation, preserved mixed labels and staged five assets identical to the independent download. It returned changed. Local source edits and macOS directory lengths differ from Linux, so this demonstrates the wiring only. No hosted release or historical TestMints rebuild was performed.
- **Independent review** — The lead found that moving an unchanged contents.json between builds can swap two local digests. Sorting preserves the aggregate and the same rows appear in the log. The TestKit move initially succeeded and reported a match. The gate now stops on conflicting project ownership even when replay matches. The saved fixture includes the original JS source owner. The move took 0.427 s and the upgrade followed by the JS edit took 1.389 s during the review rerun.

- 2027-01-01 — Reopened after the [hosted comparison stopped](../failure-log.md#tool-341). The workflow now reads exactly one decision alongside the Gradle action’s scan URL. The workflow test failed before the fix in both write orders. It also checks missing, repeated, multiline and malformed results. Independent review by the comparison agent confirmed exit handling and suggested testing malformed input after a valid decision. Added that case. Hosted validation remains pending.
