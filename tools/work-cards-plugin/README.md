# Work Cards Gradle Plugin

Print a work card with numbered lines and the local files it links to. Use the report as the
starting point for a card walkthrough or handoff. The task only reads the card files, so it
schedules no build or test tasks.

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
./gradlew listWorkCards -q --console=plain
./gradlew listWorkCards --card-status=archived -q --console=plain
```

The report starts with the card ID, its status, and its path relative to the project
directory. Then it lists the card's numbered lines. When the card has local Markdown links, it
adds each link's card line and target path, including any `#anchor`. External URLs, absolute
paths, and links outside the project directory are left out.

A missing, malformed, or ambiguous ID fails the task with a message naming the problem.

`listWorkCards` prints a Markdown list with workspace-relative path links. The `all` selection includes each card's
status.
It lists active cards by default; `--card-status=archived` lists archived cards and
`--card-status=all` lists both directories. The selected status directory must exist.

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

`listWorkCards` can report values that a repository records in its cards, such as a latest
estimate. Declare each field in the `workCards` extension:

```kotlin
workCards {
    field("estimate") {
        section.set("Time")
        pattern.set("""(?i)^\s*(?:-\s+)?\*\*(?:(?:Initial|Revised) )?(?:remaining-work )?estimate\b[^:]*:\s*(?:\*\*\s*)?(\d+\s+(?:hours?|days?|weeks?))\b""")
        missing.set("No estimate recorded")
    }
}
```

| Setting   | Meaning                                                                          |
|-----------|----------------------------------------------------------------------------------|
| `section` | Text of the `## ` heading whose lines are searched, up to the next `## ` heading |
| `pattern` | Regular expression matched against each line; use `(?i)` to ignore case          |
| `missing` | Text reported when no line in the section matches                                |

Each listed card shows the pattern's first capture group, or the whole match when it has no
group, from the last matching line in the section. Fields appear after the title in
declaration order:

```markdown
- CPL-5 — Reduce test runtime · 3 days · [`agents.d/work/CPL-5-card.md`](agents.d/work/CPL-5-card.md)
```

The plugin documents only what it reads: card file names, the `# ` title, local Markdown links,
and configured fields. Each repository owns its own card protocol.
