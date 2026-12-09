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
./gradlew explainWorkCard -Pcard=TOOL-65 -q --console=plain
```

The report starts with the canonical ID, the card status, and its path relative to the
workspace. Then it lists the card's numbered lines. When the card has local Markdown links, it
adds each link's card line and workspace-relative target, including any `#anchor`. External
URLs, absolute paths, and links outside the workspace are left out.

A missing, malformed, or ambiguous ID fails the task with a message naming the problem.

## Card layout

By default, cards are `TOOL-<number>-<slug>.md` files in `agents.d/work` (active) and
`agents.d/work_completed` (archived), relative to the applying project directory. Configure
another layout in the `workCards` extension:

```kotlin
workCards {
    workspace.set(layout.projectDirectory)
    activeDirectory.set("docs/cards")
    archivedDirectory.set("docs/cards/done")
    idPrefix.set("PROJ")
    idAliases.add("PROJECT")
    guidance.set("Read docs/cards/README.md before changing a card.")
}
```

| Setting             | Default                   | Meaning                                                   |
|---------------------|---------------------------|-----------------------------------------------------------|
| `workspace`         | applying project dir      | Root for card directories and reported paths              |
| `activeDirectory`   | `agents.d/work`           | Workspace-relative directory of active cards              |
| `archivedDirectory` | `agents.d/work_completed` | Workspace-relative directory of archived cards            |
| `idPrefix`          | `TOOL`                    | Canonical ID prefix; reports use `<prefix>-<number>`      |
| `idAliases`         | none                      | Other prefixes accepted as input for the same card number |
| `guidance`          | none                      | Text printed after the report                             |

IDs are matched without regard to case. A number with a leading zero is rejected. A card
ID found in both directories is reported as ambiguous.
