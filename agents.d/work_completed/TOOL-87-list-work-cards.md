# TOOL-87 — List work cards

**Work card protocol: 4**

## Goal

Let a person or an LLM agent survey work cards with one read-only command before picking up, linking, or explaining a card. Today that takes a directory listing and opening each card to read its title. Add `list` to the work card tooling from [TOOL-83](TOOL-83-work-card-cli-and-gradle-plugin.md): the CLI command `work-cards list` and the Gradle task `listWorkCards` print one line per card with its title, status, and path. Active cards are the default. A status argument selects archived cards or all cards. Keep `explainWorkCard` and `work-cards explain` unchanged.

Coupling's `listOpenWorkCards` task (commit `745e8e608`) inspired this card. Take its count line, its one line per card, and its numeric order. Reuse `WorkCardLayout` and its `<prefix>-<number>` ID rule instead of a hard-coded prefix and directory. Leave out coupling's estimate parsing, because this repository's cards have no estimates.

Filters other than status, and structured output, have no caller yet and are out of scope. Publication stays with [TOOL-86](../work_completed/TOOL-86-publish-work-card-cli-and-plugin.md). This card adds a command to the surface TOOL-86 will publish, so it should land first.

## Flow

1. `./gradlew listWorkCards -q --console=plain` runs a task that the `com.zegreatrob.tools.work-cards` [plugin](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/WorkCardsPlugin.kt) registers next to `explainWorkCard`. It passes the applying project's directory, the `workCards` extension's directories, and the task's `--card-status=active|archived|all` option, declared with `@Option` on an enum property. `work-cards list [--status active|archived|all]` passes `--workspace` (default: the current directory), `--active-directory`, `--archived-directory`, and the status. Both default to `active`. Both map onto one core enum for the status selection. The CLI rejects other values through clikt's choice validation. Gradle rejects them through its own option conversion, which lists the valid values, and `./gradlew help --task listWorkCards` documents the option.
2. Shared core logic in [ListWorkCards](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCards.kt) reads the selected directories from [WorkCardLayout](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/WorkCardLayout.kt). It keeps files whose names start with a `<prefix>-<number>-` ID and end in `.md`. For each one it returns the ID as the file name spells it, its `WorkCardStatus`, the title (the first `# ` heading, or the file name if there is none), and the workspace-relative path. It sorts by number, then by ID, then active before archived. If one ID is in both directories, both entries are listed, so the conflict `explain` would report shows up in the list too. A missing selected directory is a failure that names the directory. An empty directory gives an empty list.
3. One shared formatter prints a header, `Active work cards (N)`, `Archived work cards (N)`, or `All work cards (N)`, followed by `<title> (<status>) — <path>` for each card. The line uses the same status label and `—` as `explain`'s header. The CLI prints the report on stdout and the failure on stderr with exit status 1. Gradle logs the report at quiet level and reports the failure as a task failure.

When this card is done, both entry points work from this repository and from fixtures. Other repositories can use them only after TOOL-86 publishes them.

## Constraints and acceptance evidence

- A shared `ListWorkCardsTestSpec`, built like [ExplainWorkCardTestSpec](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ExplainWorkCardTestSpec.kt), asserts the exact report for the core, the packaged CLI launcher, and a TestKit build. Passing it shows that both adapters print identical text and pass the status the same way. Scenarios:
  - The default lists only active cards. `TOOL-9`, `TOOL-10`, and `TOOL-100` come in numeric order, not lexical order. Cards with different prefixes sort by number, then by ID.
  - `archived` lists only archived cards. `all` lists both directories in one ordering, with each line's status. An ID in both directories is listed twice.
  - A card with no `# ` heading falls back to its file name.
  - Non-card files are left out, including `README.md`, `TOOL-x-notes.md`, non-`.md` files, and subdirectories.
  - An empty directory prints a count of 0. A missing selected directory fails with a message that names it. With `active` selected, a missing archived directory does not cause a failure.
  - Configured directories are used, and decoy cards in the default directories are not listed.
  - An unknown status fails through each adapter's normal error channel. The message wording can differ by adapter, so the spec checks only that the call fails.
