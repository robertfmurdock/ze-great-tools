# Work Cards CLI

Read one section of a Markdown task card, even in another checkout. Substitute the project's
ticket ID, heading and workspace path. Without `.work-cards`, the default directories are
`agents.d/work` and `agents.d/work_completed` under the workspace.

With Node.js 23+ (`node --version`), check the project launcher against the lockfile before use.
If the versions differ, check the installed command's help before using newer options.

```sh
./node_modules/.bin/work-cards --version
./node_modules/.bin/work-cards explain ART-7 --section Goal --workspace /path/to/project
```

If absent, npm can download this pinned example into its cache without adding a project dependency.
Alternatively use the [Java 21 distribution](#install-the-jvm-cli).

```sh
npx --package=@continuous-excellence/work-cards@5.29.0 work-cards explain ART-7 --section Goal --workspace /path/to/project
```

Read the section on stdout and diagnostics on stderr. If the card is missing, check the workspace
and directory settings with `work-cards explain --help`. For repeated lookups,
[install the agent skill](#give-agents-the-work-cards-skill).

## Install the JVM CLI

Open `cli-downloads.md` on the latest [GitHub release](https://github.com/robertfmurdock/ze-great-tools/releases).
Follow the links for `work-cards-<version>.zip` and its checksum, even if they point to an older tag.
For earlier releases, choose a tag that includes the ZIP. Download the ZIP and its `.sha256` file. Compare the
SHA-256 digest of the ZIP with the value in that file before extracting it.

With Java 21 on your path, add the extracted `bin` directory to your path. For example,
from the directory where you extracted the ZIP, replace `<version>` with the Work Cards version.

```shell
export PATH="$PWD/work-cards-<version>/bin:$PATH"
work-cards list --workspace /path/to/project
```

On Windows, use `bin\work-cards.bat`. Keep the adjacent `lib` directory in place.
Use a [settings file](#settings-file) for your team's layout and
[`--field`](#list-and-select-cards) to show estimates or other metadata.

## Install from npm

With Node.js 23 or later and npm, install the CLI and list the active cards in your project.

```shell
npm install --global @continuous-excellence/work-cards
work-cards list
```

## Install a local Node.js build

To try a checkout before release, run these commands from the repository root.

```shell
./gradlew :command-line-tools:work-cards-cli:jsCliTar -q --console=plain
npm install --prefix "$HOME/.local/work-cards" ./command-line-tools/work-cards-cli/build/distributions/work-cards-js.tgz
export PATH="$HOME/.local/work-cards/node_modules/.bin:$PATH"
work-cards --help
work-cards list
```

The installed command needs only Node.js. You can copy the tarball to another machine
and install it there.

Both launchers read UTF-8 files and use the same settings. For section fields, use patterns
accepted by both Java and JavaScript. A leading `(?i)` enables case-insensitive matching
on both. Other Java-specific syntax, such as `\Q...\E`, and regex error messages can differ.

## Give agents the Work Cards skill

For a project that might use either the CLI or Gradle, copy
`skills/work-cards/SKILL.md` from [the Tools repository](https://github.com/robertfmurdock/ze-great-tools)
to `.agents/skills/work-cards/SKILL.md`.
The portable entry reads instructions from the installed launcher. Install only
one entry per host. The CLI export below already includes its commands.

From the project root, install the skill for the CLI in one step.

```shell
work-cards skill --install
```

This creates missing directories and saves `.agents/skills/work-cards/SKILL.md`.
An identical copy stays untouched. The installer reports the path and whether it changed.

[Codex](https://learn.chatgpt.com/docs/build-skills), [Gemini CLI](https://geminicli.com/docs/cli/skills/)
and [GitHub Copilot](https://docs.github.com/en/copilot/concepts/customizations/agent-skills)
can discover this path. For [Claude Code](https://code.claude.com/docs/en/skills), use
`work-cards skill --install=claude` to write `.claude/skills/work-cards/SKILL.md`.
Register one copy per host. The agent needs permission to run the CLI in its shell.

For a custom location, `work-cards skill --install=team/work-cards`
writes `team/work-cards/SKILL.md` under the current directory.
Use a relative directory with forward slashes and no `.`, `..` or symbolic links.

Start a fresh session and ask “What’s the goal of ART-7?” using a real ID and heading.
Check that the agent loads `work-cards` and runs just
`work-cards explain ART-7 --section Goal`.
For agents without discovery, add this line to your project instructions, adjusting the path as needed.

> For work card requests, read `.agents/skills/work-cards/SKILL.md` and use the project's commands.

`work-cards skill` still prints Markdown without installing.
After upgrading, compare the proposed skill with your copy.

```shell
work-cards skill --format markdown | diff -u .agents/skills/work-cards/SKILL.md -
```

If you want to replace a differing file, run `work-cards skill --install --force`.
Repeat your target option if you chose another directory.

## Try it in this checkout

The CLI is available from source. Run these commands from the repository root to build it
and put the launcher on your current shell’s path.

```shell
./gradlew :command-line-tools:work-cards-cli:installJvmDist -q --console=plain
export PATH="$PWD/command-line-tools/work-cards-cli/build/install/work-cards/bin:$PATH"
work-cards list
work-cards explain TOOL-65 --section Goal
work-cards references TOOL-65
work-cards example
work-cards next --prefix TOOL
```

`work-cards references TOOL-65` searches for links **to** TOOL-65. To see links **from**
the card, run `work-cards explain TOOL-65`. TOOL-65 is archived, so it is available by ID
even though it does not appear in the active list.

## Use your own cards

Run `work-cards list --workspace /path/to/project` from any directory. The workspace defaults
to the current directory. A file such as `agents.d/work/ART-7-poster.md` gives you the ID
`ART-7`. The [card layout](../../tools/work-cards-plugin/README.md#card-layout) and
[settings file](#settings-file) show how to use other directories. Each command accepts
`--help` after its name.

Reports go to standard output. A missing, malformed, or ambiguous ID produces a message
on standard error and exit status 1.
`work-cards references TOOL-65` reports incoming links with the same search scope and move
workflow as the [Gradle plugin](../../tools/work-cards-plugin/README.md#incoming-links).

Use `work-cards explain TOOL-65 --section "Execution Log"` to read a heading and its
subsections with only their local references. The name must match one
complete heading, ignoring case and surrounding whitespace. Blank, missing, and repeated
names produce an error on standard error and exit status 1. The flag overrides the top-level
`section` key in `.work-cards`. Omit both to read the whole card.

## Choose an output format

`list`, `explain`, `example` and `skill` default to `--format auto`. They render Markdown
in a terminal and preserve the source when you pipe or redirect output. To change the
workspace default, set `"format": "rendered"` or `"format": "markdown"` in `.work-cards`.
An explicit flag overrides that setting. Skill installation always writes Markdown source.

Use `markdown` to see original line numbers in an explanation or `rendered` to send
formatted text to a pager. Local references keep their source line numbers in both modes.

```shell
work-cards explain TOOL-65 --format markdown
work-cards list --format rendered | less
```

## Repository example

Run `work-cards example` to print the example selected by the workspace. Set `exampleFile`
in `.work-cards` or override it with `work-cards example --example-file docs/example.md`.
Paths are relative to the root selected by `--workspace`. If the setting is absent, the path leaves the workspace,
or the file cannot be read, the command reports the problem on standard error and exits with status 1.

## List and select cards

| Option                       | Default                   | Meaning                                        |
|------------------------------|---------------------------|------------------------------------------------|
| `--workspace <dir>`          | current directory         | Root for card directories and reported paths   |
| `--active-directory <dir>`   | `agents.d/work`           | Workspace-relative directory of active cards   |
| `--archived-directory <dir>` | `agents.d/work_completed` | Workspace-relative directory of archived cards |

`work-cards list` shows workspace-relative paths. Markdown source links to each card. By default, it
lists active cards. Use `--status archived` for archived cards or `--status all` to see both
sets with their status. The selected directories must exist. Use `--active-directory` and `--archived-directory`
to override them for `list`, `explain`, `references`, or `next`.

| Option                   | Default  | Meaning                                             |
|--------------------------|----------|-----------------------------------------------------|
| `--status <name>`        | `active` | Cards to list: `active`, `archived`, `all`          |
| `--limit <N>`            | `all`    | First N matches after filtering and sorting         |
| `--field <json>`         | none     | Field to report after each title; repeatable        |
| `--filter-field <name>`  | none     | Configured field to filter                          |
| `--filter-value <value>` | none     | Exact text or decimal threshold                     |
| `--filter-operator <op>` | none     | Numeric comparison using `lt`, `lte`, `gt` or `gte` |

Each `--field` is a JSON object with a `name`, the `missing` text, and either a
`frontmatterKey`, or a `section` and `pattern`. The
[plugin's card fields](../../tools/work-cards-plugin/README.md#card-fields) describe how values
are read.

```shell
work-cards list --field '{"name": "estimate", "frontmatterKey": "estimate", "missing": "No estimate"}'
work-cards list --field '{"name": "estimate", "frontmatterKey": "estimate", "missing": "No estimate"}' --filter-field estimate --filter-value '2 hours'
work-cards list --field '{"name":"size","frontmatterKey":"size","missing":"?"}' --filter-field size --filter-operator lt --filter-value 5
```

Supply `--filter-field` and `--filter-value` together. Omit `--filter-operator` for exact,
case-sensitive text matching. The last example selects sizes below 5. In `.work-cards`,
use `"filterField": "size", "filterOperator": "lt", "filterValue": "5"`. Flags override
the corresponding settings. Use a string to preserve the exact decimal digits. Matching, missing values, errors, and
empty results follow the
[plugin's field filtering rules](../../tools/work-cards-plugin/README.md#filter-by-a-field).

### Sort work cards

```shell
work-cards list --status=archived --sort=created
work-cards list --status=archived --sort=entered --limit=5
work-cards list --status=all --field '{"name":"done","frontmatterKey":"done","missing":"?"}' --sort=field:done --direction=oldest
```

The second command shows up to five recent archive entries. Use a positive
integer for `--limit` or set `"limit": 5` in `.work-cards`. The heading keeps
the total match count and says when rows were omitted. Use `--limit=all`
for the full list.

Use `id` for the default numeric order, `created` for first appearance,
`entered` for the start of the current status or `field:NAME` for a configured
UTC date. Date sorts default to newest first. Unknown dates come last.
See [sorting rules](../../tools/work-cards-plugin/README.md#sort-work-cards)
for Git history, missing dates and ties.

In a shallow checkout, a listing that needs Git dates warns once
on stderr, keeping the report on stdout. The affected dates stay
unknown and cards appear in ID order. Run `git fetch --unshallow` against
a complete remote and repeat the listing, or use `--sort=field:done` if
your project records a date in a configured `done` field.

Save defaults in `.work-cards` with `{"status":"archived","sort":"entered","direction":"newest"}`.
An explicit `--sort` overrides the configured sort. Date sorts inherit the configured
direction unless you pass `--direction`. Use `--sort=id` to ignore both settings.

### Order by completion

Version 6 removes `--completion`. A `completion` key in `.work-cards` stops the
listing with migration advice even if you pass `--sort` explicitly.
When upgrading from 5.x, replace `--completion=git` with `--sort=entered` and
`--completion=field:done` with `--sort=field:done`. In settings, replace
`"completion":"git"` with `"sort":"entered"` or move `"field:done"` to the `sort` key.
Both sorts also date active cards. Use `--status=archived` to exclude them.
Renaming a file within the archive resets the legacy Git date but preserves the entry date.

```shell
work-cards list --status archived --sort entered
work-cards list --status archived --field '{"name":"done","frontmatterKey":"done","missing":"?"}' --sort field:done --direction oldest
```

Omit the sort setting and flag for numeric ID order. Choose `entered` for the latest move into the archive
or `field:NAME` for a UTC date such as `2026-12-16` or `2026-12-16T17:03:00Z`.
Both default to newest first and place unknown dates last.
See [completion ordering](../../tools/work-cards-plugin/README.md#order-by-completion)
for date syntax, first-parent history and shallow clone limitations.

## Check for missing fields

Run `work-cards check` to check only the rules you choose. For a one-time report on
active estimates, use the same field definition as `list` and add a rule by name.

```shell
work-cards check --field '{"name":"estimate","frontmatterKey":"estimate","missing":"Unestimated"}' \
  --rule '{"field":"estimate","onMissing":"report","status":"active","reason":"Estimate the work before starting."}'
```

To check archived reviews starting at ART-30, put this in `.work-cards`.

```json
{
  "fields": [
    {"name":"review","section":"Outcome","pattern":"^Reviewer: (.*)$","missing":"Unknown"}
  ],
  "rules": [
    {"field":"review","onMissing":"warn","status":"archived","fromId":"ART-30","reason":"Name the reviewer."}
  ]
}
```

Run `work-cards check --json` for machine-readable findings. For example, an archived
ART-30 with a blank reviewer under `## Outcome` produces this array on stdout.

```json
[{"id":"ART-30","path":"agents.d/work_completed/ART-30-plan.md","field":"review","reason":"Name the reviewer.","response":"warn"}]
```

Use `report` for information, `warn` to follow `warningsAsErrors`, or `fail` to require the
field. A failed check exits with status 1 after reporting all findings. Warnings go
to stderr. JSON includes them even on failure. Set `"json": true` to save this format
or use `--json=false` for text. A clean JSON report is `[]`.

Each rule selects `active`, `archived` or `all` independently of listing options.
The optional `fromId` compares numbers within the exact prefix. ART-100 qualifies,
ART-9 and APP-31 do not. Reopening a card does not change its number. Blank and absent
values are missing even when the listing displays a fallback.
See [field checks in Gradle](../../tools/work-cards-plugin/README.md#check-for-missing-fields)
for the same rules in a build.

Repeat `--field` or `--rule` to supply several definitions. Each replaces its corresponding
array as a group. Remove the rule to stop checking a field. With no rules, the check
reads no card directories. Rules never gate `list` or `explain`.

## Suggest an ID

`work-cards next --prefix TOOL` checks both card directories and suggests the next number.
Both directories must exist and be readable. Set `prefix` in the settings file to reuse it.
The suggestion does not reserve an ID. Check again before merging concurrent work.

## Fail on warnings

Commands print warnings on stderr. Add `--warnings-as-errors=true` to any command, or set
`"warningsAsErrors": true` in `.work-cards`, to exit with status 1 after printing the
warnings. Only `check` keeps its report when warnings escalate. The default is `false`,
and the flag overrides the file.

## Settings file

Skill installation and replacement require explicit command-line options.
Report options except `--workspace` can also come from a `.work-cards` JSON file in the
workspace. Keys are the option names in camel case, with two plural keys. Use `fields`
for the `--field` objects and `rules` for the `--rule` objects.
An option given on the command line replaces the file's value.

```json
{
  "activeDirectory": "docs/cards",
  "exampleFile": "docs/example.md",
  "fields": [
    {
      "name": "estimate",
      "frontmatterKey": "estimate",
      "missing": "No estimate"
    },
    {
      "name": "latest",
      "section": "Time",
      "pattern": "Estimate: (\\d+ hours)",
      "missing": "No estimate"
    }
  ]
}
```

Invalid JSON in the settings file produces an error on stderr and exit status 1.
Commands that read fields also reject a field that names both sources or neither.
With no rules, `check` skips field validation.
