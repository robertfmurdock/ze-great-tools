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

## Open decisions

1. **Extension point.** Options:
   - generic section and field extraction, configured by the consumer (for example, "last line in `## Time` matching a pattern");
   - built-in support for an estimate and an issue field, with a documented format;
   - no metadata support, with consumers keeping their own task.

   Prefer the smallest option that lets Coupling delete its script, and avoid speculative configuration.
2. **Card protocol ownership.** Should the published tool document a card format, or only read one? If the format is documented, this repository's `WORK_CHECKLIST.md` and Coupling's would share a source.
3. **Issue links.** Is an issue link just a reference that `explain` already shows, or a field that `list` reports and closeout tooling could act on? Acting on an issue would need GitHub access, which is outside a read-only tool.

## Constraints and acceptance evidence

- Settle these decisions before TOOL-86 fixes coordinates, so the first published version does not need a breaking change to add them.
- Acceptance: Coupling's `listOpenWorkCards` output can be reproduced with the published tool's configuration, or the maintainer records that Coupling keeps its own task.

## Plan

1. Review the options with the maintainer, and record the decision here and on TOOL-86.
2. If metadata support is chosen, deliver it with contract tests in `work-cards-core` and the adapters.
