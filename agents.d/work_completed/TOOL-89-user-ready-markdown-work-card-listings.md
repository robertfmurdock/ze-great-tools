# TOOL-89 — Explore user-ready Markdown for work-card listings

**Work card protocol: 4**

## Goal

Decide how `listWorkCards` and `work-cards list` can emit a work-card report that an agent can show directly to a user as a useful Markdown message, without rewriting or reformatting it. Produce a recommended output contract and realistic examples. This card is discovery and design; implementation belongs in a follow-up card unless the findings show a small, self-contained change that should be added here.

The report should help a person scan the cards and choose one to open, while keeping titles, statuses, counts, and paths faithful to the source. Decide whether Markdown is the default, an explicit format option, or a separate presentation mode, and how paths should be represented so they remain useful to a user.

## Flow

1. An agent surveys work with the [list command added in TOOL-87](../work_completed/TOOL-87-list-work-cards.md), optionally choosing active, archived, or all cards.
2. The CLI or Gradle task emits a report in the chosen presentation. The agent can place that output in its reply unchanged, where a Markdown renderer presents it as an easy-to-scan list with usable card references.
3. A user reads the report and can identify a relevant card and follow its path without needing the agent to paraphrase the listing.

## Constraints and acceptance evidence

- Review the current [CLI](../../command-line-tools/work-cards-cli/README.md) and [Gradle plugin](../../tools/work-cards-plugin/README.md) surfaces and the shared list formatter. Preserve their shared card selection and ordering behavior; this work is about presentation.
- Compare concrete Markdown shapes (for example, a concise table versus status-grouped headings and links) using realistic card titles and paths. Include enough rows to show mixed statuses, a long title, and special Markdown characters in source text.
- Decide whether Markdown should replace the current output or be selected explicitly. Explain the compatibility and agent-ergonomics tradeoff for both CLI and Gradle callers.
- Decide how card paths should appear and whether they should be links. The recommendation must state when a link will work for a user and how to avoid presenting a misleading or unusable link.
- Provide an exact sample report for active and all cards, plus an empty-list example. Show the sample as rendered Markdown and as the literal text the command would emit so an implementer can test both content and readability.
- Record the recommended behavior, invocation, shared formatter ownership, and acceptance scenarios in this card or a linked implementation card. If implementation is a distinct outcome, create a follow-up card and link it here.
- This is read-only discovery. No external service, telemetry, or publication is required to make the decision.

## Plan

1. Completed: inspect the TOOL-87 output contract and both adapters; compare realistic Markdown layouts, paths, and default-versus-option behavior. The decision is below. The output contract and exact examples live in [TOOL-90](../work/TOOL-90-user-ready-markdown-work-card-listings.md).


## Decision

Make Markdown the default presentation for the existing list commands. There is no compatibility requirement for the current plain-text report, so an extra format option would add surface without helping the main use: an agent pastes the command output into a Markdown-rendered conversation. Both adapters pass the existing selection unchanged to the shared core formatter. Keep title extraction, status labels, counts, ordering, and workspace-relative paths unchanged.

Use one bulleted list ordered by card number for every selection, with the status shown on each item only for `all`. Status-grouped headings were considered and rejected: they reorder `all` away from TOOL-87's number order and hide the highest card number, which [the work card checklist](../context/WORK_CHECKLIST.md) reads from the end of the `all` listing. A table was rejected because titles containing `|` need cell-specific escaping and long titles make rows hard to scan. Open with a bold summary line instead of a heading so the output sits naturally inside an agent's reply.

Escape Markdown punctuation in titles so source text displays literally and cannot create formatting, links, HTML, or extra list structure.

Show each path once, as a link whose visible text is the path itself in inline code. The visible path and the target cannot drift, the path stays copyable when the link is not clickable, and the line does not repeat the path. Links are relative to the workspace root: they resolve for a user viewing output where that root is the base, such as a Markdown-aware terminal or editor opened at the repository root. Elsewhere, the visible path remains correct and usable. Do not invent absolute or remote URLs.

## Execution Log

- Reviewed TOOL-87, the shared `ListWorkCards.toText` formatter, and the CLI and Gradle plugin READMEs. Both adapters currently emit the same one-line text report; paths are workspace-relative. The current data already contains ID, title, status, and path, so this is a formatter/presentation addition rather than a selection change.
- Initially proposed opt-in Markdown to preserve compatibility. The maintainer clarified compatibility is not a concern; revised the decision to make Markdown the default and omit format flags. I initially rejected links because a chat renderer may resolve relative paths outside the repository. The maintainer pointed out that terminal Markdown links are often usable; revised the report to link each title to its workspace-relative path while retaining the visible path as a fallback for renderers without useful link resolution. Created TOOL-90 for the distinct implementation outcome.
- A follow-up review found three problems with that shape. Status grouping contradicted the stated TOOL-87 ordering and broke the checklist's highest-number lookup. Showing the path as both link target and inline code repeated it on every line. The literal samples were double-escaped (`\\*` where the output needs `\*`). Revised to a single number-ordered list, a status tag only for `all`, the path as link text, and a bold summary line. The contract and corrected examples moved to TOOL-90 so the requirement lives in one place.

## Outcome

Discovery complete. Markdown is the default for both existing list commands: a single number-ordered list with escaped titles and each workspace-relative path shown once as its own link. Implementation and the exact output contract are in [TOOL-90](../work/TOOL-90-user-ready-markdown-work-card-listings.md). No product code changed in this discovery card.
