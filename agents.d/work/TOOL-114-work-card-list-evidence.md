# TOOL-114 — Make Work Cards list tests distinguish failure causes

**Work card protocol: 5**

## Goal

Prove that invalid statuses fail for the intended reason and that successful field reports exit cleanly.

## Flow

Supply status through a CLI flag, .work-cards or Gradle task option. Inspect the command outcome and diagnostic. Core takes a typed enum, so it cannot receive an unknown string.

## Constraints and acceptance evidence

With both directories present, ignoring pending must fail the test. A missing directory or unrelated TestKit exception must also fail it. A correct field report with a nonzero exit must fail the CLI spec. Check both platforms and TestKit.

## Plan

1. Strengthen unknownStatusFails at the parsing boundaries. Exercise the settings key in the settings adapter and keep the distinct flag case.
2. Preserve exit status in field helpers. Remove redundant core numeric order coverage after confirming the shared spec still runs on JVM and Node. Run repository check.

## Execution log

- [TOOL-112](../work_completed/TOOL-112-review-work-cards.md) found unrelated errors can satisfy the current failure assertion.
