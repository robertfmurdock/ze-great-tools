# TOOL-330 — Resolve Work Cards completion compatibility before v6

**Work card protocol: 8**

## Goal

Let callers choose equivalent archive ordering or understand where migration changes dates before retiring any interface. Follow the [preparation handoff](TOOL-156-january-major-removals.md#preparation-handoff).

## Flow

Follow CLI, settings, Gradle and Kotlin callers from legacy completion through history lookup to displayed order. Compare `--sort=entered` and field sorting while preserving both paths on 5.x.

## Constraints and acceptance evidence

Check renames, active and archived cards, missing field values and warnings across shipped targets. Identify shared history code needed after any removal.

## Outcome and component map

2027-01-01 — CLI, Gradle and Kotlin callers now use sort. The completion flags, property and overload are gone. The CLI rejects the old key before applying overrides. CardHistory still supplies entry dates.

### Test walkthrough

[CLI](../../command-line-tools/work-cards-cli/src/commonTest/kotlin/com/zegreatrob/tools/workcards/cli/ListWorkCardFieldsCliTest.kt) retiredCompletionSettingStopsTheListEvenWithAnExplicitSort expects failure with migration advice. [Shared checks](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCardFieldsTestSpec.kt) creationAndEntrySurviveArchiveRename keeps A ahead of renamed B for entry. Field ordering dates active cards and puts unknowns last. No separate installed Linux migration trial.

See the [6.0.0 release evidence](TOOL-156-january-major-removals.md#release-evidence) and [migration steps](../../docs/upgrading-to-v6.md).

**Independent review** — See [cutover reviews](TOOL-156-january-major-removals.md#execution-log) and the preparation reviews below. The coordinator reconciled the final tag diff and guide after fixes. No second registry inspection or independent review of this closeout text.

## Execution log

- 2026-12-30 — RoB approved rejecting stale completion settings in v6. The first in-process CLI example failed as expected with exit 0 instead of 1. Selecting the future policy internally returned an error with sort advice and no list (184 ms in a focused JVM run). A reviewer (8 s, tokens unavailable) suggested adding an explicit sort to distinguish rejection from precedence. The adjacent 5.x case still accepts that override. The coordinator checked the renamed archive example, the warning and preservation of shared Git access.

- 2026-12-30 — RoB approved retiring the flag, settings key, Gradle option and property and Kotlin completion APIs in v6 with the ordering change documented. Retain 5.x functionality. No production use found in this repository's Gradle scripts, workflows or settings. External use is unknown.
- Compared [5.30.0](https://github.com/robertfmurdock/ze-great-tools/releases/tag/5.30.0) JVM and JS CLI assets after checking both SHA-256 digests against GitHub. On this checkout `list --status=archived` with `--completion=git` and `--sort=entered` gave identical output for 316 cards on both, with deprecation warnings only for completion. Used `--warnings-as-errors=false` for this comparison. This sample does not show the rename difference. Public Gradle and Linux packages were not exercised here.
- [Shared scenarios](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCardFieldsTestSpec.kt) show B archived January 10, A January 12, B renamed January 13. Legacy newest-first orders B then A, entered orders A then B. Field sorting dates active cards too. Missing or invalid dates remain unknown regardless of display fallback.
- Moved the shared Git runner unchanged into [CardHistory.kt](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/CardHistory.kt), leaving [ArchiveHistory.kt](https://github.com/robertfmurdock/ze-great-tools/blob/5.31.0/tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ArchiveHistory.kt) independently removable. Strengthened the existing warning example. It failed on “may remove” and passed after the shared emitter promised removal. Core field suites passed on JVM and Node in 2.97 s and 1.27 s. JVM emission took 18 ms. The isolated plugin emission took 16.94 s under heavy load against 281 ms in an earlier full suite, including different startup costs. No additional builds or cases in routine verification. Updated CLI and plugin migration examples, IDEA inspection clean, no external link changes.
- 2027-01-01 — [TOOL-325](../work_completed/TOOL-325-verify-5x-delivery.md) confirmed the 5.31.0 migration pin.

## Cutover handoff

- In CLI `ListWorkCards.kt`, drop `--completion`, its settings lookup and legacy selector precedence. Keep explicit sort and direction handling. In Gradle `ListWorkCardsTask.kt`, remove the option, property and argument. Replace `completion.set("git")` with `sort.set("entered")`. Replace `field:done` completion with the same value under sort. Select archived only to exclude active cards.
- **Stale settings.** RoB chose a migration error over silent ID ordering. Remove the temporary `acceptCompletionSetting` constructor parameter and the `acceptCompletionSetting ||` bypass in [ListWorkCards](../../command-line-tools/work-cards-cli/src/commonMain/kotlin/com/zegreatrob/tools/workcards/cli/ListWorkCards.kt). Keep the presence check before selection even for explicit sort. Use the ordinary constructor in `retiredCompletionSettingStopsTheListEvenWithAnExplicitSort`. Preserve numeric order when neither selector is present.
- In core `ListWorkCards.kt` delete the deprecated `listWorkCards` overload, `sortedWorkCards` completion argument and warning. Keep ordinary `listWorkCards`. Migrate callers to `sortedWorkCards(selection, "entered", fields, filter, direction, warn = warn)` or use `"field:done"`. Recompile Kotlin consumers. Remove `ArchiveHistory.kt`, `CardDate.ArchivePath`, archived-only field handling and legacy validation in `CompletionOrder.kt`. Retain `gitDates`, shallow diagnostics, status history, date validation, numeric ties and placeholder handling.
- Remove `orderedListing` and `ordered` from the shared spec and adapters. Retire completion warning and legacy archive-path-only cases. Keep the created, entered and field assertions in the mixed shallow, rename and unknown-date examples. Replace obsolete CLI selector-conflict cases with any approved stale-key behavior. Preserve coverage for explicit sort precedence, inherited direction, filtering and unknown fields. Update generated skill text and migration references together.

## Prior evidence and decision history

- [Assessment](../work_completed/TOOL-159-assess-work-cards.md) and [TOOL-120](../work_completed/TOOL-120-sort-work-cards-by-history.md) cover both paths. npm 5.11.1 exercised both Git flags on Dashboard. See [archive ordering](../../tools/work-cards-plugin/README.md#order-by-completion).
