# Work Cards CLI

Print a work card with numbered lines and the local files it links to, without running Gradle.
The CLI produces the same report as the
[Work Cards Gradle plugin](../../tools/work-cards-plugin/README.md), which also describes the
report and the default card layout.

The CLI is not published yet. Build and install it from this repository:

```shell
./gradlew :command-line-tools:work-cards-cli:installDist -q --console=plain
command-line-tools/work-cards-cli/build/install/work-cards/bin/work-cards explain TOOL-65
```

By default, the current directory is the workspace. The report goes to standard output. A
missing, malformed, or ambiguous ID prints a message to standard error and exits with status 1.

## Options

| Option                       | Default                   | Meaning                                              |
|------------------------------|---------------------------|------------------------------------------------------|
| `--workspace <dir>`          | current directory         | Root for card directories and reported paths         |
| `--active-directory <dir>`   | `agents.d/work`           | Workspace-relative directory of active cards         |
| `--archived-directory <dir>` | `agents.d/work_completed` | Workspace-relative directory of archived cards       |
| `--id-prefix <prefix>`       | `TOOL`                    | Canonical ID prefix; reports use `<prefix>-<number>` |
| `--id-alias <prefix>`        | none                      | Another accepted input prefix; repeat for more       |
| `--guidance <text>`          | none                      | Text printed after the report                        |

For example, this repository's Gradle configuration corresponds to:

```shell
work-cards explain TOOLS-65 --id-alias TOOLS \
  --guidance "Repo guidance: agents.d/context/index.md and agents.d/context/WORK_CHECKLIST.md. Validation entries reflect what the card records."
```
