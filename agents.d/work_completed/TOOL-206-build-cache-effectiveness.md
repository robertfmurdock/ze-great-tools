# TOOL-206 — Identify which Gradle cache misses cost Build time

**Work card protocol: 7**

## Goal

Help maintainers decide where improving cache reuse would shorten feedback on pushes. Which expensive tasks or downloads recur despite a Gradle home restore, and how much of the observed variation can the available evidence explain?

## Flow

[Build](../../.github/workflows/main.yml) restores Gradle state, runs comparisons and any stable preparation, then runs monitored checkRelease and release in the same checkout. Only main can save Gradle state. Track what each invocation inherits and what work remains for the next one.

## Constraints and acceptance evidence

- Separate Actions restore key, bytes and restore/save time from Gradle FROM-CACHE, UP-TO-DATE and executed tasks. Distinguish downloads, work already done in this checkout and tasks that cannot use the build cache. Mark missing evidence unknown.
- Compare like release paths and runner toolchains. Report sample sizes, spread, source and version changes, monitored check time and whole-job time excluding queueing. Look for similar cache outcomes with different elapsed times as a control. Parallel task durations cannot simply be added.
- Identify recurring costs by task path or download with supporting logs and a way to validate any proposed improvement. Report when evidence cannot support a ranking. Preserve trusted writers and verification coverage. Use existing evidence only.

## Outcome

The [Actions playbook](../context/GITHUB_ACTIONS_PLAYBOOK.md#diagnosing-build-cache-reuse) identifies recurring CLI native work, downloads and changes in task reuse. The sample cannot rank cache improvements by time saved. Cache policy and instrumentation remain open.

## Execution log

- 2026-12-21 — All five TOOL-200 jobs restored Gradle state. [TOOL-203](../work_completed/TOOL-203-native-dependency-cache.md) saw 248 tasks from cache in both controls yet the warm native dependency job took 45s longer. This investigation covers the wider build.
- 2026-12-21 — Extended the [TOOL-200 sample](TOOL-200-cli-release-reuse.md#hosted-comparison) through #1598. #1599 was in progress at sampling. Checked job timestamps, post-action summaries and Gradle logs. Scan activation prevented task timing analysis.

## Component map and evidence walkthrough

- **Push feedback → reuse question.** The workflow shares a checkout across comparisons, optional preparation, check and release. The playbook separates restored archives from task reuse and compares each preparation order separately.
- **Evidence → measurement.** Follow the linked jobs from Setup Gradle through the actionable summaries to Post Setup Gradle. #1596 and #1598 show 182 up-to-date in both checks and 144 fewer hits in the latter. Check grew 291s while combined setup and post shrank 6s.
- **Finding → limits.** The [probe](TOOL-203-native-dependency-cache.md) controls revision and Gradle restore. Matching cold and warm task outcomes still left a 41s check difference. Reviewed the playbook against the logs and workflow, including transfer totals and task labels. No changes to tests, build or workflow.
