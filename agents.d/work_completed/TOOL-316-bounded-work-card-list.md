# TOOL-316 — Show just the first matching work cards in the requested order

**Work card protocol: 8**

## Goal

Let an agent ask for the five most recently archived cards or a small number of matching active cards without consuming the entire list. Preserve unlimited output by default. Incubate on the current major with no default switch or removal in [TOOL-156](../work/TOOL-156-january-major-removals.md).

## Flow

An opt-in limit on `work-cards list` and `listWorkCards` applies after configured status, filters and sorting. Make truncation and the way to retrieve the full report clear. Retain usable paths, unknown-date indications and warnings.

## Constraints and acceptance evidence

- Check fewer, exactly and more matches than the limit, tied dates, unknown dates, filtering out the first input, empty matches and invalid limits. The selected rows must equal the prefix of the same unlimited report across supported formats and adapters.
- Compare returned bytes on a long archive. Keep claims about history traversal and latency separate. Use `nextWorkCardId` for ID allocation.

## Outcome

[CLI](../../command-line-tools/work-cards-cli/README.md#sort-work-cards) and [Gradle](../../tools/work-cards-plugin/README.md#sort-work-cards) support a positive `--limit=N`. Use `--limit=all` to override a saved limit. Without a limit, existing reports stay unchanged.

## Component map and test walkthrough

- [ListWorkCards](../../command-line-tools/work-cards-cli/src/commonMain/kotlin/com/zegreatrob/tools/workcards/cli/ListWorkCards.kt) resolves flags over workspace defaults. [ListWorkCardsTask](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/ListWorkCardsTask.kt) reads an optional input in its task action. [Core](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCards.kt) validates the count before the query. Rendering takes the prefix after selection, filtering and ordering. Only truncated output adds a notice. History traversal remains unchanged.
- [exportedExamplesTraceLatestArchiveEntryFromAShortListToActiveWorkInBothDirections](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/RecentWorkSkillTestSpec.kt) uses the exported two-row request. The prior TestKit run showed three rows and no notice. The latest move now wins over the lower ID, the older tie keeps ART-1, and the shallow archive shows the first two unknown dates. The same walkthrough passed on JVM and Node. [rendersLimitedListFromWorkspaceSettingsEvenWhenPiped](../../command-line-tools/work-cards-cli/src/commonTest/kotlin/com/zegreatrob/tools/workcards/cli/ListWorkCardsCliTest.kt) exposed the old unbounded header and now checks the hidden row and visible path.
- [limitedReportOnlyTruncatesWhenMoreMatchesRemain and rejectsLimitsThatCannotSpecifyAPositiveRowCount](../../tools-tests/work-cards-test/src/commonTest/kotlin/com/zegreatrob/tools/workcards/ListWorkCardsCoreSpecTest.kt) cover the missing first field, exact and larger limits, all, empty and invalid counts. The new JVM cases took 2 ms and 1 ms. No new Gradle builds or launcher calls per suite. The seven-launch walkthrough took 2.954 s on JVM versus 2.322 s previously, and 0.997 s on TestKit versus 1.493 s. Concurrent builds make these timings indicative only.

**Independent review** — The discovery agent compared five archived rows with the full Node output and reviewed sorting and filtering. After review, the existing workspace example gained an assertion that an explicit all request overrides a configured limit. The JVM suite passed after adding the compatibility path. Those additions did not receive a second review.

## Execution log

- 2026-12-28 — The [list observations](../work-cards-dogfooding.md#allocating-the-next-card-id) show the cost of a full listing. ID allocation already has a targeted command.
- 2026-12-28 — Local JVM CLI archive sorted by entry date returned 60,209 bytes for 300 cards and 1,004 with `--limit=5`. Output bytes only. The Git query still processes the complete history.
- 2026-12-28 — [previousPluginListsWithItsDefaultLinkSetting](../../tools-tests/work-cards-test/src/jvmTest/kotlin/com/zegreatrob/tools/workcards/WorkCardsPluginCompatibilityTest.kt) reproduced a missing JVM default-argument method when a newer companion plugin selected this core. The original method signature now forwards to an unlimited list. The 9 ms test exercises the compiled entry point and checks actual Markdown links.
