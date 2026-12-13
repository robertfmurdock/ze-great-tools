# Work Cards CLI

Print a work card with numbered lines and the local files it links to, without running Gradle.
The CLI produces the same report as the
[Work Cards Gradle plugin](../../tools/work-cards-plugin/README.md), which also describes the
report and the default card layout.

The CLI is not published yet. Build and install it from this repository:

```shell
./gradlew :command-line-tools:work-cards-cli:installDist -q --console=plain
command-line-tools/work-cards-cli/build/install/work-cards/bin/work-cards explain TOOL-65
command-line-tools/work-cards-cli/build/install/work-cards/bin/work-cards references TOOL-65
command-line-tools/work-cards-cli/build/install/work-cards/bin/work-cards list
command-line-tools/work-cards-cli/build/install/work-cards/bin/work-cards next --prefix TOOL
```

By default, the current directory is the workspace. The report goes to standard output. A
missing, malformed, or ambiguous ID prints a message to standard error and exits with status 1.
`work-cards references TOOL-65` reports incoming links with the same search scope and move
workflow as the plugin's `findWorkCardReferences` task.

Use `work-cards explain TOOL-65 --section "Execution Log"` to read a heading and its
subsections with original line numbers and only their local links. The name must match one
complete heading, ignoring case and surrounding whitespace. Blank, missing, and repeated
names produce an error on standard error and exit status 1. The flag overrides the top-level
`section` key in `.work-cards`. Omit both to read the whole card.

## Repository example

Run `work-cards example` to print the example selected by the workspace. Set `exampleFile`
in `.work-cards` or override it with `work-cards example --example-file docs/example.md`.
Paths are relative to the root selected by `--workspace`. The command prints the Markdown
without interpreting its structure. If the setting is absent, the path leaves the workspace,
or the file cannot be read, the command reports the problem on standard error and exits with status 1.

## Options

| Option                       | Default                   | Meaning                                        |
|------------------------------|---------------------------|------------------------------------------------|
| `--workspace <dir>`          | current directory         | Root for card directories and reported paths   |
| `--active-directory <dir>`   | `agents.d/work`           | Workspace-relative directory of active cards   |
| `--archived-directory <dir>` | `agents.d/work_completed` | Workspace-relative directory of archived cards |

`work-cards list` prints a Markdown list with workspace-relative path links. The `all` selection includes each card's
status.
Active cards are the default. Select `--status archived` or `--status all` to include archived
cards. The selected directories must exist.

`work-cards next --prefix TOOL` prints a suggested ID. It uses both configured directories and
the same matching, validation, and concurrency rules as the plugin's `nextWorkCardId` task.
The prefix can also be supplied as `prefix` in the settings file.

| Option                   | Default  | Meaning                                      |
|--------------------------|----------|----------------------------------------------|
| `--status <name>`        | `active` | Cards to list: `active`, `archived`, `all`   |
| `--field <json>`         | none     | Field to report after each title; repeatable |
| `--filter-field <name>`  | none     | Configured field to filter                   |
| `--filter-value <value>` | none     | Exact extracted value to match               |

Each `--field` is a JSON object with a `name`, the `missing` text, and either a
`frontmatterKey`, or a `section` and `pattern`. The
[plugin's card fields](../../tools/work-cards-plugin/README.md#card-fields) describe how values
are read.

```shell
work-cards list --field '{"name": "estimate", "frontmatterKey": "estimate", "missing": "No estimate"}'
work-cards list --field '{"name": "estimate", "frontmatterKey": "estimate", "missing": "No estimate"}' --filter-field estimate --filter-value '2 hours'
```

Provide both filter options. Matching, missing values, errors, and empty results follow the
[plugin's field filtering rules](../../tools/work-cards-plugin/README.md#card-fields).

## Settings file

Every option except `--workspace` can also come from a `.work-cards` JSON file in the
workspace. Keys are the option names in camel case, and `fields` holds the `--field` objects.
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

A file that is not valid JSON, or a field that names both or neither source, prints a message
to standard error and exits with status 1.
