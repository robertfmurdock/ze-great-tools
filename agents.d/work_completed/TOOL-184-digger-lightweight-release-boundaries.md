# TOOL-184 — Prevent silent credit errors at lightweight release tags

**Work card protocol: 6**

## Goal

Fix Digger’s lightweight release boundaries and offer annotated-only reporting in the same pass. This major, keep both tag types eligible by default. Preserve eligibility while correcting misattributed credits. RoB favors annotated-only by default in the next major, with an option to include lightweight tags. That switch requires separate authorization and is outside this card.

## Flow

1. An analyst runs `current-contribution-data` or `all-contribution-data` through the CLI or the corresponding Gradle task. Apply `tagRegex` and the tag-type setting together. Use `--annotated-tags-only` / `--no-annotated-tags-only` and `annotatedTagsOnly` in the target repository’s `.digger` or Gradle extension. Explicit CLI or extension values override file settings.
2. Omitted or false includes matching annotated and lightweight tags. True includes matching annotated tags only. Current and all use the same eligible boundaries. Use the target commit for credit ranges and retain the tag object ID for verification.
3. [TOOL-182](../work_completed/TOOL-182-digger-tag-freshness.md) verification stays opt-in. When enabled, apply the same eligibility rule independently to local and advertised refs before comparing inventories. Excluded tags cannot block a report. Eligible local-only, publisher-only or changed refs still block credit. Without verification, use only local evidence and make no publisher query.

## Constraints and acceptance evidence

- Publish lightweight v1 and annotated v2 on two commits with distinct authors and stories to a bare remote. Clone normally and confirm v1 traveled. At HEAD v2, omitted and false must give v2 only the second commit in both reports. All must also credit the first commit to v1. Compare with an annotated v1 at the identical commit. Assert exact rows, authors and stories with verification on and off.
- With annotated-only enabled, the lightweight v1 no longer divides history. Both reports credit both commits to v2. The annotated v1 control must still split them. Exercise a lightweight tag at HEAD and mixed tags whose names sort differently from history. Define deterministic ordering, including multiple tags on one commit. A lightweight tag has no tagger timestamp. Do not present a commit date as its creation date.
- Check local-only and publisher-only lightweight tags under both settings. An annotated tag present only on the publisher must still be detected in annotated-only mode. Cover the same name changing type across repositories and a reannotation at the same commit. Filter by type and name on both sides without losing tag object identity. Preserve one read-only publisher query per verified report.
- Exercise shared CLI and Gradle scenarios including explicit false overriding configured true, JSON failures without credits and Gradle failure before write or export. Document corrected attribution, option precedence and defaults. Leave Tagger’s release baseline policy unchanged.

## Defect escape

[GitAdapter](../../tools/git-adapter/src/commonMain/kotlin/com/zegreatrob/tools/adapter/git/GitAdapter.kt) reads the direct object ID for verification but uses `%(*objectname)` for the commit ID. That field is empty on a lightweight tag. [All reports](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/AllContributionCommits.kt) filter out the empty ID. [Current reports](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/CurrentContributionCommits.kt) can still resolve the tag by name. The original recovery scenario used annotated boundaries. Extend it with the published lightweight v1 control so agreement alone cannot pass the test.

## Outcome

Both tag types divide contributions by default. Annotated-only reporting is opt-in. Tagger and the next major's default are unchanged.

### Component map

1. CLI [CurrentContributionData](../../command-line-tools/digger-cli/src/commonMain/kotlin/com/zegreatrob/tools/digger/cli/CurrentContributionData.kt) and [AllContributionData](../../command-line-tools/digger-cli/src/commonMain/kotlin/com/zegreatrob/tools/digger/cli/AllContributionData.kt) pass nullable switches through [DiggerConfig](../../tools/digger-json/src/commonMain/kotlin/com/zegreatrob/tools/digger/json/DiggerConfig.kt) and [DiggerCoreFactory](../../command-line-tools/digger-cli/src/commonMain/kotlin/com/zegreatrob/tools/digger/cli/DiggerCoreFactory.kt). The [DiggerExtension](../../tools/digger-plugin/src/main/kotlin/com/zegreatrob/tools/digger/DiggerExtension.kt) property uses the file as its convention. Both honor explicit false. The [schema](../../schemas/digger.schema.json) and [guide](../../tools/digger-guide/src/commonMain/resources/help/digger-guide.md) describe the setting.
2. [DiggerCore](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/DiggerCore.kt) uses [GitAdapter](../../tools/git-adapter/src/commonMain/kotlin/com/zegreatrob/tools/adapter/git/GitAdapter.kt) to resolve release targets and optional tagger dates. Current reads commit IDs in pages until the previous boundary. All reuses its full log. Both follow Git date order from HEAD, so children precede parents. On one commit the newest annotation wins, then ascending ref name breaks ties. Name or tagger-date sorting alone lost the lightweight HEAD case.
3. [VerifiedTags](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/VerifiedTags.kt) applies one name and type predicate independently to local and advertised refs. The single publisher listing includes peeled entries to classify annotations. Only direct IDs participate in comparison, before collapsing aliases for credit.

