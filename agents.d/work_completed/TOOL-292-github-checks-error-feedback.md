# TOOL-292 — Show GitHub Checks reporting errors where the build's reader looks

**Work card protocol: 8**

## Goal

When the GitHub Checks plugin cannot reach GitHub, the reader of a GitHub Actions run should still see that the check is missing or stale and why, without searching the Gradle log. [TOOL-291](TOOL-291-warnings-as-errors.md) made those failures non-blocking errors that never fail the build. This card surfaces them through another GitHub feedback channel when one is available, and keeps them non-blocking.

Compatibility: no major change. Outside GitHub Actions, or when the feedback channel is unavailable, behavior stays as TOOL-291 left it.

## Flow

1. A failed exchange with GitHub (rejection, timeout or network failure) reaches the plugin's non-blocking error path in [CheckRun](../../tools/github-checks-plugin/src/main/kotlin/com/zegreatrob/tools/checks/CheckRun.kt).
2. [ChecksService](../../tools/github-checks-plugin/src/main/kotlin/com/zegreatrob/tools/checks/GitHubChecksPlugin.kt) logs each error and passes the same sanitized diagnostic to ChecksSummary. Under GitHub Actions, it appends each distinct message once per check run to the current step's `GITHUB_STEP_SUMMARY` file. If that file is unavailable, the log still carries the error.
3. The build result is unchanged, with or without `GRADLE_CHECKS_WARNINGS_AS_ERRORS`.

## Constraints and acceptance evidence

- TestKit with the existing fake API: a rejected and a timed-out request under a simulated Actions environment produce the chosen annotation or summary entry exactly once, and the build still succeeds. Without the Actions environment, nothing extra is written.
- The output must never contain the token or response bodies. The existing secret checks in `ChecksTest` cover the log.
- Confirm on a real CI run that the annotation or summary renders. RoB authorized verification branch pushes on 2026-12-26.

## Execution log

- 2026-12-25 — Chose the [job summary](https://docs.github.com/en/actions/reference/workflows-and-actions/workflow-commands#adding-a-job-summary) so readers see a reporting problem on the run page without an error annotation suggesting the build failed. No workflow changes. [ChecksTest](../../tools/github-checks-plugin/src/test/kotlin/com/zegreatrob/tools/checks/ChecksTest.kt) exercises HTTP 403 with strict warnings, a held response through the real client timeout, and separate step files on configuration cache reuse. The strict case originally left the previous report untouched. Removing the Actions guard wrote to an unrelated file outside Actions. Direct tests caught a duplicate entry and a write failure escaping when the destination was a directory. TestKit proves the file contents and build outcomes. Hosted rendering still needed a separate check at this point.
- **Independent review** — The coordinator traced the fixed diagnostics in CheckRun through the service and read the strict, timeout, deduplication, unavailable-file and cache-reuse assertions. Kept the explicit entry count for a clearer duplicate failure. The added direct cases took 0.002 s each. The existing real timeout took 2.093 s versus 2.290 s before and checks the client deadline without another build.
- 2026-12-26 — [5.26.0 Build](https://github.com/robertfmurdock/ze-great-tools/actions/runs/51897961887/job/160454465782) reported a live Gradle check through 1,449 finished tasks and successful completion. No rejection, timeout or request failure appeared in its log. This verifies ordinary reporting only.
- 2026-12-26 — Branch-only commit `388ad978` on `verify/tool-292-readonly` restricts Checks to read and runs Gradle help without publication. Full local check passed. GitHub rejected the branch update because the CLI OAuth grant lacks workflow scope. SSH authentication was unavailable. Nothing was pushed. Do not merge the verification workflow into main. The ordinary workflow can publish snapshots and is unsuitable for this check.
- 2026-12-26 — After RoB refreshed the workflow grant, pushed `388ad978` to `verify/tool-292-readonly`. [Hosted job](https://github.com/robertfmurdock/ze-great-tools/actions/runs/51965660818/job/160668713756) succeeded with read-only Checks and strict warnings. The log showed exactly one `GitHub Checks stopped (HTTP 403). Check checks:write and rate limits before retrying.` with no response body or token in the diagnostic. The signed-out page omitted job summaries and the browser host was unavailable. Keep the workflow off main.

## Outcome

- 2026-12-26 — RoB supplied a screenshot of [run 51965660818](https://github.com/robertfmurdock/ze-great-tools/actions/runs/51965660818) for `388ad97`. The run and `verify` job succeeded. The rendered `verify summary` contained exactly one bullet with the HTTP 403 diagnostic and retry advice above. No token or response body appeared. This completes the hosted check.
- **Independent review** — A read-only reviewer checked CheckRun, ChecksSummary, the strict-mode, timeout and deduplication tests and the isolated workflow. No issues or implementation changes. About 20 seconds, token count unavailable. Review did not include the rendered summary.
