# TOOL-198 — Identify known check runs on timeout

**Work card protocol: 7**

## Goal

Let a maintainer use a finished job's log to look up the exact GitHub check after a timeout. [TOOL-194](TOOL-194-checks-final-timeout.md) found both applied and unapplied completions with identical warnings.

## Flow and component map

[Reporter](../../tools/github-checks-plugin/src/main/kotlin/com/zegreatrob/tools/checks/Reporter.kt) creates one [CheckRun](../../tools/github-checks-plugin/src/main/kotlin/com/zegreatrob/tools/checks/CheckRun.kt) per invocation. Its worker stores the ID returned by [ChecksClient.create](../../tools/github-checks-plugin/src/main/kotlin/com/zegreatrob/tools/checks/ChecksClient.kt) only after the POST response is parsed. CheckRun formats the optional ID for HTTP rejection and request timeout. Rejection stops updates separately so the acknowledged ID remains available.

When the three-second final wait expires, Reporter asks that same CheckRun to warn before interrupting the worker. A volatile read makes the ID available to the finishing thread without extending the wait. Both paths use the existing Gradle warning sink. The build verdict, request budgets and manual recovery policy are unchanged.

## Outcome

The [recovery guide](../../tools/github-checks-plugin/README.md#recover-an-open-check) shows both timeout warnings. Look up the ID and verify ownership and current status before acting. A timeout cannot establish delivery. An unacknowledged create supplies no ID. No automatic closure or retry was added.

## Execution log

2026-12-21 — RoB selected exact lookup from the job log for both warnings. In TOOL-194 this permits lookup of 103 (completed) and 104 (still open), while 106 (lost create response) remains ambiguous.

### Test walkthrough and review

In [ChecksTest](../../tools/github-checks-plugin/src/test/kotlin/com/zegreatrob/tools/checks/ChecksTest.kt):

- `createTimeoutWarnsWithoutAnIdOrFailingTheBuild` holds the POST response through a successful Gradle build. It checks the sole POST and exact ID-free request warning.
- `updateTimeoutIdentifiesItsRunWhileAnotherCheckIsOpenOnTheSameCommit` opens two loopback checks, then times out completion and a live update. It checks both target IDs and exact warnings. The initial real PATCH timed out with no ID in the warning. The internal CheckRequests interface lets the routine test throw the same exception immediately while retaining real creates.
- `finalWaitTimeoutUsesOnlyItsOwnWorkerAcknowledgementOnTheSameCommit` creates both checks on a worker and warns on the calling thread. It requires no ID for an unacknowledged invocation, then 1 and 2 in order. The original warnings omitted both IDs. This exercises the warning directly. The future synchronizes the test, so visibility during a real deadline relies on the volatile field and Reporter wiring reviewed above.
- `rejectedLiveUpdateWarnsOnceAndSuppressesLaterUpdatesAndCompletion` verifies that keeping the ID after rejection still yields only one PATCH and one warning.

TestMints review strengthened the request scenario to observe both IDs. The two new cases took about 0.10 s combined. The existing lost-create case still takes about 2.13 s. Whole-change review traced both paths and found no further changes needed. No hosted checks were modified.

Gradle verified Markdown links. No external links changed. Reviewed guide wording and formatting manually while the IDEA bridge was unresponsive.
