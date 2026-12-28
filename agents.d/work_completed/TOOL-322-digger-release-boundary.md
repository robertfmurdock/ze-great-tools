# TOOL-322 — Show which previous release Digger used for a contribution

**Work card protocol: 8**

## Goal

Let an agent verify which release Digger excluded when answering “What would the contribution be if we merged and released now?” Include the previous release boundary by default in both current and historical reports. Preserve current-major compatibility and coordinate any breaking rollout with [TOOL-156](../work/TOOL-156-january-major-removals.md).

## Flow

1. With the prospective merge already checked out, run `digger current-contribution-data . --format=json` or `currentContributionData`. The answer describes that checkout, including unreleased target-branch work. A different final merge strategy or message can change the result.
2. Carry the actual excluded tag name and resolved commit ID from [current selection](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/DiggerCore.kt) or [historical selection](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/AllContributionCommits.kt) to the caller. Today `firstCommit` is included and `tagName` labels the upper release when present. Neither identifies the exclusion.
3. Compare the reported boundary with the intended release before quoting credits or stories. Preserve shallow-history warnings and publisher verification. No merge creation, arbitrary ranges or new release selection policy.

## Constraints and acceptance evidence

- Ordinary current and all-history requests expose `previousTagName` and `previousTagCommit` together whenever Digger selected a previous release. Require no extra flag. Document how reports represent no previous release and how readers handle older JSON without these fields.
- For a merge with pending target work, verify the excluded commit against Git and show why the first included commit is insufficient. Cover HEAD at a release, aliases, no prior release and matching tags on different parents. Report the actual selection even when surprising. Never infer it from a parent or adjacent output row.
- Verify equivalent evidence on JVM, Node and Gradle for current and historical reports. Keep membership, credits and version signals unchanged. Check old JSON, supported Kotlin callers and round trips. Avoid extra Git calls for information already selected.

## Outcome

[Current and historical summaries](../../docs/cli-json-schemas.md#contribution-fields) include both fields when there is an excluded release. Older JSON without those fields still parses. Kotlin version overloads retain the original constructor and copy methods. Comparing JVM signatures before and after found no removed public signatures. Old compiled JS clients were not separately exercised.

**Independent review** — The discovery agent reviewed cross-version linkage, selection, projections and Gradle wiring. It identified an older plugin constructor call. See [TOOL-318](TOOL-318-digger-commit-evidence.md) for the fix. The compatibility fix and help clarification followed the review. The risk is using the parent of the oldest included commit on a merge. The branch in the current-report example starts before release2, so its first commit’s parent would name the wrong release.

## Component map

The [core](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/DiggerCore.kt) retains the actual previous tag it passes to Git. [All windows](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/AllContributionCommits.kt) carry that tag alongside the selected commits. The [model](../../tools/digger-model/src/commonMain/kotlin/com/zegreatrob/tools/digger/model/Contribution.kt) and [JSON codec](../../tools/digger-json/src/commonMain/kotlin/com/zegreatrob/tools/digger/json/ContributionDataJson.kt) expose the name and resolved ID together.

## Test walkthrough

- [willIncludeBranchCommitsThatPredateThePreviousMainRelease](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/CurrentContributionTestSpec.kt) returned null instead of release2 before the change. Now the CLI and Gradle report the excluded tag and commit separately from the older first included commit.
- [willExcludeTheTaggedBranchCommitFromTheNewestMergeWindow](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/AllContributionTestSpec.kt) checks both boundaries across three windows, including a tagged side branch and an oldest release without a predecessor. The existing alias case retains the canonical head name.
- [readingAnOldSummaryDoesNotInventAReleaseOrCommitList](../../tools-tests/digger-json-test/src/commonTest/kotlin/com/zegreatrob/tools/digger/json/ContributionParserTest.kt) reads a literal legacy payload and writes the same fields. The list round trip covers mixed evidence.

## Execution log

- 2026-12-28 — RoB asked for release boundary visibility and left the JSON default open. [Local report sizes](../digger-dogfooding.md#release-boundary-verification) suggest the absolute cost differs considerably between a single answer and a full history.
- 2026-12-28 — After reviewing the estimated JSON growth, RoB chose to include the boundary by default in both reports.
- 2026-12-28 — Kept the existing merge fixtures and their Git calls. Both report paths already knew the excluded tag.
