# TOOL-184 — Prevent silent credit errors at lightweight release tags

**Work card protocol: 6**

## Goal

Fix Digger’s lightweight release boundaries and offer annotated-only reporting in the same pass. This major, keep both tag types eligible by default. Preserve eligibility while correcting misattributed credits. RoB favors annotated-only by default in the next major, with an option to include lightweight tags. That switch requires separate authorization and is outside this card.

## Flow

1. An analyst runs `current-contribution-data` or `all-contribution-data` through the CLI or the corresponding Gradle task. Apply `tagRegex` and the tag-type setting together. Proposed spelling: `--annotated-tags-only` / `--no-annotated-tags-only` and `annotatedTagsOnly` in the target repository’s `.digger` or Gradle extension. Explicit CLI or extension values override file settings.
2. Omitted or false includes matching annotated and lightweight tags. True includes matching annotated tags only. Current and all use the same eligible boundaries. Use the target commit for credit ranges and retain the tag object ID for verification.
3. [TOOL-182](../work_completed/TOOL-182-digger-tag-freshness.md) verification stays opt-in. When enabled, apply the same eligibility rule independently to local and advertised refs before comparing inventories. Excluded tags cannot block a report. Eligible local-only, publisher-only or changed refs still block credit. Without verification, use only local evidence and make no publisher query.

## Constraints and acceptance evidence

- Publish lightweight v1 and annotated v2 on two commits with distinct authors and stories to a bare remote. Clone normally and confirm v1 traveled. At HEAD v2, omitted and false must give v2 only the second commit in both reports. All must also credit the first commit to v1. Compare with an annotated v1 at the identical commit. Assert exact rows, authors and stories with verification on and off.
- With annotated-only enabled, the lightweight v1 no longer divides history. Both reports credit both commits to v2. The annotated v1 control must still split them. Exercise a lightweight tag at HEAD and mixed tags whose names sort differently from history. Define deterministic ordering, including multiple tags on one commit. A lightweight tag has no tagger timestamp. Do not present a commit date as its creation date.
- Check local-only and publisher-only lightweight tags under both settings. An annotated tag present only on the publisher must still be detected in annotated-only mode. Cover the same name changing type across repositories and a reannotation at the same commit. Filter by type and name on both sides without losing tag object identity. Preserve one read-only publisher query per verified report.
- Exercise shared CLI and Gradle scenarios including explicit false overriding configured true, JSON failures without credits and Gradle failure before write or export. Document corrected attribution, option precedence and defaults. Leave Tagger’s release baseline policy unchanged.

## Defect escape

[GitAdapter](../../tools/git-adapter/src/commonMain/kotlin/com/zegreatrob/tools/adapter/git/GitAdapter.kt) reads the direct object ID for verification but uses `%(*objectname)` for the commit ID. That field is empty on a lightweight tag. [All reports](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/AllContributionCommits.kt) filter out the empty ID. [Current reports](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/CurrentContributionCommits.kt) can still resolve the tag by name. The original recovery scenario used annotated boundaries. Extend it with the published lightweight v1 control so agreement alone cannot pass the test.

## Plan

1. Reproduce the mixed-tag credit error in the shared current and all scenarios. Resolve ordering and timestamp representation against existing annotated-only histories. Inspect how to classify publisher-only tags. The current `git ls-remote --tags --refs` omits the peeled entries that distinguish annotated tags in a normal `--tags` listing.
2. Deliver the lightweight correction and annotated-only option together across both reports, optional verification, CLI, Gradle, settings schema and guidance. Close this card when that pass is verified. Do not wait for or trigger a major release.

## Execution log

- 2026-12-20 — Reviewing TOOL-182 at 2e6c7368, used disposable local clones with `--require-fresh-tags`. Selected `5[.]15[.][01]` as the control, then `test-lightweight|5[.]15[.]1` with the lightweight tag pointing at the same commit as 5.15.0 (d48c5790). Both inventories agreed. All reported 9 commits for 5.15.1 with the annotated boundary and 1,653 with the lightweight one. The 10 pending commits were unchanged. An ordinary clone also fetched test-lightweight.
- 2026-12-20 — RoB questioned whether tags that stay local should affect contributions. That question is distinct from how Digger treats a lightweight tag published as a release. No eligibility rule chosen.
- 2026-12-20 — Repository example: lightweight 1.5.0 points to c958acc5, but npm metadata for git-digger and git-semver-tagger 1.5.0 records the revert 841ed20a. RoB recalled release repair. This discrepancy cannot establish who created the tag or whether other published lightweight tags represent releases.
- 2026-12-20 — RoB agreed to fix lightweight handling alongside the annotated-only option this pass. Keep both eligible by default this major. Tag type and publication are separate decisions. An ordinary clone fetched the lightweight tag in the reproduction.
