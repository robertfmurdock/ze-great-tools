# TOOL-189 — Assess fixed waits in Digger history fixtures

**Work card protocol: 7**

## Goal

Which of the 17 waits in the shared contribution scenarios actually establish Git ordering? Give RoB evidence for retaining or replacing them while preserving release boundaries and credit across adapters.

Give fixture authors a worked Git ordering example in the [test review guidance](../context/TESTING.md#test-review) so they can tell when a pause affects the result.

## Flow

[All](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/AllContributionTestSpec.kt) and [current](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/CurrentContributionTestSpec.kt) fixtures create commits and tags, pause between operations and run the report. Git orders tags by tagger date with a refname tie-break. Trace each pause to the asserted tag, date, ancestry or credit.

## Constraints and acceptance evidence

Start with willConsiderThePathWithTheMostTagsTheTrunk. Compare tied timestamps and deliberately ordered fixture dates. Distinguish commit and tag clocks. Show the assertion still catches a wrong boundary. Compare fresh targeted CLI and plugin case times, separating test time from build elapsed time. Avoid adding timing assertions.

## Outcome

No wait is needed to order these release boundaries. Twelve separate a reported tag date from its target commit date. Keep those distinctions and relevant commit dates explicit if replacing the pauses. The [worked example](../context/TESTING.md#worked-example--git-release-boundaries) is available to fixture authors. RoB retains the adoption decision in [TOOL-196](../work/TOOL-196-digger-fixture-dates.md).

## Execution log

2026-12-21 — [TOOL-184](../work_completed/TOOL-184-digger-lightweight-release-boundaries.md) touched both specs. The delays predate this week and total 18.6 seconds per complete pass through both lists. Existing JVM CLI and plugin XML show 2.604 and 3.817 seconds for the example with two 1.1-second delays. As in [TOOL-173](../failure-log.md#tool-173), passing assertions alone cannot justify that cost.

2026-12-21 — At bbd433a9 with Git 2.56.1, temporarily removed all waits and varied dates in the existing scenarios. Restored both specs. No runner or timing threshold added.

## Component map and test walkthrough

The two shared specs above exercise both reports through JVM CLI and Gradle plugin. [GitAdapter](../../tools/git-adapter/src/commonMain/kotlin/com/zegreatrob/tools/adapter/git/GitAdapter.kt) lists annotated tags newest first, names ascending on ties. [releaseBoundaries](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/DiggerCore.kt) takes the first eligible alias per commit, identifies HEAD by ID and visits previous tags in Git date-order history. Every eligible tag here is on a distinct commit in a single ancestry chain. [All](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/AllContributionCommits.kt) pairs consecutive boundaries. Current excludes the previous release. Merge ranges use ordinary Git log. [Contribution](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/Contribution.kt) takes firstCommit from the last log entry and dates from author time (%aI). Committer time can affect traversal of parallel paths. Tagger time supplies tagDateTime.

Wait lines at the tested revision, in execution order. * marks a pause immediately before a reported tag that makes a wrong date source detectable. Counts below run newest first. Full-object comparisons include endpoint IDs and dates, counts and the same two author emails. Those emails alone cannot detect swapped commits.

| Spec and scenario | Wait lines | Observation |
|---|---|---|
| All willConsiderThePathWithTheMostTagsTheTrunk | 246, 251 | After root and middle tags. Neither separates tag from target. Counts 2/1/1, “third” starts newest. |
| All willHandleNormalMergeIntoBranchThenBackCaseWell | 316* | release-2 after merge to main, 5/1. |
| All willHandleNormalMergeIntoBranchThenFfBackCase | 363*, 373* | release-2 on “third”, release-3 after fast-forward, 3/1/1. |
| All willHandleMergeBranches | 428*, 434* | release2 on “third”, release3 on merge, 3/1/1. |
| All willIgnoreTagsThatDoNotMatchTagRegex | 487, 493* | unrelated-tag filtered, v20.176.37 reported, 4/1. First pause separates “second” from later merge. |
| All willHandleMergeCommitsOnMergedBranchesCorrectly | 550* | release3 after nested merges, 7/1. |
| All whenMergingMultipleTimesFromSameBranchCommitsAreOnlyCountedOnce | 599*, 606* | release2 and release3 after successive merges, 2/3/1. Newest starts at “fourth”. |
| Current whenHeadIsTaggedCurrentContributionDataWillUseIncludeTagInfo | 442* | Only now name and tag date asserted. |
| Current willHandleMergeCommitsOnMergedBranchesCorrectly | 622* | release2, seven commits starting at “second”. |
| Current willIgnoreTagsThatDoNotMatchRegex | 669 | ignore-me filtered after final commit, seven commits with null tag fields. |
| Current willCorrectlyUnderstandLongerRunningBranch | 701, 709* | release2 excluded, release3 reported, five commits. First pause separates “second” from “sixth”. |

## Measurements and limits

Used the existing GitAdapter environment on each write, UTC from 2001-01-01 midnight, with root dates supplied to Gradle via GIT_AUTHOR_DATE and GIT_COMMITTER_DATE. For commits set both together, for annotated tags vary GIT_COMMITTER_DATE. All 11 cases passed on both adapters with all writes tied, only commits advancing, only tags advancing and every write advancing one second. Ties changed date values and tag listing order, never the expected windows. This does not cover every partial tie, Git version, JS or Native. Distinct dates preserve evidence that tied values can mask.

For the trunk case, ordered tags list release-2, release1-5, release1. Ties put release1 before release1-5. Moving release1-5 to “third” with ordered dates failed both list assertions on newest firstCommit (“second” at second 02 instead of “third” at 04), swapping middle credit despite unchanged counts and authors. Restoring its target passed. This proves boundary sensitivity. The name suggests a path scoring rule that this graph alone cannot establish.

Fresh single-case runs used `./gradlew :command-line-tools:digger-cli:jvmTest --tests '*willConsiderThePath*' --rerun :tools-tests:digger-plugin-test:functionalTest --tests '*willConsiderThePath*' --rerun --continue -q --console=plain`. XML case seconds and shell elapsed seconds for the combined invocation, in run order.

| Setup | CLI | Plugin | Elapsed |
|---|---:|---:|---:|
| Original | 4.998 | 17.210 | 32.158 |
| Original repeat | 3.511 | 7.008 | 10.073 |
| Ordered without pauses | 1.041 | 5.135 | 13.484 |
| Ordered repeat | 0.792 | 3.418 | 5.019 |
| Original restored | 3.023 | 5.317 | 6.985 |

The last pair differs by 2.231 and 1.899 case seconds against 2.2 scheduled. Build and startup variation preclude extrapolating suite elapsed savings.

Whole-change review traced test names, setup, assertions and date sources with Testmints. Independent review confirmed the count and surfaced endpoint date separation at 487 and 701, now included above and in follow-up scope (elapsed time and token use unavailable). Simply deleting delays would lose guaranteed date distinctions. No fixture change adopted.
