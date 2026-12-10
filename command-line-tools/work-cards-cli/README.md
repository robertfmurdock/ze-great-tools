# Work Cards CLI

Print a work card with numbered lines and the local files it links to, without running Gradle.
The CLI produces the same report as the
[Work Cards Gradle plugin](../../tools/work-cards-plugin/README.md), which also describes the
report and the default card layout.

The CLI is not published yet. Build and install it from this repository:

```shell
./gradlew :command-line-tools:work-cards-cli:installDist -q --console=plain
command-line-tools/work-cards-cli/build/install/work-cards/bin/work-cards explain TOOL-65
command-line-tools/work-cards-cli/build/install/work-cards/bin/work-cards list
```

By default, the current directory is the workspace. The report goes to standard output. A
missing, malformed, or ambiguous ID prints a message to standard error and exits with status 1.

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

| Option            | Default  | Meaning                                    |
|-------------------|----------|--------------------------------------------|
| `--status <name>` | `active` | Cards to list: `active`, `archived`, `all` |
