# TOOL-164 — Run Tagger Action with the intended policy and show the result

**Work card protocol: 6**

## Goal

Proposed by [TOOL-157](../work_completed/TOOL-157-assess-tagger.md). Let Action users inspect a tag safely, apply strict warnings and tell whether Tagger skipped the operation. RoB decides whether to offer repository inheritance for force-snapshot and later change its default. No approval implied.

## Flow

1. The [composite Action](../../action.yml) passes supported inputs to the selected npm CLI as explicit boolean values when overriding policy. Preserve existing omission behavior for file-backed settings. For example, send `--dry-run=true` when requested.
2. A downstream step still reads version and snapshot. Surface calculation warnings and reasons in the log, distinguish preview, skip and CLI success, and propagate failure diagnostics even under shell error handling. CLI success alone cannot certify remote delivery.
3. If approved, callers opt into inheriting forceSnapshot by omitting the CLI override through an explicit Action choice. Document setting releaseBranch once in the file and choosing strict warnings for automation.

## Constraints and acceptance evidence

- [TOOL-50](../work_completed/TOOL-50-create-github-action-wrapper.md) smoke coverage exercises explicit force only. Extend the Action exercise through the real npm parser and a disposable local origin. Bare flags currently fail before policy runs. Prove dry-run shows SHA and leaves both refs absent, detached opt-in reaches policy, and strict warnings fail with the actual diagnostic.
- A non-strict conflict returns zero with TAG_ERROR. Preserve the [warning contract](../work_completed/TOOL-61-fix-tagger-operation-failure-exit-code.md), expose the skip to downstream steps and prove no ref moved. Verify ordinary tag, snapshot, and build outputs with a following step. Test pinned supported CLI versions including preview text. Avoid shipping an Action that assumes unavailable npm changes.
- Default false currently overrides file true. Test unchanged defaults and explicit true/false alongside any opt-in inheritance with conflicting settings before considering deprecation. Record shipped migration, consumer results and obsolete fallback tests in [TOOL-156](TOOL-156-january-major-removals.md) before any approved breaking change.

## Plan

1. Repair boolean forwarding and exercise real preview and strictness in the existing workflow.
2. Expose warnings and operation outcome, with consuming example and compatibility checks.
3. If chosen, ship and verify opt-in inheritance on the current major. Keep the old default through that major.
