# TOOL-176 — Show CI owners how to catch a missing test shard

**Work card protocol: 6**

## Goal

A CI owner with a known matrix can tell which downloaded shard is missing before uploading misleading totals. [TOOL-162](../work_completed/TOOL-162-assess-dashboard-test-summary.md) lost a failure silently with one directory. RoB decides whether to feature this recipe in the guide.

## Flow

Start with expected names from the CI plan, download into a fresh attempt-specific location and register each expected XML file separately through reports.from in the [plugin guide](../../tools-plugins/dashboard-test-summary/README.md). Show provider wiring for Gradle-produced files. Run check dashboardTestSummary --continue. If one path is absent, use the collector’s path to refetch that attempt and rerun before uploading. Keep directory registration for best-effort discovery.

## Constraints and acceptance evidence

- Exercise the guide in a disposable Gradle consumer. With A passing and B failing, check exact totals. Remove B, leave an old B in another attempt and verify the missing path and absent summary despite A. Restore B as skipped, check new attempt identity and totals. Contrast the existing directory fallback that still counts A.
- Explain that a present file can be stale, empty of cases or incomplete. The workflow owns the expected set and download provenance. No reader, schema or plugin default change. Preserve both paths on this major. Route any later break through [TOOL-156](TOOL-156-january-major-removals.md) after a shipped and tested migration.

## Plan

1. Verify the existing reports API with both layouts, then publish the bounded example and recovery instructions together.
