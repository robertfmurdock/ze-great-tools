# TOOL-104 — Order work cards by completion

**Work card protocol: 5**

## Goal

Let callers list completed work in completion order using an efficient source appropriate to their repository, including this repository's archived cards. Support more than one practical definition of completion without requiring repositories to change their process. Preserve the existing numeric-ID order unless an ordering is requested.

## Flow

1. [listWorkCards](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/ListWorkCardsTask.kt) and [work-cards list](../../command-line-tools/work-cards-cli/src/commonMain/kotlin/com/zegreatrob/tools/workcards/cli/ListWorkCards.kt) pass completion and direction to the same core overload. CLI flags override the existing settings source.
2. [Listing](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCards.kt) selects and filters cards before [ordering](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/CompletionOrder.kt) reads extracted dates or [Git history](https://github.com/robertfmurdock/ze-great-tools/blob/5.31.0/tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ArchiveHistory.kt). Display placeholders are applied afterward. The renderer labels unknown times. See [ordering semantics](../../tools/work-cards-plugin/README.md#order-by-completion).

## Constraints and acceptance evidence

- Deliver these efficient sources first: **configured date field**, using an existing frontmatter or section-pattern field as the explicit completion date; and **Git archive history**, using the most recent committed transition into the configured archive location as a completion proxy. A date field requires no history scan; Git history supports existing cards without adding metadata. Do not silently substitute one source for another or treat file modification time or card ID as completion time.
- Define a strict, documented date and time syntax, timezone interpretation, and newest-first default with an option for oldest-first. For Git, define the commit ordering and timestamp used, and account for archive additions as well as renames, later edits, reopening and re-archiving. Document the limitations of rewritten, shallow, missing, or uncommitted history and how unavailable keys are reported. A Git timestamp is an archive-commit proxy, not necessarily the actual completion date.
- Missing or invalid dates, uncommitted archived cards, active cards in an `all` selection, and unavailable Git history must have explicit, deterministic behavior; do not silently place them as if their completion time were known. Define ties with the existing ID/status ordering and preserve current default output and filtering. Invalid configuration should give an actionable error. Support active and all selections consistently, documenting how cards with no completion key appear.
- Avoid one Git process or full history traversal per card. Evaluate a bounded set-based history approach against representative repositories, including the current archive; record the command or approach, history and card counts, elapsed time, and any correctness tradeoffs. Check that listing does not require network access or mutate the workspace. Choose the simplest approach that gives useful performance and correct documented semantics; do not add a persistent index or dependency without evidence it is needed.
- Exercise both sources, chronological order independent of IDs, ties, missing and malformed keys, filtering and each status selection, archive edits and re-archival, unavailable or incomplete history, and unchanged default ordering at the owning boundaries. Use shared behavior tests across core, Gradle plugin, and CLI, with adapter checks for flags and CLI settings precedence. Document usage and run the repository check. A local Git fixture establishes the chosen history semantics; the performance comparison establishes cost only for its recorded inputs.

## Outcome

Both sources ship through the same API and adapters. Numeric ID order remains the default.

## Execution log

- 2026-12-11: Created after `listWorkCards` showed active cards in numeric ID order. Existing configurable fields provide a low-cost explicit date source; Git archive history offers a separate proxy for repositories that do not record dates.
- 2026-12-16: At 1fe3c80e (1,490 commits, 1,485 first-parent, 106 archived cards), installed JVM CLI `list --status archived --completion git` took 1.478 s including startup, with 106 known keys. The same listing with `--completion field:done` extracting the last `^- ([0-9-]{10})` under Execution log took 0.753 s with 14 known keys. That sample measures extraction cost only. Log dates need not mean completion.
- A local shallow check and one `git --no-lazy-fetch --literal-pathspecs log --relative --first-parent --no-renames --diff-filter=AD --format=%ct --name-status -z -- agents.d/work_completed` avoid per-card traversal. The log alone took 0.145 s (17,808 bytes). The four-commit, three-card JVM fixture took 0.342 s including setup. Single observations, no performance guarantee. The existing git-adapter supplies process execution on both targets. Node's 10 MiB subprocess buffer can make very large logs unavailable. No index or fetch. An outside-Git CLI run reported unknown and left the temporary directory listing unchanged.

## Closeout review

1. [CLI](../../command-line-tools/work-cards-cli/src/commonTest/kotlin/com/zegreatrob/tools/workcards/cli/ListWorkCardFieldsCliTest.kt) `completionFlagsOverrideSettingsAndSortOnlyMatchingCards` verifies both overrides with a section date and filter. `activeOnlyHasNoCompletionEvenWithADate` and `unknownCompletionFieldNamesTheMissingConfiguration` check active status and errors.
2. [Shared listing](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCardFieldsTestSpec.kt) runs through Gradle TestKit, CLI flags, CLI settings and core. `newestDatesFirstWithUnknownCompletionsLast` checks UTC ties, invalid leap day, date-like fallback and mixed status. `oldestArchiveEntryUsesLatestMoveAndIgnoresLaterEdits` distinguishes re-entry from first addition and last edit, including an uncommitted recreation. `shallowRootDoesNotSupplyAnArchiveDate` excludes a false root addition. [Default listing](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCardsTestSpec.kt) `defaultsToActiveAndSortsByNumericCardNumber` still checks the complete Markdown.
3. Testmints, Gradle wiring and whole-change review kept task properties lazy, limited the path tie-breaker to ordered requests and made merge comparison explicit. IDEA formatting and inspections clean. Local links covered by repository check.
