# TOOL-87 — List work cards

**Work card protocol: 4**

## Goal

Let a person or an LLM agent survey work cards with one read-only command before picking up, linking, or explaining a card. Today that takes a directory listing and opening each card to read its title. Add `list` to the work card tooling from [TOOL-83](../work_completed/TOOL-83-work-card-cli-and-gradle-plugin.md): the CLI command `work-cards list` and the Gradle task `listWorkCards` print one line per card with its title, status, and path. Active cards are the default. A status argument selects archived cards or all cards. Keep `explainWorkCard` and `work-cards explain` unchanged.

Coupling's `listOpenWorkCards` task (commit `745e8e608`) inspired this card. Take its count line, its one line per card, and its numeric order. Reuse `WorkCardLayout` and its `<prefix>-<number>` ID rule instead of a hard-coded prefix and directory. Leave out coupling's estimate parsing, because this repository's cards have no estimates.

Filters other than status, and structured output, have no caller yet and are out of scope. Publication stays with [TOOL-86](TOOL-86-publish-work-card-cli-and-plugin.md). This card adds a command to the surface TOOL-86 will publish, so it should land first.

## Flow

1. `./gradlew listWorkCards -q --console=plain` runs a task that the `com.zegreatrob.tools.work-cards` [plugin](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/WorkCardsPlugin.kt) registers next to `explainWorkCard`. It passes the applying project's directory, the `workCards` extension's directories, and the task's `--status=active|archived|all` option, declared with `@Option` on an enum property. `work-cards list [--status active|archived|all]` passes `--workspace` (default: the current directory), `--active-directory`, `--archived-directory`, and the status. Both default to `active`. Both map onto one core enum for the status selection. The CLI rejects other values through clikt's choice validation. Gradle rejects them through its own option conversion, which lists the valid values, and `./gradlew help --task listWorkCards` documents the option.
2. Shared core logic in [work-cards-core](../../tools/work-cards-core/src/main/kotlin/com/zegreatrob/tools/workcards/FindWorkCard.kt) reads the selected directories from `WorkCardLayout`. It keeps files whose names start with a `<prefix>-<number>-` ID and end in `.md`. For each one it returns the ID as the file name spells it, its `WorkCardStatus`, the title (the first `# ` heading, or the file name if there is none), and the workspace-relative path. It sorts by number, then by ID, then active before archived. If one ID is in both directories, both entries are listed, so the conflict `explain` would report shows up in the list too. A missing selected directory is a failure that names the directory. An empty directory gives an empty list.
3. One shared formatter prints a header, `Active work cards (N)`, `Archived work cards (N)`, or `All work cards (N)`, followed by `<title> (<status>) — <path>` for each card. The line uses the same status label and `—` as `explain`'s header. The CLI prints the report on stdout and the failure on stderr with exit status 1. Gradle logs the report at quiet level and reports the failure as a task failure.

When this card is done, both entry points work from this repository and from fixtures. Other repositories can use them only after TOOL-86 publishes them.

## Constraints and acceptance evidence

- A shared `ListWorkCardsTestSpec`, built like [ExplainWorkCardTestSpec](../../tools-tests/work-cards-test/src/main/kotlin/com/zegreatrob/tools/workcards/ExplainWorkCardTestSpec.kt), asserts the exact report for the core, the packaged CLI launcher, and a TestKit build. Passing it shows that both adapters print identical text and pass the status the same way. Scenarios:
  - The default lists only active cards. `TOOL-9`, `TOOL-10`, and `TOOL-100` come in numeric order, not lexical order. Cards with different prefixes sort by number, then by ID.
  - `archived` lists only archived cards. `all` lists both directories in one ordering, with each line's status. An ID in both directories is listed twice.
  - A card with no `# ` heading falls back to its file name.
  - Non-card files are left out, including `README.md`, `TOOL-x-notes.md`, non-`.md` files, and subdirectories.
  - An empty directory prints a count of 0. A missing selected directory fails with a message that names it. With `active` selected, a missing archived directory does not cause a failure.
  - Configured directories are used, and decoy cards in the default directories are not listed.
  - An unknown status fails through each adapter's normal error channel. The message wording can differ by adapter, so the spec checks only that the call fails.
- Adapter-specific checks: in the plugin functional tests, `help --task listWorkCards` shows the `--status` option and its values, a second `--configuration-cache` run reuses the cache entry, and with `java` applied only `:listWorkCards` runs. In the CLI tests, `--workspace` works from another directory.
- Dogfood: run `listWorkCards` and the `installDist` launcher on this repository with each status. They should print the same text. The `all` count should equal the number of card files in `agents.d/work/` and `agents.d/work_completed/`.
- Neither module may add release or publication tasks. Check this with a root `release --dry-run`, as TOOL-83 did.

## Plan

1. **Gradle `listWorkCards`.** Add the core listing with status selection, the formatter, the shared spec with core and TestKit implementations, and the plugin task with its `--status` option. Start by confirming that this repository's Gradle version accepts an `@Option` on an enum-typed `Property` and rejects unknown values. If it doesn't, fall back to a `String` option and validate it in the task. Add the task to the [plugin README](../../tools/work-cards-plugin/README.md). Dogfood it from the root build.
2. **CLI `work-cards list`.** Add the subcommand with `--status`, the spec implementation that runs the launcher, the `--workspace` check, and the [CLI README](../../command-line-tools/work-cards-cli/README.md) entry. Then add the Gradle command to [AGENTS.md](../../AGENTS.md), next to the work card lookup line. The `all` listing gives the highest card number, so also mention it in the card-numbering rule in [WORK_CHECKLIST.md](../context/WORK_CHECKLIST.md).
