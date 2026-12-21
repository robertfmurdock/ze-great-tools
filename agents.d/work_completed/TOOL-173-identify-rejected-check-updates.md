# TOOL-173 — Identify the Gradle check left open by a rejected update

**Work card protocol: 6**

## Goal

Proposed by [TOOL-161](../work_completed/TOOL-161-assess-github-checks.md). RoB decides whether the run ID belongs in the job warning. Let a maintainer distinguish a stale check from other Gradle runs on the same commit. Keep reporting advisory and leave cleanup with the owning app.

## Flow

[Reporter](../../tools/github-checks-plugin/src/main/kotlin/com/zegreatrob/tools/checks/Reporter.kt) schedules creation, live updates and completion on one worker. [CheckRun](../../tools/github-checks-plugin/src/main/kotlin/com/zegreatrob/tools/checks/CheckRun.kt) stores the numeric ID returned by ChecksClient and passes a warning to the Gradle logger before clearing the ID on rejection. A rejected POST has no known ID. The [guide](../../tools/github-checks-plugin/README.md) shows how to match the ID to the target commit and finished invocation, check for abandonment and complete only that run. A rerun creates another ID.

## Constraints and acceptance evidence

- In [ChecksTest](../../tools/github-checks-plugin/src/test/kotlin/com/zegreatrob/tools/checks/ChecksTest.kt), reject a live PATCH with 429 and a secret-bearing body on loopback. Require one warning with ID and rate advice and no further requests. Exercise the same rejection handler on completion in two successful Gradle builds. Check cache reuse, distinct IDs in the respective warnings and no leaked token or response text.
- Reject a failing build's final PATCH. Require its ID and the original build failure. Keep the rejected-create case free of invented IDs and preserve successful payloads. No automatic retries or closure.
- Current-major diagnostic addition only. No DSL, environment, payload or caller migration. No removal for [TOOL-156](../work/TOOL-156-january-major-removals.md).

## Outcome

The job warning identifies the rejected check update. The guide covers manual recovery. No retry or cleanup runs automatically.

## Execution log

- Treated RoB's request to work on TOOL-173 as selection of the warning proposed in TOOL-161. The initial loopback build showed HTTP 429 and advice but omitted the returned ID.
- Component review traced [ChecksClient.create](../../tools/github-checks-plugin/src/main/kotlin/com/zegreatrob/tools/checks/ChecksClient.kt) to Reporter on its single worker. Both PATCH paths use the same stored ID. Reporter now includes it before clearing it on rejection. The client still passes only the HTTP status on rejection.
- TestMints review of ChecksTest found no further changes needed. `rejectedLiveUpdateStopsReportingAndWarnsOnlyForItsOwnRunEvenOnCacheReuse` pairs successful builds with exact warnings for IDs 1 and 3. The request sequence catches extra updates and the output checks reject leaked token and body text. `rejectedFinalUpdateIdentifiesTheRunAndPreservesTheBuildFailure` checks the failure conclusion, HTTP 404 warning and original task error. `rejectedCreateStopsReportingWithoutClaimingARunId` requires only POST and the original ID-free warning. `eachInvocationOwnsItsCheckEvenOnCacheReuse` still checks successful completion and independent creates.
- IDEA found no README issues. Gradle check covers local Markdown links. Recovery instructions were reviewed against the worker lifecycle. No hosted checks were modified.
- Reopened after RoB identified the [missed waits](../failure-log.md#tool-173) in `f2834431`. Replaced the slow scenario with `rejectedCompletionWarnsOnlyForItsOwnRunEvenOnCacheReuse` for Gradle output and `rejectedLiveUpdateWarnsOnceAndSuppressesLaterUpdatesAndCompletion` for CheckRun. The latter caught two extra PATCH requests with ID clearing temporarily removed. Review confirmed both use the same loopback client configuration and the existing composite tests still exercise scheduled live updates. The production interval is unchanged.
