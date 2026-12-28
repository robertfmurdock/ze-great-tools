# TOOL-315 — Answer a release question without returning all Digger history

**Work card protocol: 8**

## Goal

Let a release analyst request one current or named release summary, just its contributors, or just its story IDs. Preserve existing reports and defaults. Incubate on the current major with no default switch or removal in [TOOL-156](../work/TOOL-156-january-major-removals.md).

## Flow

Run `digger release . --tag=v2 --only=stories` or `./gradlew diggerRelease --tag=v2 --only=stories -q --console=plain`. Resolve the exact eligible release and its exclusion, then emit its IDs and requested list. Without a tag selection use the current window. Without a projection use the full summary.

## Constraints and acceptance evidence

- Compare with the [release credit example](../digger-dogfooding.md#check-credits-at-a-release-tag) after HEAD advances and adjacent releases share a ticket. Match existing credit, privacy, tag selection and freshness behavior. Distinguish unknown tags, incomplete history and an empty result. Never fall back silently to HEAD.
- Check JVM, Node and Gradle results against the full report. Compare response size and Git work separately as history grows. Avoid materializing unrelated contributions when boundary selection permits it.

## Outcome

[CLI](../../command-line-tools/digger-cli/README.md#read-one-release) and [Gradle](../../tools/digger-plugin/README.md#read-one-release) callers can read a summary or one list. The locally installed JVM release query for 5.11.2 with `--only=authors` returned 319 bytes including newline, with previous tag 5.11.1. The earlier full Gradle report was 245,914 bytes for 656 entries. The outputs use different envelopes and versions, so this illustrates scale only.

**Independent review** — The discovery agent reviewed cross-version linkage, selection, projections and Gradle wiring. It identified an older plugin constructor call. See [TOOL-318](TOOL-318-digger-commit-evidence.md) for the fix. The compatibility fix and help clarification followed the review. An accidental fallback to HEAD could credit a later author. The CLI example adds Jane after v1 and checks the exact earlier author list. A missing name returns an error without data.

## Component map

[Release](../../command-line-tools/digger-cli/src/commonMain/kotlin/com/zegreatrob/tools/digger/cli/Release.kt) and [DiggerRelease](../../tools/digger-plugin/src/main/kotlin/com/zegreatrob/tools/digger/DiggerRelease.kt) select settings and share [projection validation](../../tools/digger-json/src/commonMain/kotlin/com/zegreatrob/tools/digger/json/ReleaseJson.kt). [DiggerCore](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/DiggerCore.kt) reuses tag verification, date-ordered traversal and contribution extraction. Named queries page through reachable IDs until the lower boundary and read messages only for the selected window. Older requests can still traverse most IDs.

## Test walkthrough

- [earlierReleaseIncludesOnlyItsOwnStoriesAndBoundaries](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/AllContributionTestSpec.kt) initially failed on unsupported options. It overrides both file settings, excludes a later ticket and checks both boundaries and the exact fields on JVM, Node and Gradle. One new TestKit invocation captures stdout separately with configuration caching enabled.
- [namedReleaseMatchesItsHistoryEntryAndReadsOnlyThatLogRange](../../command-line-tools/digger-cli/src/commonTest/kotlin/com/zegreatrob/tools/digger/cli/AllContributionDataTest.kt) compares the result to the exact history entry and inspects the single log range. In that suite `missingReleaseCannotFallBackToPendingCredits`, `namedReleaseRejectsIncompleteHistoryEvenWithTheTargetTag` and `pendingWindowWithoutStoriesReturnsAnEmptyListAndItsHead` distinguish errors from a valid empty answer.

## Execution log

- 2026-12-28 — The credit lookup required an exact selection from all reports. A short answer should still identify which release it describes.
- 2026-12-28 — An invalid projection initially reached the publisher and returned TAG_PUBLISHER_UNAVAILABLE. The CLI now reports INVALID_PROJECTION before Git access.
