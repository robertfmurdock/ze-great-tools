# TOOL-90 — Add user-ready Markdown work-card listings

**Work card protocol: 4**

## Goal

Make `listWorkCards` and `work-cards list` emit Markdown by default so an agent can paste the output into a Markdown-rendered conversation. Preserve TOOL-87's selection, ordering, status, count, and path data. Implement the decision recorded in [TOOL-89](../work_completed/TOOL-89-user-ready-markdown-work-card-listings.md); this card owns the exact output contract.

## Flow

1. A caller runs the existing `work-cards list` or `listWorkCards` command with its active, archived, or all selection.
2. Each adapter passes the selection and the selected cards to the shared core formatter, which replaces `ListWorkCards.toText`. Selection and sorting remain owned by the existing list operation.
3. The formatter emits the report described in the output contract. The CLI writes it to stdout; Gradle logs it at quiet level.

## Output contract

- First line: a bold summary, `**<Selection> work cards (<count>)**`, using the existing selection labels (`Active`, `Archived`, `All`), followed by a blank line.
- Empty result: the summary line, a blank line, then `No work cards found.`
- Otherwise: one bullet per card in TOOL-87 order (card number, then ID, then status), with no grouping. Each bullet is `- <escaped title> · [`<path>`](<path>)`. For `all` only, insert ` (<status label>)` after the title, using the existing `active` or `archived` label.
- Title escaping: backslash-escape `\`, `` ` ``, `*`, `_`, `[`, `]`, `<`, `>`, `&`, and `~` anywhere in the title. Also escape a leading `#`, `-`, or `+`, or the `.`/`)` that follows leading digits, so a title cannot become a heading or nested list. Leave `|` unescaped because the output has no tables.
- Path: the workspace-relative path is both the link text in inline code and the link target, so they are always identical. If a path contains a space or parenthesis, wrap the target in `<...>`. Do not produce absolute or remote URLs.

### Examples

The fixture has three real cards and a hypothetical TOOL-99. TOOL-99's source heading is:

```text
TOOL-99 — Escape *stars*, back\slashes, [brackets], `ticks`, <tags> & a|pipe in a long title that keeps going past a typical terminal width
```

Literal output, active selection:

```markdown
**Active work cards (2)**

- TOOL-88 — Take the explained card as a task option · [`agents.d/work/TOOL-88-explain-work-card-task-option.md`](agents.d/work/TOOL-88-explain-work-card-task-option.md)
- TOOL-99 — Escape \*stars\*, back\\slashes, \[brackets\], \`ticks\`, \<tags\> \& a|pipe in a long title that keeps going past a typical terminal width · [`agents.d/work/TOOL-99-escape-fixture.md`](agents.d/work/TOOL-99-escape-fixture.md)
```

Literal output, all selection:

```markdown
**All work cards (4)**

- TOOL-87 — List work cards (archived) · [`agents.d/work_completed/TOOL-87-list-work-cards.md`](agents.d/work_completed/TOOL-87-list-work-cards.md)
- TOOL-88 — Take the explained card as a task option (active) · [`agents.d/work/TOOL-88-explain-work-card-task-option.md`](agents.d/work/TOOL-88-explain-work-card-task-option.md)
- TOOL-89 — Explore user-ready Markdown for work-card listings (archived) · [`agents.d/work_completed/TOOL-89-user-ready-markdown-work-card-listings.md`](agents.d/work_completed/TOOL-89-user-ready-markdown-work-card-listings.md)
- TOOL-99 — Escape \*stars\*, back\\slashes, \[brackets\], \`ticks\`, \<tags\> \& a|pipe in a long title that keeps going past a typical terminal width (active) · [`agents.d/work/TOOL-99-escape-fixture.md`](agents.d/work/TOOL-99-escape-fixture.md)
```

Literal output, empty active selection:

```markdown
**Active work cards (0)**

No work cards found.
```

The same all-selection lines, unfenced, render as:

**All work cards (4)**

- TOOL-87 — List work cards (archived) · [`agents.d/work_completed/TOOL-87-list-work-cards.md`](agents.d/work_completed/TOOL-87-list-work-cards.md)
- TOOL-88 — Take the explained card as a task option (active) · [`agents.d/work/TOOL-88-explain-work-card-task-option.md`](agents.d/work/TOOL-88-explain-work-card-task-option.md)
- TOOL-89 — Explore user-ready Markdown for work-card listings (archived) · [`agents.d/work_completed/TOOL-89-user-ready-markdown-work-card-listings.md`](agents.d/work_completed/TOOL-89-user-ready-markdown-work-card-listings.md)
- TOOL-99 — Escape \*stars\*, back\\slashes, \[brackets\], \`ticks\`, \<tags\> \& a|pipe in a long title that keeps going past a typical terminal width (active) · [`agents.d/work/TOOL-99-escape-fixture.md`](agents.d/work/TOOL-99-escape-fixture.md)

The TOOL-99 link is a fixture and does not resolve.

## Constraints and acceptance evidence

- Core, CLI launcher, and Gradle functional coverage assert the exact output contract for active, archived, all, and empty selections. Both adapters produce the shared formatter's output.
- The TOOL-99 fixture title renders literally, including each escaped character and the unescaped `|`. Separate cases cover titles that begin with `#`, `-`, `+`, and `1.`, which must render as text rather than a heading or nested list. Link text and link target are the same workspace-relative path.
- Existing selection, ordering, status-option behavior, and failures remain unchanged. In particular, the last bullet of the `all` listing remains the highest card number, which [the work card checklist](../context/WORK_CHECKLIST.md) relies on.
- `./gradlew check -q --console=plain` validates the behavior change.

## Plan

1. Add failing shared formatter and adapter scenarios for exact output, escaping, empty results, and existing selection options.
2. Replace the shared plain-text presentation with the Markdown formatter; adapters continue to expose the existing status selection options. Update the CLI and Gradle plugin README descriptions, which currently say each card prints on one line with its status.
3. Run the scoped work-card test tasks, then the required root check; dogfood active, archived, and all selections through the CLI and Gradle task.

## Execution Log

- Created as the implementation follow-up to TOOL-89's presentation decision. The maintainer clarified compatibility is not a concern, so Markdown is the default and no presentation option is needed. The maintainer also pointed out that terminal Markdown links are often usable, so each card's path is a link.
- Before implementation, a review replaced status-grouped headings with a single number-ordered list to keep TOOL-87 ordering. It also made the path the link text instead of repeating it, and corrected double-escaped literal samples. This card now owns the output contract and examples.

## Outcome

Pending implementation.
