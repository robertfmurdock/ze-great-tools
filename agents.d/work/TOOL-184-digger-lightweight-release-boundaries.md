# TOOL-184 — Prevent silent credit errors at lightweight release tags

**Work card protocol: 6**

## Goal

Keep Digger from silently crediting earlier work to a later release when a matching lightweight tag exists in both the checkout and the publisher. Establish how to distinguish a release boundary from a private bookmark. RoB owns the eligibility decision.

## Flow

1. An analyst selects release names with `tagRegex` and runs `current-contribution-data` or `all-contribution-data` through the CLI or the corresponding Gradle task. Optional verification checks matching refs against the trusted publisher.
2. Decide which matching tags divide the report. A lightweight tag points directly to an object. An annotated tag adds its own object, message, tagger and timestamp. Either can be local or published. A developer might mark a temporary checkpoint with `git tag checkpoint`. A release script can also publish a lightweight `v1` with `git push origin v1`. Neither the tag type nor publication alone proves release intent.
3. Apply the agreed rule consistently to current and all. If a selected release cannot serve as a boundary, make that visible before returning misleading credits. Keep verification opt-in.

## Constraints and acceptance evidence

- Reproduce with two commits by distinct authors for distinct stories. Publish lightweight v1 and annotated v2 to a bare remote, clone normally and verify that v1 traveled. Compare with an annotated v1 at the identical commit. At HEAD v2, Git range `v1..v2` contains only the second commit. Exercise both reports with and without verification. If supported, assert exact rows, authors and stories. If unsupported, assert actionable failure instead of a silently widened v2.
- Exercise a lightweight tag at HEAD and a mix of lightweight and annotated tags where name order differs from history order. Define ordering and what to report for a missing tag timestamp. A commit date cannot establish when a lightweight tag was created.
- Separate publication from type. Compare matching local-only tags of both kinds, a missing published tag and an excluded bookmark. [TOOL-182](../work_completed/TOOL-182-digger-tag-freshness.md) rejects matching local-only refs during verification. Decide whether that should remain an error or whether to exclude them. A local report cannot infer publication from the ref alone. Preserve local operation without verification.
- Verify the chosen behavior through shared CLI and Gradle scenarios, including JSON and export behavior on failure. Check compatibility with existing repositories and document the policy. Keep Tagger’s release baseline policy outside this change.

## Defect escape

[GitAdapter](../../tools/git-adapter/src/commonMain/kotlin/com/zegreatrob/tools/adapter/git/GitAdapter.kt) reads the direct object ID for verification but uses `%(*objectname)` for the commit ID. That field is empty on a lightweight tag. [All reports](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/AllContributionCommits.kt) filter out the empty ID. [Current reports](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/CurrentContributionCommits.kt) can still resolve the tag by name. The original recovery scenario used annotated boundaries. Extend it with the published lightweight v1 control so agreement alone cannot pass the test.

## Plan

1. Compare concrete release and bookmark workflows, including this repository’s lightweight `1.5.0`. Check for independent release evidence before inferring intent from the name. Present the tradeoffs of supporting published lightweight boundaries versus explicitly rejecting unsupported ones. Resolve eligibility and local-only handling with RoB.
2. Reproduce the selected policy in shared report scenarios, then implement one boundary selection rule for both reports. Retain the distinction between the object verified and the commit delimiting the range. Assess release impact before changing defaults.

## Execution log

- 2026-12-20 — Reviewing TOOL-182 at 2e6c7368, used disposable local clones with `--require-fresh-tags`. Selected `5[.]15[.][01]` as the control, then `test-lightweight|5[.]15[.]1` with the lightweight tag pointing at the same commit as 5.15.0 (d48c5790). Both inventories agreed. All reported 9 commits for 5.15.1 with the annotated boundary and 1,653 with the lightweight one. The 10 pending commits were unchanged. An ordinary clone also fetched test-lightweight.
- 2026-12-20 — RoB questioned whether tags that stay local should affect contributions. That question is distinct from how Digger treats a lightweight tag published as a release. No eligibility rule chosen.
