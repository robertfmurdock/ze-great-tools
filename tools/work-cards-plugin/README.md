# Work Cards Gradle Plugin

Find a card in your team’s Markdown files, read a section, or check which notes link to it.
These tasks leave your cards unchanged. Your team chooses the directories, headings, and
fields that fit its process.

## Apply the plugin in your project

In the root `build.gradle.kts`, replace `<version>` with a Work Cards plugin version
from the Gradle Plugin Portal. Run Gradle with JDK 21.

```kotlin
plugins {
    id("com.zegreatrob.tools.work-cards") version "<version>"
}
```

Run `./gradlew listWorkCards -q --console=plain` from the project root. If your cards
live outside `agents.d/work`, configure the [card layout](#card-layout) first.

The supported interfaces are the Gradle plugin and
the [Work Cards CLI](../../command-line-tools/work-cards-cli/README.md).
The plugin API includes types it exposes, such as `WorkCardListStatus` on the
`listWorkCards` task. The shared `work-cards-core` artifact is an implementation
dependency. Direct use of it as a standalone library is unsupported.

## Give agents the Work Cards skill

To install skills for all participating root plugins at once, use the
[project skill installer](../../README.md#install-project-skills-with-gradle).

From the project root, install the skill for the Gradle tasks in one step.

```shell
./gradlew installWorkCardsSkill
```

This creates missing directories and saves `.agents/skills/work-cards/SKILL.md`.
An identical copy stays untouched. The installer reports the path and whether it changed.

[Codex](https://learn.chatgpt.com/docs/build-skills), [Gemini CLI](https://geminicli.com/docs/cli/skills/)
and [GitHub Copilot](https://docs.github.com/en/copilot/concepts/customizations/agent-skills)
can discover this path. For [Claude Code](https://code.claude.com/docs/en/skills), use
`./gradlew installWorkCardsSkill --target=claude` to write `.claude/skills/work-cards/SKILL.md`.
Register one copy per host. The agent needs permission to run the Gradle wrapper in its shell.

For a custom location, `./gradlew installWorkCardsSkill --target=team/work-cards`
writes `team/work-cards/SKILL.md` under the Gradle project.
Use a relative directory with forward slashes and no `.`, `..` or symbolic links.

Start a fresh session and ask “What’s the goal of ART-7?” using a real ID and heading.
Check that the agent loads `work-cards` and runs just
`./gradlew explainWorkCard --card=ART-7 --section=Goal -q --console=plain`.
For agents without discovery, add this line to your project instructions, adjusting the path as needed.

> For work card requests, read `.agents/skills/work-cards/SKILL.md` and use the project's commands.

`./gradlew showWorkCardsSkill -q --console=plain` still prints Markdown without installing.
After upgrading, compare the proposed skill with your copy.

```shell
./gradlew showWorkCardsSkill -q --console=plain | diff -u .agents/skills/work-cards/SKILL.md -
```

If you want to replace a differing file, run `./gradlew installWorkCardsSkill --force`.
Repeat your target option if you chose another directory.

## Try it in this checkout

Run these commands from the repository root. The build already applies the plugin from
the included `tools` build. You can also use the [standalone CLI](../../command-line-tools/work-cards-cli/README.md).

| What you want to do              | Gradle command                                                               |
|----------------------------------|------------------------------------------------------------------------------|
| See active work                  | `./gradlew listWorkCards -q --console=plain`                                 |
| Find older work                  | `./gradlew listWorkCards --card-status=archived -q --console=plain`          |
| Read a card and follow its links | `./gradlew explainWorkCard --card=TOOL-65 -q --console=plain`                |
| Read just the goal               | `./gradlew explainWorkCard --card=TOOL-65 --section=Goal -q --console=plain` |
| Find links to the card           | `./gradlew findWorkCardReferences --card=TOOL-65 -q --console=plain`         |
| See a worked example             | `./gradlew showWorkCardExample -q --console=plain`                           |
| Suggest the next ID              | `./gradlew nextWorkCardId --prefix=TOOL -q --console=plain`                  |

TOOL-65 is archived. You can still read it by ID. To see how this repository plans and
finishes work, start with the [worked example](../../agents.d/context/WORK_CARD_EXAMPLE.md)
and its [work card process](../../agents.d/context/WORK_CHECKLIST.md).

## Read a card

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

## Incoming links

`findWorkCardReferences` reports incoming links as source path, line number, and normalized
target path with its anchor. It resolves the ID using the configured card directories.
Missing and ambiguous IDs fail just as they do for `explainWorkCard`. If the report says
“No matching Markdown links found,” check other link formats before moving the card.

The search reads `.md` files throughout the workspace, including the configured active and
archived card directories. It skips hidden directories, directories named `build`, and
symbolic links, except that files directly in the configured card directories are included.
Inaccessible directories may be skipped. It recognizes inline Markdown destinations without
spaces or titles, including workspace-root paths (`/docs/card.md`), relative paths, and
anchors. It does not parse reference-style links, HTML links, anchor-only links, or destinations
containing spaces, and it does not decode URL-encoded paths. It scans text rather than parsing Markdown, so
link-shaped text in code or comments can be reported. External URLs are excluded.

The report searches for the selected card's filename in both configured card directories.
This finds stale links after an archive or reopen move that keeps the filename. If you plan to rename the file,
search before moving it and update each reported target. Core callers resolve a card with
`findWorkCard`, then pass the found card to `WorkCardLayout.incomingReferences`.

## List cards and suggest an ID

`listWorkCards` prints a Markdown list with workspace-relative path links. By default,
it lists active cards. Use `--card-status=archived` for archived cards or `--card-status=all`
to see both sets with their status. The selected directories must exist.

`nextWorkCardId` suggests the next ID for an ASCII-letter prefix by scanning filenames in both
configured directories, which must exist and be readable. Prefix matching ignores case; the
output preserves the supplied spelling. Leading zeroes are numeric and duplicate numbers count
once. Empty directories produce number 1. The task fails if the next number exceeds 2147483647.
Concurrent callers can receive the same suggestion. Check the ID again before merging.

## Apply the plugin

The plugin is available from source. If your settings include this repository’s `tools`
build for plugin resolution, apply the plugin in your project’s `build.gradle.kts`.

```kotlin
plugins {
    id("com.zegreatrob.tools.work-cards")
}
```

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

## Fail on warnings

Work Cards tasks print warnings prefixed with `WARNING:`. To fail any Work Cards task
that warns, enable `warningsAsErrors`. The task prints its warnings, then fails without
printing its result. The setting defaults to `false`. The field check keeps its findings
available even when a warning fails the task.

```kotlin
workCards {
    warningsAsErrors.set(true)
}
```

## Check for missing fields

Use a rule to ask for an estimate during `./gradlew check`. Start with `report` to see
what your team would need to fill in. Defining a field alone never enables a check.

```kotlin
workCards {
    field("estimate") {
        frontmatterKey.set("estimate")
        missing.set("Unestimated")
    }
    checkField("estimate") {
        status.set("active")
        onMissing.set("report")
        reason.set("Estimate the work before starting.")
    }
}
```

Run `./gradlew checkWorkCards -q` to see just the findings, even in projects without a
`check` lifecycle task. The plugin connects the rules to the Gradle verification lifecycle
when present. An active card without an estimate produces a line like this one.

```text
CPL-5 — estimate missing. Estimate the work before starting. (agents.d/work/CPL-5-plan.md)
```

Choose a response independently for each rule.

| `onMissing` | Effect |
|-------------|--------|
| `report` | Print the finding. It stays informational even with `warningsAsErrors`. |
| `warn` | Emit a warning. The check fails if `warningsAsErrors` is enabled. |
| `fail` | Fail the check after reporting all findings. |

Choose `active`, `archived` or `all` for `status`. Each rule needs a field name, a status,
a response and a reason. The selected directories must exist. An absent, empty or
whitespace-only value counts as missing. The display fallback never fills in a missing
value. A card that actually contains the fallback text passes.

For a team adopting reviews starting with ART-30, the following rule checks the
`Reviewer:` line under `## Outcome` without requiring changes to older cards.

```kotlin
workCards {
    field("review") {
        section.set("Outcome")
        pattern.set("^Reviewer: (.*)$")
        missing.set("Unknown")
    }
    checkField("review") {
        status.set("archived")
        fromId.set("ART-30")
        onMissing.set("warn")
        reason.set("Name the reviewer.")
    }
}
```

`fromId` includes the stated number and higher numbers with the same case-sensitive
prefix. It includes ART-100 and excludes ART-9 and APP-31. Older IDs stay exempt even
after reopening and archiving again. Omit `fromId` to include every ID in scope. A
nonblank match indicates presence only. The check cannot judge the answer.

For automation, run `./gradlew checkWorkCards --json -q --console=plain`. The JSON array
includes every finding even when the check fails. Quiet mode keeps warnings on stderr.
See the [CLI example and JSON format](../../command-line-tools/work-cards-cli/README.md#check-for-missing-fields).

Remove a `checkField` block to disable that rule and keep the field in listings. With
no rules, the lifecycle skips the task and a direct check reads no card directories.
Listing and explaining cards remain available while you fix omissions.

## Card layout

Name each card `<ID>-<slug>.md`, for example `ART-7-poster.md`. An ID uses ASCII letters, a
hyphen, and digits. Keep cards directly inside their active or archived directory. By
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

Card lookup ignores case and reports the ID as the file name spells it.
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

Field extraction looks for the exact second-level heading, such as `## Time`. It stops at
the next `## ` heading. On the last matching line it reports the first capture group, or
the whole match if there are no groups. Use `explainWorkCard --section` to read a section
at any heading level.

| Setting          | Meaning                                                            |
|------------------|--------------------------------------------------------------------|
| `frontmatterKey` | Top-level frontmatter key to read; set instead of section patterns |
| `section`        | Text of the `## ` heading whose lines are searched                 |
| `pattern`        | Regular expression matched against each line; `(?i)` ignores case  |
| `missing`        | Text reported when the card has no value                           |

Set `missing` for every field and choose one source, either `frontmatterKey` or the pair
`section` and `pattern`. The listing shows field values after the title in declaration order.

```markdown
- CPL-5 — Reduce test runtime · 2 hours · #123 · [`agents.d/work/CPL-5-card.md`](agents.d/work/CPL-5-card.md)
```

### Filter by a field

After configuring the `estimate` field, try
`./gradlew listWorkCards --filter-field=estimate --filter-value='2 hours' -q --console=plain`.

To filter a listing, provide both `--filter-field` and `--filter-value`. The field name must
identify exactly one configured field. Field names are case-sensitive. By default, extracted values
must match exactly, including case. Cards with no extracted value never match, even when the requested value equals the
`missing`
display text. Unknown or duplicate field names and incomplete filters fail the task. A filter
with no matches prints the usual empty report. Filtering applies within the selected status and
retains all configured fields in the output. Core callers pass `WorkCardFilter` to
`listWorkCards`.

For a numeric comparison, add `--filter-operator`. For example, with a configured numeric
`size` field, run `./gradlew listWorkCards --filter-field=size --filter-operator=lt --filter-value=5`.
Core callers can pass `WorkCardFilter("size", "5", operator = "lt")`.

Use `lt` (<), `lte` (≤), `gt` (>), or `gte` (≥). Both operands accept an optional sign (`+` or `-`), one or more ASCII
digits and an optional decimal point followed by one or
more digits. Comparisons are exact, so `+02.00` equals `2` and is less than `10`.
Invalid operators and thresholds fail the request. Missing and nonnumeric values never match.
For `2 hours`, capture just the digits with a section pattern such as `([0-9]+) hours`
or store the number in frontmatter. The filter does no unit conversion.

A listing uses the first `# ` title after frontmatter. If the card has no title, the listing uses its filename.

### Sort work cards

Choose the cards with `--card-status` and the order with `--sort`.

```shell
./gradlew listWorkCards --card-status=archived --sort=created -q --console=plain
./gradlew listWorkCards --card-status=archived --sort=entered --limit=5 -q --console=plain
./gradlew listWorkCards --card-status=all --sort=field:done --direction=oldest -q --console=plain
```

The second command shows the first five matching cards after filtering and
sorting. Use a positive integer for `--limit`. The heading keeps the total
match count and says when rows were omitted. Use `--limit=all` for the full
list (the default).

The default `id` order uses numeric IDs. Both `id` and `field:NAME` work without Git.
Date sorts default to `--direction=newest`. They order matching cards across both
statuses together. Ties use numeric ID, full ID, status and path. Missing dates
come last in either direction, marked with the sort key and `unknown`.

- `created` dates the first appearance of a permanent filename ID in either directory.
  A card can start in the archive. Moving in from elsewhere counts as an appearance.
- `entered` dates the start of the current stay in the current status. Reopening,
  returning to the archive or returning after an absence starts a new stay.
  The original creation date survives a gap. Edits and renames that keep the ID
  and status preserve both dates.
- `field:NAME` reads a [configured field](#card-fields) before display defaults.
  Use `YYYY-MM-DD` at midnight UTC or `YYYY-MM-DDTHH:mm:ssZ`. Invalid dates are unknown.

Git sorts use local first-parent history in commit order and compare committer
timestamps. A branch addition first visible at merge dates to that merge. The
lookup reads both directories together without fetching. Shallow or unavailable
history and IDs duplicated in the working tree or any first-parent snapshot give
unknown dates. An uncommitted new ID has neither date. An uncommitted status
change retains known creation but has no entry date until committed. Uncommitted
edits and same-status renames preserve known dates.

In a shallow checkout, a listing that needs Git dates warns once.
The affected dates stay unknown and cards appear in ID order. Run `git fetch --unshallow` against
a complete remote and repeat the listing, or use `--sort=field:done` if
your project records a date in a configured `done` field.

### Order by completion

Version 6 will remove `--completion` and the `listWorkCards` task's `completion` property.
On 5.x, replace `--completion=git` with `--sort=entered` and
`--completion=field:done` with `--sort=field:done`. In task configuration, replace
`completion.set("git")` with `sort.set("entered")` or use `sort.set("field:done")`.
Both sorts also date active cards. Use `--card-status=archived` to exclude them.
Renaming a file within the archive resets the legacy Git date but preserves the entry date.

To see recent archive commits first, run the following command.

```shell
./gradlew listWorkCards --card-status=archived --sort=entered -q --console=plain
```

If you record completion dates in a [configured field](#card-fields) named `done`,
you can list the earliest dates first.

```shell
./gradlew listWorkCards --card-status=archived --sort=field:done --direction=oldest -q --console=plain
```

Without either selector, cards keep their numeric ID order. With either source, the
default direction is `newest`. Filtering runs before ordering. Ties keep numeric ID,
full ID and status order, then path.

- **Field** reads the extracted value from frontmatter or a section pattern without
  consulting Git. Use exactly `YYYY-MM-DD` (midnight UTC) or `YYYY-MM-DDTHH:mm:ssZ`
  (UTC, 24-hour clock), for example `2026-12-16T17:03:00Z`. Missing values, invalid
  dates and display placeholders supply no date. An uncommitted card can have a valid date.
- **Legacy Git ordering** (`--completion=git` in 5.x) uses the committer time of the latest addition of the current
  archive path
  along HEAD's first-parent chain. A merge counts when the path enters that chain.
  Moving a card into the archive, re-archiving it or renaming it within the archive
  adds a path. Editing it in place keeps the previous time. This is a proxy for completion.
  Rewriting history can change the result. Git reads local history only and ignores
  uncommitted changes. New paths and paths deleted at HEAD have no time. Shallow
  repositories, failed reads and Git versions without `--no-lazy-fetch` yield no times.

Cards without a time always come last. The legacy `--completion` selector marks every active card
as `completion unknown` in `active` and `all`.
Neither source falls back to the other.
