# TOOL-65 — Dashboard Test Summary Context

**Work card protocol: 4**

## Goal

Generate the dashboard test summary from a plain Gradle invocation locally and in GitHub Actions. Preserve the report path and totals, and bind CI reports to the current workflow run.

## Flow and component map

1. Run `./gradlew dashboardTestSummary` locally. The [Build workflow](../../.github/workflows/main.yml#L74) runs the same task with `check` and uploads `build/dashboard/test-summary.json` as `ci-evidence`.
2. The [project plugin](../../tools-plugins/dashboard-test-summary/src/main/kotlin/com/zegreatrob/tools/dashboard/DashboardTestSummaryPlugin.kt#L79) maps the GitHub environment variables to task inputs and passes local and included-build counts into the summary task. The existing [collection and merge tasks](../../tools-plugins/dashboard-test-summary/src/main/kotlin/com/zegreatrob/tools/dashboard/DashboardTestSummaryTasks.kt#L21) aggregate the JUnit counts.
3. [WriteDashboardTestSummary](../../tools-plugins/dashboard-test-summary/src/main/kotlin/com/zegreatrob/tools/dashboard/DashboardTestSummaryTasks.kt#L61) writes schema version 1 and the totals. When `GITHUB_ACTIONS` is true, it validates and adds `GITHUB_RUN_ID`, `GITHUB_RUN_ATTEMPT`, and `GITHUB_SHA`. The dashboard consumer uses those fields to match the uploaded artifact to the run.

## Outcome and acceptance evidence

Delivered in `e1e2c7070d9cfb0c306c9b5843571dc3cd73817e`. The repository-wide check and focused dashboard plugin tests passed at closeout. With all four GitHub variables unset, the repository task reported 1,053 passing tests and omitted run identity. With simulated GitHub Actions variables, it reported identical totals and included the supplied run ID, attempt, and checkout SHA. Closeout verified the workflow's task and artifact wiring by inspection.

### Test walkthrough

- [Writes counts without workflow identity outside GitHub Actions](../../tools-plugins/dashboard-test-summary/src/test/kotlin/com/zegreatrob/tools/dashboard/DashboardTestSummaryTest.kt#L36) runs the public task with all four GitHub variables unset and compares the complete JSON, including schema version and totals from five testcase outcomes.
- [Writes workflow identity and aggregated testcase outcomes](../../tools-plugins/dashboard-test-summary/src/test/kotlin/com/zegreatrob/tools/dashboard/DashboardTestSummaryTest.kt#L22) runs the same task with explicit GitHub environment values and compares the complete JSON, including the numeric run ID, numeric attempt, and SHA.
- [A failing included test contributes its XML while the build fails](../../tools-plugins/dashboard-test-summary/src/test/kotlin/com/zegreatrob/tools/dashboard/DashboardTestSummaryTest.kt#L67) verifies the failed test task and summary counts. [A producer crash leaves no summary from an earlier attempt](../../tools-plugins/dashboard-test-summary/src/test/kotlin/com/zegreatrob/tools/dashboard/DashboardTestSummaryTest.kt#L78) verifies that a crash leaves no stale report to upload.

## Execution Log

- Read `AGENTS.md` and the task-gated work-card, code-style, testing, and GitHub Actions guidance.
- Current implementation requires positive run ID, positive attempt, and nonblank SHA; it resolves Gradle properties before GitHub environment variables. The workflow invokes the task without passing those properties.
- Consumer search in this repository found no report parser or schema definition; the dashboard consumer appears external and needs inspection before a schema change.
- The dashboard consumer requires `schemaVersion: 1`, positive `runId`/`runAttempt`, and nonblank `headSha` to bind an uploaded artifact to the exact workflow run. Its artifact reader only handles GitHub Actions artifacts. Locally, the report can omit those GitHub-only fields and still provide inspectable counts; do not upload that local form.
- This repository's workflow is triggered by pushes and manual dispatch, checks out the run commit, and already exposes `GITHUB_ACTIONS`, `GITHUB_RUN_ID`, `GITHUB_RUN_ATTEMPT`, and `GITHUB_SHA`. No workflow YAML changes or Gradle property overrides are needed.
- `$testmints` is not installed in the current environment; the existing test file uses TestMints setup/exercise/verify directly.
- Implementation detects `GITHUB_ACTIONS`; in Actions it validates and writes the three environment-provided identity fields. Outside Actions it writes the schema version and test totals without fake identity fields. Removed Gradle-property overrides so they cannot replace the actual workflow context.
- Added coverage proving local mode succeeds without inherited GitHub variables while the existing Actions fixture verifies automatic ID/attempt/SHA inclusion. Updated README; no workflow change was necessary.
- `:tools-plugins:dashboard-test-summary:test` passed in an isolated checkout. `formatKotlin` passed. Repository-wide `check` ran but failed in unrelated `:tools-tests:digger-plugin-test:functionalTest` because a nested TestKit build could not access its Kotlin cache output (`dirty-sources.txt` missing) in the isolated temporary checkout.
- The closeout review found that the local TestKit fixture set `GITHUB_ACTIONS=false`, masking a regression in the absent-variable default. The fixture now leaves it unset. The review confirmed the production behavior and existing artifact contract.