### Test walkthrough

1. In [CurrentContributionTestSpec](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/CurrentContributionTestSpec.kt) and [AllContributionTestSpec](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/AllContributionTestSpec.kt), `clonedLightweightV1DividesCreditsUnlessAnnotatedOnlyEvenWithVerification` runs both adapters with omitted and explicit settings, opposite file values and verification off/on. [PublishedRelease](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/PublishedRelease.kt) checks v1 traveled in an ordinary clone and replaces it with an annotation at the same commit for the control.
2. Exact rows keep Ada and TOOL-1 out of Bob's v2 except when annotated-only excludes lightweight v1. The original all report combined both. `clonedLightweightHeadUsesFirstAliasAndExcludesPreviousRelease` checks current names the first alias, credits only Bob and omits the tagger date.
3. `onlyAnnotatedModeIgnoresLocalAndPublisherOnlyLightweightTags` checks both mismatches disappear only when excluded. In [CurrentContributionDataTest](../../command-line-tools/digger-cli/src/commonTest/kotlin/com/zegreatrob/tools/digger/cli/CurrentContributionDataTest.kt), `annotatedOnlyDetectsTypeChangesOnEitherSideBeforeReturningCredits` checks one query, both directions of type change, regex exclusions and no JSON data. `reannotatedAndLocalOnlyTagsFailAsJsonEvenAtSameCommit` guards object identity. In [ContributionFreshnessFunctionalTest](../../tools-tests/digger-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/digger/ContributionFreshnessFunctionalTest.kt), `extensionRequiresPublisherBeforeEitherTaskExportsCredits` checks failure leaves both files absent and the export untouched.

## Execution log

- 2026-12-20 — Reviewing TOOL-182 at 2e6c7368, used disposable local clones with `--require-fresh-tags`. Selected `5[.]15[.][01]` as the control, then `test-lightweight|5[.]15[.]1` with the lightweight tag pointing at the same commit as 5.15.0 (d48c5790). Both inventories agreed. All reported 9 commits for 5.15.1 with the annotated boundary and 1,653 with the lightweight one. The 10 pending commits were unchanged. An ordinary clone also fetched test-lightweight.
- 2026-12-20 — RoB questioned whether tags that stay local should affect contributions. That question is distinct from how Digger treats a lightweight tag published as a release. No eligibility rule chosen.
- 2026-12-20 — Repository example: lightweight 1.5.0 points to c958acc5, but npm metadata for git-digger and git-semver-tagger 1.5.0 records the revert 841ed20a. RoB recalled release repair. This discrepancy cannot establish who created the tag or whether other published lightweight tags represent releases.
- 2026-12-20 — RoB agreed to fix lightweight handling alongside the annotated-only option this pass. Keep both eligible by default this major. Tag type and publication are separate decisions. An ordinary clone fetched the lightweight tag in the reproduction.

- 2026-12-20 — Whole-change design and Testmints review retained the same-commit control and checked CLI success before reading reused output paths. Independent compatibility review (about 20 seconds, token count unavailable) changed current history reads to bounded pages for Node's process buffer and preserved the original untagged log path. IDEA found no formatting or inspection issues in the guide and READMEs. Gradle check covers schema consistency and Markdown links.
- Validation passed with a fresh Gradle daemon and file watching temporarily disabled in the generated Tagger TestKit home after sandbox errors in npm and FSEvents. The paired clone scenarios took about 4 seconds combined in TestKit and 2 seconds on JVM CLI. Reusing the clone keeps the control on identical commits.
