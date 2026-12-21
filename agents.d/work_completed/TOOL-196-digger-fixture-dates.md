# TOOL-196 — Replace fixed waits in Digger contribution fixtures

**Work card protocol: 7**

## Goal

Let contributors run both shared reports without 18.6 seconds of scheduled delay per pass while retaining sensitivity to incorrect release membership and dates. [TOOL-189](TOOL-189-digger-history-waits.md) records the evidence and wait inventory.

## Flow

The CLI and Gradle plugin run the shared [All](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/AllContributionTestSpec.kt) and [Current](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/CurrentContributionTestSpec.kt) specs against real repositories. Each scenario keeps its branch operations and tag targets visible. [GitWriteClock](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/GitWriteClock.kt) starts at the root commit date and advances one second per commit, merge commit or annotated tag. Each GitAdapter receives author and committer dates for one write. This orders competing commits and separates tagger time from target commit time. The specs compare parsed reports with refs read from Git.

## Outcome

Removed all 17 waits (18.6 scheduled seconds per pass). The [worked example](../context/TESTING.md#worked-example--git-release-boundaries) now follows the fixture. No production changes.

## Execution log

2026-12-21 — Fixture adoption remains open after TOOL-189.

2026-12-21 — RoB confirmed both reports and all cases. Both fault checks below failed on JVM CLI and plugin as expected. Restored both before validation.

Fresh targeted runs passed all eleven cases on JVM CLI, Node.js, macOS Arm64 CLI and Gradle plugin. Summed XML case seconds before → after were 23.793 → 7.252 on JVM CLI and 27.190 → 11.026 on plugin. Startup and concurrency vary. These sums do not measure build elapsed time.

## Component map and test walkthrough

The flow above keeps the clock inside fixture setup. Simply deleting waits could give a commit and its tag identical dates. Testmints review clarified names, including the former trunk case whose graph cannot prove a path scoring rule. Independent review found no further changes (elapsed and token usage unavailable). Full comparisons check endpoint IDs and dates, counts, tag fields and authors. Counts below run newest first.

### All

- [willExcludeTheTaggedBranchCommitFromTheNewestMergeWindow](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/AllContributionTestSpec.kt#L228) expects 2/1/1. Moving release1-5 to “third” changed the newest first commit to “second” despite unchanged counts and authors.
- [willCountBothMergesWhenMainIsMergedIntoABranchAndBack](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/AllContributionTestSpec.kt#L285) expects 5/1. [willExcludeTaggedMainCommitAfterFastForwardToMergedBranch](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/AllContributionTestSpec.kt#L338) and [willIncludeBranchCommitsSinceThePreviousMainRelease](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/AllContributionTestSpec.kt#L401) expect 3/1/1, keeping the tagged mainline commit in its own window.
- [willIgnoreTagsThatDoNotMatchTagRegex](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/AllContributionTestSpec.kt#L459) keeps four commits from “second” through the later merge despite unrelated-tag.
- [willCountBothMergesAndAllFiveCommitsAcrossNestedBranches](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/AllContributionTestSpec.kt#L512) expects 7/1. [whenMergingMultipleTimesFromSameBranchCommitsAreOnlyCountedOnce](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/AllContributionTestSpec.kt#L569) expects 2/3/1 with “fourth” starting the newest window.

### Current

- [whenHeadIsTaggedCurrentContributionIncludesTagNameAndDate](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/CurrentContributionTestSpec.kt#L404) checks name and tagger date. Substituting HEAD commit time in DiggerCore returned a date one second early.
- [willCountBothMergesAndAllFiveCommitsAcrossNestedBranches](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/CurrentContributionTestSpec.kt#L592) credits seven commits starting at “second”. [willIgnoreTagsThatDoNotMatchRegex](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/CurrentContributionTestSpec.kt#L638) retains seven with null tag fields.
- [willIncludeBranchCommitsThatPredateThePreviousMainRelease](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/CurrentContributionTestSpec.kt#L684) excludes release2 and includes five commits from “second” through “sixth” with distinct dates.
