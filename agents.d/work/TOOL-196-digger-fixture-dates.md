# TOOL-196 — Replace fixed waits in Digger contribution fixtures

**Work card protocol: 7**

## Goal

If RoB chooses to replace the waits, let contributors run both shared reports without 18.6 seconds of scheduled delay per pass while retaining sensitivity to incorrect release membership and dates. [TOOL-189](../work_completed/TOOL-189-digger-history-waits.md) records the evidence and wait inventory.

## Flow

The shared All and Current specs create real Git histories. Use per-write GitAdapter environments where dates matter. Keep the branch structure and tag targets visible in each scenario. CLI and plugin reports must still agree with the expected commit IDs, dates, counts and authors.

## Constraints and acceptance evidence

Keep reported tag dates distinct from target commit dates. Keep first and last commit dates distinct in the All regex and Current long branch cases. Control competing commit times where firstCommit depends on traversal. Exercise the affected shared cases across supported adapters. Check that moving release1-5 to “third” fails the newest window and substituting commit time for tag time fails the tagged HEAD check. Restore both before validation. Compare fresh case times without timing assertions.

## Plan

1. Confirm scope with RoB. Start with the trunk and tagged HEAD cases to demonstrate membership and date sensitivity.
2. Apply the same approach to the remaining cases, including filtered tags and repeated merges.

## Execution log

2026-12-21 — Fixture adoption remains open after TOOL-189.
