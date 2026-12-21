# TOOL-176 — Show CI owners how to catch a missing test shard

**Work card protocol: 6**

## Goal

A CI owner with a known matrix can tell which downloaded shard is missing before uploading misleading totals. [TOOL-162](../work_completed/TOOL-162-assess-dashboard-test-summary.md) lost a failure silently with one directory. The recipe is opt-in.

## Flow

Start with expected names from the CI plan, download into a fresh attempt-specific location and register each expected XML file separately through reports.from in the [plugin guide](../../tools-plugins/dashboard-test-summary/README.md). Show provider wiring for Gradle-produced files. Run check dashboardTestSummary --continue. If one path is absent, use the collector’s path to refetch that attempt and rerun before uploading. Keep directory registration for best-effort discovery.

## Constraints and acceptance evidence

- Exercise the guide in a disposable Gradle consumer. With A passing and B failing, check exact totals. Remove B, leave an old B in another attempt and verify the missing path and absent summary despite A. Restore B as skipped, check new attempt identity and totals. Contrast the existing directory fallback that still counts A.
- Explain that a present file can be stale, empty of cases or incomplete. The workflow owns the expected set and download provenance. No reader, schema or plugin default change. Preserve both paths on this major. Route any later break through [TOOL-156](../work/TOOL-156-january-major-removals.md) after a shipped and tested migration.

## Outcome

Added [required shards](../../tools-plugins/dashboard-test-summary/README.md#require-every-downloaded-shard) and custom producer wiring to the guide. Both registration modes remain available with unchanged defaults.

## Execution log

- Exercised the existing plugin via an included build in a disposable Kotlin DSL consumer with the base plugin. Documentation only. No production or test changes, no live artifact upload.
- RoB approved featuring the opt-in recipe in the guide during TOOL-176.

## Component map and verification

The CI plan supplies A and B independently of the downloads. The [plugin](../../tools-plugins/dashboard-test-summary/src/main/kotlin/com/zegreatrob/tools/dashboard/DashboardTestSummaryPlugin.kt) passes each registration to [CollectJUnitCounts](../../tools-plugins/dashboard-test-summary/src/main/kotlin/com/zegreatrob/tools/dashboard/DashboardTestSummaryTasks.kt#L34). Each path must yield XML. The summary task schedules cleanup of the previous JSON and relies on successful collection for fresh totals.

Ran `check dashboardTestSummary --continue` with simulated Actions run 42 and SHA `abc`. Counts below are passed / failed / skipped. Both successful attempts carried the expected run ID, attempt and SHA in schema v1.

| Registration | Inputs | Observation |
| --- | --- | --- |
| Separate files | Attempt 1, A passes and B fails | Total 2 (1 / 1 / 0) |
| Separate files | Attempt 2, A only, old B still under 1 | `collectDashboardProjectTestCounts` failed naming `downloaded-results/42/2/B.xml`. Previous JSON gone, no replacement |
| Directory | Same incomplete attempt 2 | Total 1 (1 / 0 / 0) |
| Separate files | Attempt 2, restored B as skipped | Total 2 (1 / 0 / 1) |

With a separate local custom runner, the output provider scheduled `customTest` before collection without an explicit dependency. The generated XML yielded one pass. Local `check` also worked with the Actions guard and no run variables.

Guide review confirmed the example matches the exercised paths and preserves directory discovery. IDEA formatting and inspections were clean. Gradle Markdown link verification passed after the archive move.
