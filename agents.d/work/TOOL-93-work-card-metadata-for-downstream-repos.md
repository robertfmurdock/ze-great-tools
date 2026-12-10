# TOOL-93 — Card metadata for downstream repositories

**Work card protocol: 5**

## Goal

Before [TOOL-86](TOOL-86-publish-work-card-cli-and-plugin.md) fixes the public surface, decide how the work card tool lets a repository read card metadata that this repository does not use. Coupling is the expected first outside consumer, and it uses two such fields:

- **Estimates.** Coupling's hand-written `scripts/work-cards/build.gradle.kts` task `listOpenWorkCards` reads each active card's `## Time` section and reports the last estimate line (`**Initial estimate (date):** 2 hours.`, `**Revised remaining-work estimate …**`). Its protocol is in Coupling's `agents.d/context/WORK_CHECKLIST.md#estimate-and-record-time`.
- **GitHub issues.** Coupling's closeout updates the card link on the card's issue and closes the issue (`agents.d/context/WORK_CLOSEOUT.md`), so a card and its issue are linked.

This repository does not record estimates or issue links (decided 2026-12-10). The design should allow these fields without making them part of this repository's protocol. Replacing Coupling's script with the published plugin is the integration outcome that shows whether that worked.

## Flow

1. A repository applies the plugin or installs the CLI and configures its card layout. [`WorkCardLayout`](../../tools/work-cards-core/src/main/kotlin/com/zegreatrob/tools/workcards/WorkCardLayout.kt) already takes the directories, and [card ID parsing](../../tools/work-cards-core/src/main/kotlin/com/zegreatrob/tools/workcards/ListWorkCards.kt) already accepts any `PREFIX-N`, so Coupling's `CPL-` cards parse today.
2. `listWorkCards` reports each card's ID, title, and path. The open question is how a repository adds a column such as "latest estimate" or "issue".
3. `explainWorkCard` already shows card text and references. An issue link would appear among the references if it is written as a Markdown link.

## Decisions (maintainer, 2026-12-10)

1. **Extension point: configured fields.** A consumer declares named fields. Each field gives a `## ` section heading, a pattern, and the text to show when nothing matches. `list` reports the pattern's first capture group from the last matching line in that section. Coupling moves its estimate regex into plugin configuration. Built-in estimate and issue fields were rejected because they would put Coupling's protocol into this tool. Publishing with no metadata support was rejected because Coupling could not delete its script. The library's `ListedWorkCard` gets its fields map before TOOL-86 publishes, so adding fields later is not a breaking change.
2. **Protocol ownership: document only what the tool reads.** The tool documents the ID filename, the `# ` title, Markdown link references, directories, and configured fields. Each repository keeps its own `WORK_CHECKLIST.md` card protocol.
3. **Issue links: out of scope.** Coupling's issues link to their cards, and no active Coupling card links to its issue, so there is nothing to read. If a card ever writes an issue link, `explain` already shows it in the card text, and a configured field could extract it. Closing issues stays in Coupling's closeout.

## Constraints and acceptance evidence

- Settle these decisions before TOOL-86 fixes coordinates, so the first published version does not need a breaking change to add them.
- Acceptance: Coupling's `listOpenWorkCards` output can be reproduced with the published tool's configuration, or the maintainer records that Coupling keeps its own task.

## Plan

1. Closeout: run the whole-change refactor review, then add the component map and test walkthrough, and archive. The Coupling migration (apply the published plugin with the README's estimate field, then delete `scripts/work-cards`) is Coupling's work after TOOL-86 publishes.

## Execution log

- **2026-12-10** — The maintainer chose the decisions above. Evidence: Coupling's `scripts/work-cards/build.gradle.kts` (at `b0c78879e`) and closeout (`WORK_CLOSEOUT.md`, "update the issue's card link").

- **2026-12-10** — Landed configured fields in `work-cards-core` (`WorkCardField`, `ListedWorkCard.fields`) and the plugin (`workCards { field("name") { section; pattern; missing } }`). The CLI has no field options. Contract: `ListWorkCardFieldsTestSpec`, implemented by the core and plugin adapters. A `NamedDomainObjectContainer` was tried first and rejected because it iterates by name, not by declaration order, so the extension keeps an ordered `ListProperty`.
- **2026-12-10** — Acceptance: the plugin, applied from the `tools` included build to a scratch copy of Coupling's `agents.d/work` (Coupling `b0c78879e`) with Coupling's exact estimate regex, reported the same title, estimate, and path for all 18 cards as Coupling's `listOpenWorkCards`. The only differences are the `·` separator and Markdown escaping. Duplicate field names collapse in the fields map; no guard was added because nothing configures duplicates today.
- **2026-12-10** — At the maintainer's request, fields can also read a frontmatter key, because many Markdown users keep metadata in frontmatter (decided 2026-12-10). A field's source is now either `SectionPattern` or `FrontmatterKey`, and the plugin takes `frontmatterKey` in place of `section` and `pattern`. A key field reads only the top-level `key: value` line in a leading `---` block, without quotes, and does no nested YAML. The title lookup now skips frontmatter, so a YAML `# comment` is not read as the title. This affects every adapter, including the CLI.
- **2026-12-10** — Direction change: the maintainer expects every feature in every adapter. Leaving fields out of the CLI because "no caller needs it" was wrong. The CLI now takes a repeatable `--field <json>` and reads a workspace `.work-cards` settings file, as Tagger and Digger do. The file supplies every option except `--workspace`, and a flag replaces the file's value. The shared specs run through both CLI paths (`*CliTest` with flags, `*SettingsFileCliTest` with the file). The rule that a field sets exactly one source moved into core (`WorkCardField.from`), so the plugin and CLI report the same message. These rules and frontmatter support now live in [Tool Design](../context/TOOL_DESIGN.md).
