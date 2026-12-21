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

## Plan

1. Start with the [TOOL-200 sample](../work_completed/TOOL-200-cli-release-reuse.md#hosted-comparison) and up to ten subsequent completed Build runs. Separate main from update branches and probes. Use available job logs, summaries and scans to compare observed reuse within each group.
2. Record the diagnostic method, findings and limits in the [Actions playbook](../context/GITHUB_ACTIONS_PLAYBOOK.md). Leave cache policy and any new instrumentation to a separate decision.

## Execution log

- 2026-12-21 — All five TOOL-200 jobs restored Gradle state. [TOOL-203](../work_completed/TOOL-203-native-dependency-cache.md) saw 248 tasks from cache in both controls yet the warm native dependency job took 45s longer. This investigation covers the wider build.