- Adapter-specific checks: in the plugin functional tests, `help --task listWorkCards` shows the `--card-status` option and its values, a second `--configuration-cache` run reuses the cache entry, and with `java` applied only `:listWorkCards` runs. In the CLI tests, `--workspace` works from another directory.
- Dogfood: run `listWorkCards` and the `installDist` launcher on this repository with each status. They should print the same text. The `all` count should equal the number of card files in `agents.d/work/` and `agents.d/work_completed/`.
- Neither module may add release or publication tasks. Check this with a root `release --dry-run`, as TOOL-83 did.

## Closeout

### Component map

- [ListWorkCardsTestSpec](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCardsTestSpec.kt) owns the shared output contract. Core, TestKit, and packaged CLI adapters provide fixtures and translate their normal success or failure channels into that contract.
- [WorkCardLayout.listWorkCards](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCards.kt) selects configured directories, identifies cards from `<prefix>-<number>-` filenames, reads titles, and sorts results. Its shared formatter produces the header, count, status labels, and paths.
- [ListWorkCardsTask](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/ListWorkCardsTask.kt) maps `--card-status` and plugin extension directories into the core layout, then logs the shared report at quiet level.
- [ListWorkCards](../../command-line-tools/work-cards-cli/src/commonMain/kotlin/com/zegreatrob/tools/workcards/cli/ListWorkCards.kt) maps Clikt's checked choice, workspace, and directory options into the same core API. `Main` registers it beside `Explain`.

### Test walkthrough

- A caller runs `work-cards list`; [ListWorkCardsCliTest](../../command-line-tools/work-cards-cli/src/commonTest/kotlin/com/zegreatrob/tools/workcards/cli/ListWorkCardsCliTest.kt) exercises the installed launcher, checks exact reports through the shared spec, and confirms `--workspace` works outside the workspace directory.
- The same [ListWorkCardsTestSpec](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCardsTestSpec.kt) runs through [ListWorkCardsFunctionalTest](../../tools-tests/work-cards-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/workcards/ListWorkCardsFunctionalTest.kt), proving the Gradle task agrees with the CLI for active, archived, and all selections, including invalid status and missing selected directories.
- [ListWorkCardsCoreSpecTest](../../tools-tests/work-cards-test/src/commonTest/kotlin/com/zegreatrob/tools/workcards/ListWorkCardsCoreSpecTest.kt) applies the same contract directly to the core. The former ListWorkCardsCoreTest (now covered by [defaultsToActiveAndSortsByNumericCardNumber](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCardsTestSpec.kt)) pinned numeric ordering and exact report formatting. The shared cases cover duplicate IDs, prefix ordering, filename fallback, empty directories, ignored entries, and configured paths.
- [WorkCardsPluginFunctionalTest](../../tools-tests/work-cards-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/workcards/WorkCardsPluginFunctionalTest.kt) verifies task help, configuration-cache reuse, and the isolated task graph with Java applied.

### Delivery evidence

- Repository `check` passed. Before archiving this card, Gradle and the installed CLI printed identical output for active (3), archived (85), and all (88); 88 equals the Markdown card count across both directories.
- Root `release --dry-run` completed successfully. It schedules the repository's existing release graph; no work-cards publication task was added.
- Modified README links were verified and IDEA grammar checks found no problems. The plugin uses `--card-status` to avoid conflicting with Gradle's built-in `--status` daemon option.

## Plan

Delivered: the Gradle task and packaged CLI share one listing API, formatter, and behavioral spec. The Gradle task uses `--card-status`; the CLI uses `--status`.

## Execution log

- Added the shared core list API and exact report formatting, then confirmed numeric ordering and report text with a focused core test.
- Added a shared adapter spec and implemented the TestKit and packaged CLI adapters. Gradle's enum `Property` option accepts the three statuses and supplies choice validation. Renamed the Gradle option to `--card-status` after root dogfooding showed that Gradle reserves `--status` as a built-in daemon flag.
- Added task and CLI guidance, updated agent lookup and card numbering instructions, ran the repository checks and root dogfood comparisons, and completed the closeout review.
