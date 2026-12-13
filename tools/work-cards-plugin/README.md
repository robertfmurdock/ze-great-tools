# Work Cards Gradle Plugin

Print a work card with numbered lines and the local files it links to. Use the report as the
starting point for a card walkthrough or handoff. The task only reads the card files, so it
schedules no build or test tasks.

The work card tooling helps people and agents consistently engage with work tracked in Git.
It supports configurable card layouts and metadata while leaving each repository to choose how
work is planned, carried out, and completed. This repository's own
[work card process](../../agents.d/context/WORK_CHECKLIST.md) is one way to use the tooling,
not a required process for other repositories.

The plugin is not published yet. In this repository, the root build applies it from the
`tools` included build. The [Work Cards CLI](../../command-line-tools/work-cards-cli/README.md)
prints the same report without Gradle.

## Use

```kotlin
plugins {
    id("com.zegreatrob.tools.work-cards")
}
```

```shell
./gradlew explainWorkCard --card=TOOL-65 -q --console=plain
./gradlew explainWorkCard --card=TOOL-65 --section=Goal -q --console=plain
./gradlew findWorkCardReferences --card=TOOL-65 -q --console=plain
./gradlew listWorkCards -q --console=plain
./gradlew listWorkCards --card-status=archived -q --console=plain
./gradlew listWorkCards --filter-field=estimate --filter-value='2 hours' -q --console=plain
./gradlew nextWorkCardId --prefix=TOOL -q --console=plain
```

The report starts with the card ID, its status, and its path relative to the project
directory. Then it lists the card's numbered lines. When the card has local Markdown links, it
adds each link's card line and target path, including any `#anchor`. External URLs, absolute
paths, and links outside the project directory are left out.

Use `--section="Execution Log"` to read one section. The task matches the full heading text
without regard to case or surrounding whitespace. Use the text without the opening or optional
closing hashes. Headings can start with one to six hashes after up to three spaces.
The task ignores headings inside backtick or tilde code fences.

The report includes the heading and all subsections up to the next heading of the same or a
higher level, or the end of the card. It keeps the original line numbers and lists only links
from those lines. A blank, missing, or ambiguous section name fails the task. For repeated
headings, the error lists the matching line numbers. Omit `--section` to read the whole card.

A missing, malformed, or ambiguous ID fails the task with a message naming the problem.

`findWorkCardReferences` reports incoming links as source path, line number, and normalized
target path with its anchor. It resolves the ID using the configured card directories first;
missing and ambiguous IDs fail just as they do for `explainWorkCard`. An empty report names
the card but cannot establish that every reference has been found.

The search reads `.md` files throughout the workspace, including the configured active and
archived card directories. It skips hidden directories, directories named `build`, and
symbolic links, except that files directly in the configured card directories are included.
Inaccessible directories may be skipped. It recognizes inline Markdown destinations without
spaces or titles, including workspace-root paths (`/docs/card.md`), relative paths, and
anchors. It does not parse reference-style links, HTML links, anchor-only links, or destinations
containing spaces, and it does not decode URL-encoded paths. It scans text rather than parsing Markdown, so
link-shaped text in code or comments can be reported. External URLs are excluded.

The report searches for the selected card's filename in both configured card directories.
This finds stale links after an archive or reopen move that keeps the filename. Search before
moving if the filename will change, and update each reported target; renamed files and links
outside the stated search scope need a separate search. Core callers resolve a card with
`findWorkCard`, then pass the found card to `WorkCardLayout.incomingReferences`.

`listWorkCards` prints a Markdown list with workspace-relative path links. The `all` selection includes each card's
status.
It lists active cards by default; `--card-status=archived` lists archived cards and
`--card-status=all` lists both directories. The selected status directory must exist.

`nextWorkCardId` suggests the next ID for an ASCII-letter prefix by scanning filenames in both
configured directories, which must exist and be readable. Prefix matching ignores case; the
output preserves the supplied spelling. Leading zeroes are numeric and duplicate numbers count
once. Empty directories produce number 1; the task fails if the next number exceeds 2147483647.
The result is a suggestion, not a reservation: concurrent callers can receive the same ID.

