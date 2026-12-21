# TOOL-183 — Cancel a reverted commit’s version signal without rewriting history

**Work card protocol: 6**

## Goal

Let a maintainer explicitly withdraw the release impact of an unreleased commit when reverting it on a shared branch. Preserve the Git history and Digger’s contribution credit. Tagger and Digger should agree on which explicit version signals remain when they examine the same commits under the same conventions.

## Flow

1. A maintainer reverts a breaking change before release. Today, marking the revert `[none]` cannot cancel the earlier `[major]`. A generated revert subject can even repeat the original token.
2. Proposed convention for discussion, with the original commit’s full object ID in a trailer:

   ```text
   [none] Revert the breaking change

   Tagger-Reverts: <original-commit-id>
   ```

3. Tagger’s `calculate-version` and Gradle `calculateVersion` resolve the explicit cancellation within the range since the release baseline, then choose the highest remaining increment. An ordinary revert without the agreed indication keeps existing behavior.
4. Digger’s current and all reports resolve the same relationship inside each contribution window, including when replaying a window after release. Only the version signal changes. Both commits still count toward credit. A later window cannot rewrite an earlier release.

## Constraints and acceptance evidence

- Start at annotated 1.2.3 with an independent minor change and a breaking change. A plain `[none]` revert still yields 2.0.0 today. With explicit cancellation, expect 1.3.0 and Digger `Minor`. Check versions under stable release conditions. Give the original and revert distinct authors and story IDs. Assert both remain alongside the minor change, with unchanged commit count, endpoints and ease.
- Keep a second unrelated major change to prove cancellation targets one commit. Exercise a generated subject quoting `[major]` so the copied token cannot silently reintroduce a cancelled bump. Define how an intentional marker on the revert itself contributes.
- Decide how to handle malformed, unknown, ambiguous, duplicate and out-of-window references, partial reverts and reverts of reverts. Prefer actionable failures for invalid explicit instructions. Never silently lower a bump on an unresolved reference. Test an already released target and replay the valid same-window case through Digger all after tagging.
- Check the case with no remaining bump under both Tagger `implicitPatch` settings. Distinguish Tagger’s fallback from Digger’s reported signal. Preserve existing behavior without the convention, including custom version patterns and subject versus full-message matching.
- Exercise CLI and Gradle through shared scenarios. Document how to use and diagnose the convention, what happens with older tool versions and what an explicit declaration can establish without inspecting the reverted diff.

## Plan

1. Settle the indication and scope with RoB. Compare a dedicated trailer with Git’s generated revert text, including false positives in quoted messages. Decide the reference rules and whether to support reverting a cancellation. The example is a proposal.
2. Trace the range-level rule through [Tagger’s increment selection](../../tools/tagger-core/src/commonMain/kotlin/com/zegreatrob/tools/tagger/core/ChangeType.kt) and [Digger’s contribution aggregation](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/Contribution.kt). Keep one owner for cancellation. The shared [commit classifier](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/CommitSubjectClassifier.kt) sees only one message at a time.
3. Deliver the agreed behavior, migration guidance and adapter evidence together. Confirm release impact before implementation.

## Execution log

- 2026-12-20 — During [TOOL-182](../work_completed/TOOL-182-digger-tag-freshness.md), restoring the old behavior in the working tree left Tagger calculating 6.0.0-SNAPSHOT until the unpushed major commit was replaced. This was not a committed revert experiment. RoB proposed explicit cancellation for reverts and raised Digger parity. [TOOL-80](../work_completed/TOOL-80-commit-classification-parity.md) shared classification, but both tools still aggregate independently.
