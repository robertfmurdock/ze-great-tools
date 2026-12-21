# TOOL-198 — Decide whether to identify known check runs on timeout

**Work card protocol: 7**

## Goal

RoB decides whether a finished job's timeout diagnostics should identify an acknowledged check run for manual recovery. [TOOL-194](../work_completed/TOOL-194-checks-final-timeout.md) found both applied and unapplied completions with identical warnings. The ID would support a lookup only.

## Flow

[CheckRun](../../tools/github-checks-plugin/src/main/kotlin/com/zegreatrob/tools/checks/CheckRun.kt) owns the POST result and warns on request timeout. [Reporter](../../tools/github-checks-plugin/src/main/kotlin/com/zegreatrob/tools/checks/Reporter.kt) can separately warn on the finishing thread when its worker exceeds the final wait. Neither timeout message currently identifies the run.

## Constraints and acceptance evidence

If selected, check both warning paths against concurrent same-SHA runs. Match only the acknowledged ID for that invocation, including across threads. Keep lost creates ID-free, preserve build results and avoid claims about whether completion took effect. Keep reporting advisory. No automatic closure or retries.

## Plan

1. Review the [recovery guide](../../tools/github-checks-plugin/README.md#recover-an-open-check) with RoB. Decide whether the job log alone needs to support exact lookup after a timeout.
2. If selected, deliver the diagnostics, focused coverage and guide together. Keep real deadline waits out of routine checks where the decision can be exercised directly.
