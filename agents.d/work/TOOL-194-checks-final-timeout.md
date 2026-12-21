# TOOL-194 — Assess whether a timed-out final check can be identified

**Work card protocol: 7**

## Goal

Can a maintainer distinguish a stranded check from a concurrent run after a final transport timeout? Give RoB evidence for deciding whether recovery guidance and diagnostics cover that case. Keep reporting advisory.

Update the [recovery guide](../../tools/github-checks-plugin/README.md#recover-an-open-check) so a maintainer knows when a timeout leaves enough evidence to identify the run.

## Flow

[Reporter](../../tools/github-checks-plugin/src/main/kotlin/com/zegreatrob/tools/checks/Reporter.kt) queues completion behind live updates on one worker and waits up to three seconds. [CheckRun](../../tools/github-checks-plugin/src/main/kotlin/com/zegreatrob/tools/checks/CheckRun.kt) knows the created ID and includes it on HTTP rejection. Transport timeout and worker deadline warnings omit it. A maintainer must match the finished invocation to the correct run.

## Constraints and acceptance evidence

Use two same-name checks on one SHA with distinct loopback IDs. Compare rejection, final request timeout and a final update queued behind a slow live request. Record the visible warning, received PATCH IDs and whether completion reached the server. Separate a lost response from a missed write. Preserve the build verdict and avoid guessing an ID when creation was never acknowledged. Use controlled request release and bounded waits. No hosted mutation.

## Plan

1. Trace what the job log and existing recovery steps let a maintainer match in each case.
2. Report when identification is reliable and what remains ambiguous, without adding retries or automatic closure.
3. Walk through the guide using only operator-visible evidence for each case. Check the selected ID against the loopback trace, or confirm the guide tells the maintainer to leave an ambiguous run alone.

## Execution log

2026-12-21 — [TOOL-173](../work_completed/TOOL-173-identify-rejected-check-updates.md) proves rejection handling. Two serial requests with two-second budgets can exceed the final wait. The [recovery assessment](../work_completed/TOOL-161-assess-github-checks.md) requires exact identity. Whether another signal suffices on timeout remains open.
