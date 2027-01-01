# TOOL-120 — Sort work cards by creation or entry into their current status

**Work card protocol: 5**

## Goal

Let callers choose which cards to list independently of how to order them. A reviewer can see the same completed work in original creation order or most recent completion order. Someone reviewing active work can distinguish an old idea from a recent reopening.

## Flow

1. [TOOL-104](../work_completed/TOOL-104-order-work-cards-by-completion.md) supports archived completion dates. Its Git lookup dates the latest addition of the current archive path. Active cards have no completion key.
2. Run `work-cards list --status=archived --sort=created` or `./gradlew listWorkCards --card-status=archived --sort=created`. Change only the sort to `entered` for latest completion. Both adapters pass selection, filters, sort and direction to core. CLI flags override workspace `.work-cards` settings.
3. Core selects and filters current cards, then resolves one key per card. The key has the same meaning for active, archived and mixed lists. An `all` list uses one global order.
   - `id` (default) preserves numeric ID order.
   - `created` uses the card's first appearance in Git across directories, even if it first appeared archived.
   - `entered` uses the beginning of the current uninterrupted stay in the current status. Initial placement counts. Reopening and re-archiving start new stays. Edits and renames within a status leave both dates intact.
   - `field:NAME` reads a configured date on any selected card using the existing UTC syntax.
4. Date sorts default to newest first and accept `--direction=oldest` or `newest`. Keep unknowns last in either direction, label the missing date accurately and use existing deterministic tie breaks. Keep ID and field sorts independent of Git.

## Constraints and acceptance evidence

- Build a local Git fixture with distinct commit times. A starts active Jan 1, enters archive Jan 5, reopens Jan 8 and returns to archive Jan 12. B starts active Jan 3 and enters archive Jan 10. With newest first, archived creation order must be B, A and entry order A, B. Rename B within the archive after Jan 12 and edit it again. Neither order changes. At Jan 8 verify A still dates to Jan 1 for creation and Jan 8 for entry.
- Follow stable card identity across paths. Use the permanent card ID where unambiguous. Document how duplicate IDs, gaps, moves from outside the configured directories and uncommitted changes affect each key. Exercise ambiguous identity and unavailable or shallow history. Report unknown when the event cannot be established. Never silently substitute another date.
- Use local first-parent history and committer timestamps consistent with TOOL-104. Identify first and latest events by history order. Cover a merge and document the resulting meaning of first appearance. Batch history reads across cards and check cost against this repository without fetching or writing an index.
- Deprecate the existing completion options and core entry points with migration examples. Preserve existing calls, settings, output and archive-only semantics throughout the current major, including the path-based rename behavior. Document where migration changes results. Reject conflicting explicit selectors with an actionable message. Verify an explicit CLI selector overrides a different selector inherited from settings. Leave removal for the next major release or later.
- Exercise shared scenarios through core, CLI and Gradle, including mixed status, filters, directions, ties, missing dates, default output and legacy callers. Verify JVM and Node coverage where supported. Update usage and help with each slice and run the repository check.

## Outcome

The [CLI](../../command-line-tools/work-cards-cli/src/commonMain/kotlin/com/zegreatrob/tools/workcards/cli/ListWorkCards.kt) and [Gradle task](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/ListWorkCardsTask.kt) pass raw ordering options to [core](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCards.kt) after the CLI resolves [settings](../../command-line-tools/work-cards-cli/src/commonMain/kotlin/com/zegreatrob/tools/workcards/cli/SettingsFileSource.kt). Core validates one ID or date order, filters cards, then [orders raw dates](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/CompletionOrder.kt) before rendering placeholders. [Card history](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/CardHistory.kt) groups path changes by commit and tracks permanent IDs. Legacy Git ordering still uses [archive paths](https://github.com/robertfmurdock/ze-great-tools/blob/5.31.0/tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ArchiveHistory.kt). See [migration and identity rules](../../tools/work-cards-plugin/README.md#sort-work-cards).

## Test walkthrough

- [CLI flags](../../command-line-tools/work-cards-cli/src/commonTest/kotlin/com/zegreatrob/tools/workcards/cli/ListWorkCardFieldsCliTest.kt) exercise both override directions and conflicting flags. `explicitDirectionRequiresADateSort` rejects an explicit direction with ID order while `explicitSortOverridesInheritedCompletion` drops an inherited direction. The [settings](../../command-line-tools/work-cards-cli/src/commonTest/kotlin/com/zegreatrob/tools/workcards/cli/ListWorkCardFieldsSettingsFileCliTest.kt), [Gradle](../../tools-tests/work-cards-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/workcards/ListWorkCardFieldsFunctionalTest.kt) and [core](../../tools-tests/work-cards-test/src/commonTest/kotlin/com/zegreatrob/tools/workcards/ListWorkCardFieldsCoreTest.kt) adapters also run the [shared scenarios](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCardFieldsTestSpec.kt).
- `reopenedCardKeepsCreationButStartsANewStay` compares A against B on Jan 8. `creationAndEntrySurviveArchiveRename` checks opposing creation and entry orders alongside the legacy rename result. `mergeIntroducesArchivedCardOnFirstParent` distinguishes merge time from branch time and checks duplicate labels. `returnAfterGapUsesCommitOrderEvenWhenClockMovesBack` separates event selection from timestamp comparison.
- `shallowRootDoesNotSupplyAnArchiveDate` checks all three Git labels. `newestDatesFirstWithUnknownCompletionsLast` compares mixed UTC dates, numeric ties and missing values with legacy output.

## Execution log

- 2026-12-18 — Chose explicit historical events so changing the status filter never changes the question a sort answers. Kept the old completion behavior separate because a path rename can change its result without a status transition.
- 2026-12-18 — Delivered the three sorts together with shared compatibility coverage. At 0e478c0b the single history log for both directories read 31,251 bytes in 0.20 s, plus a shallow check. The local listing dated all 119 committed cards.
- 2026-12-18 — Whole-change TestMints and production review retained the original JVM constructor and copy signatures. Independent compatibility review (about one minute, token count unavailable) prompted a regression test and fix for inherited date direction with explicit ID order, and Markdown escaping for unknown field labels.
- 2026-12-18 — Revisited sorting after the API and design reviews. Removed the model compatibility overloads in `bd834df1` and grouped CLI selector precedence in `83994a80`. The final pass separates raw options from validated order. Only date orders carry direction, and history receives a creation or entry event. Core validates before reading cards, so an invalid order can surface before a missing directory. The deprecated completion entry point still delegates to the same implementation.
