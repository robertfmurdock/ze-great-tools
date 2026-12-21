# TOOL-194 — Assess whether a timed-out final check can be identified

**Work card protocol: 7**

## Goal

Can a maintainer distinguish a stranded check from a concurrent run after a final transport timeout? Give RoB evidence for deciding whether recovery guidance and diagnostics cover that case. Keep reporting advisory.

Update the [recovery guide](../../tools/github-checks-plugin/README.md#recover-an-open-check) so a maintainer knows when a timeout leaves enough evidence to identify the run.

## Flow

[Reporter](../../tools/github-checks-plugin/src/main/kotlin/com/zegreatrob/tools/checks/Reporter.kt) queues completion behind live updates on one worker and waits up to three seconds. [CheckRun](../../tools/github-checks-plugin/src/main/kotlin/com/zegreatrob/tools/checks/CheckRun.kt) knows the created ID and includes it on HTTP rejection. Transport timeout and worker deadline warnings omit it. A maintainer must match the finished invocation to the correct run.

## Constraints and acceptance evidence

Use two same-name checks on one SHA with distinct loopback IDs. Compare rejection, final request timeout and a final update queued behind a slow live request. Record the visible warning, received PATCH IDs and whether completion reached the server. Separate a lost response from a missed write. Preserve the build verdict and avoid guessing an ID when creation was never acknowledged. Use controlled request release and bounded waits. No hosted mutation.

## Outcome

The [recovery guide](../../tools/github-checks-plugin/README.md#recover-an-open-check) now separates identity from current state. A timeout alone establishes neither. A maintainer needs an independent invocation-to-ID record or must leave ambiguous checks alone. [TOOL-198](../work_completed/TOOL-198-checks-timeout-diagnostics.md) leaves the diagnostic decision with RoB.

## Execution log

2026-12-21 — [TOOL-173](../work_completed/TOOL-173-identify-rejected-check-updates.md) proves rejection handling. Two serial requests with two-second budgets can exceed the final wait. The [recovery assessment](../work_completed/TOOL-161-assess-github-checks.md) requires exact identity. This left open whether another signal suffices on timeout.

### Loopback evidence and guide walkthrough

2026-12-21 — At 1a7a6c3f, ran temporary Gradle consumers with the local plugin classpath and dummy credentials. Held sibling task 101 open while running each comparison against the same repository, name Gradle and SHA (40 a's). [ChecksClient.create](../../tools/github-checks-plugin/src/main/kotlin/com/zegreatrob/tools/checks/ChecksClient.kt) sent distinct random external IDs, absent from the job logs. Only the server trace linked them to numeric IDs.

The task for 105 returned when the server received its first live PATCH (500 ms interval). Other comparison tasks used a long interval to isolate completion. Held responses until the respective build exited (8 s fallback, 35 s process limit). The loopback handler controlled whether it applied each write. No hosted mutation.

| Server trace | Job log and verdict | Guide using job and check records alone |
| --- | --- | --- |
| Final PATCH 102 rejected, still open | `GitHub Checks stopped (HTTP 429), check run 102. Check checks:write and rate limits before retrying.` Success | Select 102, matching the trace. Verify target, owner and abandonment before recovery. |
| Final PATCH 103 applied, response withheld | `GitHub Checks request timed out. Check endpoint and connectivity.` Success | No ID. Leave open checks alone. With a separate job trace identifying 103, lookup shows completion. |
| Final PATCH 104 received but discarded | Same request timeout. Original task failure and exit 1 preserved | No ID. Leave open checks alone. A separate trace identifying 104 would allow checking whether it remains open. |
| Live PATCH 105 followed 2.001 s later by final PATCH 105, applied | Request timeout, then `GitHub Checks timed out waiting for the final result.` Success, then `GitHub Checks request failed. Check endpoint and connectivity (InterruptedException).` | No ID. Leave open checks alone. The worker deadline did not prevent delivery in this run. |
| POST 106 applied without acknowledgement, no PATCH | Request timeout. Success | No ID. No update path to correlate. Leave alone. |

Released 101 last and received its successful final PATCH. The two-second request timeout in ChecksClient and three-second wait in Reporter explain the overlapping warnings. Receipt does not prove application. These observations establish possible outcomes, not hosted frequencies or an invariant warning order.

### Implementation notes

Whole-change review traced the guide through each observed warning and found no further changes needed. Gradle verified local Markdown links. No external links changed. Reviewed README wording and formatting manually because the IDEA bridge timed out after reopening the project. Documentation only, with no production or test changes.