## Repository example

Run `./gradlew showWorkCardExample -q --console=plain` to print the project’s example card.
Choose a file relative to the project directory and link to your process from the example.

```kotlin
workCards {
    exampleFile.set("docs/example.md")
}
```

The task prints the Markdown without scanning cards or interpreting headings. It fails if
the setting is absent, the path is absolute or leaves the project, or the file cannot be read.
The core function `workCardExample(workspace: File, exampleFile: String?)` returns the text
without the final line ending and throws `IllegalArgumentException` for these failures.

## Card layout

A card is a `<ID>-<slug>.md` file, where the ID is a prefix and a number such as `TOOL-65`. By
default, cards are in `agents.d/work` (active) and `agents.d/work_completed` (archived),
relative to the applying project directory. Configure another layout in the `workCards`
extension:

```kotlin
workCards {
    activeDirectory.set("docs/cards")
    archivedDirectory.set("docs/cards/done")
}
```

| Setting             | Default                   | Meaning                                      |
|---------------------|---------------------------|----------------------------------------------|
| `activeDirectory`   | `agents.d/work`           | Project-relative directory of active cards   |
| `archivedDirectory` | `agents.d/work_completed` | Project-relative directory of archived cards |

IDs are matched without regard to case, and the report spells the ID as the file name does.
An ID found more than once is reported as ambiguous.

## Card fields

`listWorkCards` can report values that a repository records in its cards, such as an estimate
or an issue. Declare each field in the `workCards` extension. A field reads either a
frontmatter key or a pattern in a section.

### Frontmatter keys

For cards that start with a YAML frontmatter block:

```markdown
---
estimate: 2 hours
issue: "#123"
---

# CPL-5 — Reduce test runtime
```

```kotlin
workCards {
    field("estimate") {
        frontmatterKey.set("estimate")
        missing.set("No estimate recorded")
    }
    field("issue") {
        frontmatterKey.set("issue")
        missing.set("No issue")
    }
}
```

The field reports the value of the top-level `key: value` line in the leading `---` block,
without surrounding quotes. Nested keys, multi-line values, and lists are not read. A card
without the block, or with the key absent or empty, reports `missing`. Titles are read after
the block, so YAML comments are not mistaken for headings.

### Section patterns

For values written in the card body, such as the last estimate in a `## Time` section:

```kotlin
workCards {
    field("estimate") {
        section.set("Time")
        pattern.set("""(?i)^\s*(?:-\s+)?\*\*(?:(?:Initial|Revised) )?(?:remaining-work )?estimate\b[^:]*:\s*(?:\*\*\s*)?(\d+\s+(?:hours?|days?|weeks?))\b""")
        missing.set("No estimate recorded")
    }
}
```

The field reports the pattern's first capture group, or the whole match when it has no group,
from the last matching line between the `## ` heading and the next `## ` heading.

| Setting          | Meaning                                                            |
|------------------|--------------------------------------------------------------------|
| `frontmatterKey` | Top-level frontmatter key to read; set instead of section patterns |
| `section`        | Text of the `## ` heading whose lines are searched                 |
| `pattern`        | Regular expression matched against each line; `(?i)` ignores case  |
| `missing`        | Text reported when the card has no value                           |

Set either `frontmatterKey`, or both `section` and `pattern`; any other combination fails the
task. Fields appear after the title in declaration order:

```markdown
- CPL-5 — Reduce test runtime · 2 hours · #123 · [`agents.d/work/CPL-5-card.md`](agents.d/work/CPL-5-card.md)
```

To filter a listing, provide both `--filter-field` and `--filter-value`. The field name must
identify exactly one configured field. Names and extracted values match exactly, including case;
cards with no extracted value never match, even when the requested value equals the `missing`
display text. Unknown or duplicate field names and incomplete filters fail the task. A filter
with no matches prints the usual empty report. Filtering applies within the selected status and
retains all configured fields in the output. Core callers pass `WorkCardFilter` to
`listWorkCards`.

The plugin documents only what it reads: card file names, the `# ` title, local Markdown links,
and configured fields. Each repository owns its own card protocol.
