# TOOL-192 — Assess which tags Tagger publishes for a verified version

**Work card protocol: 6**

## Goal

Determine whether a successful provenance check gives callers enough information about which refs and destination a tag operation can change. RoB owns any change to push scope or compatibility.

## Flow

[Preview](../../command-line-tools/tagger-cli/src/commonMain/kotlin/com/zegreatrob/tools/tagger/cli/Tag.kt) names one tag and origin. [TaggerCore](../../tools/tagger-core/src/commonMain/kotlin/com/zegreatrob/tools/tagger/core/Tag.kt) verifies the requested pair and creates an annotated tag. [GitAdapter.pushTags](../../tools/git-adapter/src/commonMain/kotlin/com/zegreatrob/tools/adapter/git/GitAdapter.kt) runs git push --tags without specifying a remote. Compare what preview describes with what actually reaches each receiver.

## Constraints and acceptance evidence

Use disposable local bare remotes only. Compare a clean checkout with one holding an unrelated unpublished tag on another commit. Repeat with a different configured push destination. Record all refs before and after, peeled commits, preview and actual status. Preserve the no-write result for a mismatched record. Distinguish the separately documented same-commit retry behavior.

## Plan

1. Trace the current shared success test and reproduce both ref inventories locally.
2. Report any extra writes and whether existing caller guidance or compatibility commitments cover them.

## Execution log

2026-12-21 — [TOOL-164](../work_completed/TOOL-164-tagger-action-policy.md) checked the requested remote tag and [TOOL-165](../work_completed/TOOL-165-tagger-revision.md) checked the calculated pair. Neither establishes exclusivity. The broad push predates those changes. No unintended external publication was observed.
