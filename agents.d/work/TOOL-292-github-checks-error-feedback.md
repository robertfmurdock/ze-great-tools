# TOOL-292 — Show GitHub Checks reporting errors where the build's reader looks

**Work card protocol: 7**

## Goal

When the GitHub Checks plugin cannot reach GitHub, the reader of a GitHub Actions run should still see that the check is missing or stale and why, without searching the Gradle log. [TOOL-291](../work_completed/TOOL-291-warnings-as-errors.md) made those failures non-blocking errors that never fail the build. This card surfaces them through another GitHub feedback channel when one is available, and keeps them non-blocking.

Compatibility: no major change. Outside GitHub Actions, or when the feedback channel is unavailable, behavior stays as TOOL-291 left it.

## Flow

1. A failed exchange with GitHub (rejection, timeout or network failure) reaches the plugin's non-blocking error path in [CheckRun](../../tools/github-checks-plugin/src/main/kotlin/com/zegreatrob/tools/checks/CheckRun.kt).
2. Under GitHub Actions, the plugin also emits the error through a channel the run's reader sees. Candidates are an `::error::` workflow annotation and a line in the job summary (`GITHUB_STEP_SUMMARY`). Choose during design. Each error should appear once per check run.
3. The build result is unchanged, with or without `GRADLE_CHECKS_WARNINGS_AS_ERRORS`.

## Constraints and acceptance evidence

- TestKit with the existing fake API: a rejected and a timed-out request under a simulated Actions environment produce the chosen annotation or summary entry exactly once, and the build still succeeds. Without the Actions environment, nothing extra is written.
- The output must never contain the token or response bodies. The existing secret checks in `ChecksTest` cover the log.
- Confirm on a real CI run that the annotation or summary renders. That needs a push to a branch, which RoB can approve when the slice is ready.

## Plan

1. Decide between an annotation, a summary entry or both, based on what a reader of a failed or green run actually sees. Then deliver the chosen channel with its TestKit check.
