# TOOL-164 — Run Tagger Action with the intended policy and show the result

**Work card protocol: 6**

## Goal

Proposed by [TOOL-157](../work_completed/TOOL-157-assess-tagger.md). Let Action users inspect a tag safely, apply strict warnings and tell whether Tagger skipped the operation. RoB decides whether to offer repository inheritance for force-snapshot and later change its default. No approval implied.

## Flow

1. The [composite Action](../../action.yml) passes supported inputs to the selected npm CLI as explicit boolean values when overriding policy. Preserve existing omission behavior for file-backed settings. For example, send `--dry-run=true` when requested.
2. A downstream step still reads version and snapshot. Surface calculation warnings and reasons in the log, distinguish preview, skip and CLI success, and propagate failure diagnostics even under shell error handling. CLI success alone cannot certify remote delivery.
3. The [consumer](../../examples/github-actions-action/README.md) sets releaseBranch once in .tagger, builds the calculated version and verifies preview. Omitted force-snapshot still passes false.

## Constraints and acceptance evidence

- [TOOL-50](../work_completed/TOOL-50-create-github-action-wrapper.md) smoke coverage exercises explicit force only. Extend the Action exercise through the real npm parser and a disposable local origin. Bare flags currently fail before policy runs. Prove dry-run shows SHA and leaves both refs absent, detached opt-in reaches policy, and strict warnings fail with the actual diagnostic.
- A non-strict conflict returns zero with TAG_ERROR. Preserve the [warning contract](../work_completed/TOOL-61-fix-tagger-operation-failure-exit-code.md), expose the skip to downstream steps and prove no ref moved. Verify ordinary tag, snapshot, and build outputs with a following step. Test pinned supported CLI versions including preview text. Avoid shipping an Action that assumes unavailable npm changes.
- Default false currently overrides file true. Test unchanged defaults and explicit true/false alongside any opt-in inheritance with conflicting settings before considering deprecation. Record shipped migration, consumer results and obsolete fallback tests in [TOOL-156](../work/TOOL-156-january-major-removals.md) before any approved breaking change.

## Outcome

The Action reports calculated, preview, skipped or success through outcome. The CLI owns policy. No inheritance option or breaking change was approved or implemented.

## Execution log

- 2026-12-20 — The original smoke step forced a snapshot with an already explicit value. It missed bare switches. Running preview against npm 5.13.0 reproduced “option --dry-run requires a value”. Forwarding true explicitly restored preview. Preserved omission of file-backed switches and the force override.
- Zero-exit TAG_ERROR needs a separate result. The Action logs stdout even on failure, preserves nonzero status and recognizes plain preview text even with JSON requested. No new CLI release required.

## Closeout review

- [Action](../../action.yml) → npm → step outputs. [TaggerActionTest](../../command-line-tools/tagger-cli/src/jvmTest/kotlin/com/zegreatrob/tools/tagger/cli/TaggerActionTest.kt) runs the Bash step and resolves the declared input and output mappings with SnakeYAML in the existing JVM suite. A mock CLI would miss parser and output differences. Each case uses a fresh local origin on npm 5.12.0 and 5.13.0.
- Testmints review checked previewShowsHeadWithoutCreatingEitherTag against HEAD and both tag lists. ordinaryTagReachesOrigin and detachedOptInAllowsTagAtHead peel the remote tag. existingTagOnAnotherCommitSkipsWithoutMovingEitherRef and strictConflictFailsWithTagDiagnostic compare both original refs, diagnostics, exit and outputs.
- calculationLogsWarningsAndReasonsForForcedSnapshotWithoutUpstream checks FORCED and the upstream warning. strictCalculationFailsWithUpstreamDiagnostic rejects parser failures as evidence. defaultOverridesFileForceSnapshot and explicitFalseOverridesFileForceSnapshot require a stable version despite file true.
- [Build](../../.github/workflows/main.yml) consumes version, snapshot and outcome after the real composite step. Local tests cover the mappings and published parser, not hosted runner execution or remote delivery in a consumer repository. The [example](../../examples/github-actions-action/README.md) demonstrates the following build and preview checks. IDEA inspected both guides.
