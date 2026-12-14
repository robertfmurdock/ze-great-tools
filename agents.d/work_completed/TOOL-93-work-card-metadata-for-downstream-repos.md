# TOOL-93 — Card metadata for downstream repositories

**Work card protocol: 5**

## Goal

Before [TOOL-86](../work_completed/TOOL-86-publish-work-card-cli-and-plugin.md) fixes the public surface, decide how the work card tool lets a repository read card metadata that this repository does not use. Coupling is the expected first outside consumer, and it uses two such fields:

- **Estimates.** Coupling's hand-written `scripts/work-cards/build.gradle.kts` task `listOpenWorkCards` reads each active card's `## Time` section and reports the last estimate line (`**Initial estimate (date):** 2 hours.`, `**Revised remaining-work estimate …**`). Its protocol is in Coupling's `agents.d/context/WORK_CHECKLIST.md#estimate-and-record-time`.
- **GitHub issues.** Coupling's closeout updates the card link on the card's issue and closes the issue (`agents.d/context/WORK_CLOSEOUT.md`), so a card and its issue are linked.

This repository does not record estimates or issue links (decided 2026-12-10). The design should allow these fields without making them part of this repository's protocol. Replacing Coupling's script with the published plugin is the integration outcome that shows whether that worked.

## Flow

1. **Caller configuration.** A repository declares fields in the Gradle plugin (`workCards { field("estimate") { … } }`) or for the CLI (`work-cards list --field '<json>'`, or `fields` in a workspace `.work-cards` file). Each field names `missing` and either a `frontmatterKey`, or a `section` and a `pattern`.
2. **Adapter.** [`ListWorkCardsTask`](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/ListWorkCardsTask.kt) or the CLI [`list` command](../../command-line-tools/work-cards-cli/src/commonMain/kotlin/com/zegreatrob/tools/workcards/cli/ListWorkCards.kt) turns each setting into a core field with [`WorkCardField.from`](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/WorkCardField.kt). That call rejects a field that sets both sources or neither.
3. **Core.** [`listWorkCards`](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCards.kt) reads each card once. It fills `ListedWorkCard.fields` (name to value, in declaration order) from the frontmatter key or the last pattern match in the section, falling back to `missing`. The title is read after any frontmatter.
4. **Output.** `toText` writes each field value, escaped, between the title and the path link: `- CPL-5 — … · 3 days · [path](path)`. `explain` is unchanged and still shows an issue link only as card text.

## Decisions (maintainer, 2026-12-10)

1. **Extension point: configured fields.** A consumer declares named fields. Each field gives a `## ` section heading, a pattern, and the text to show when nothing matches. `list` reports the pattern's first capture group from the last matching line in that section. Coupling moves its estimate regex into plugin configuration. Built-in estimate and issue fields were rejected because they would put Coupling's protocol into this tool. Publishing with no metadata support was rejected because Coupling could not delete its script. The library's `ListedWorkCard` gets its fields map before TOOL-86 publishes, so adding fields later is not a breaking change.
2. **Protocol ownership: document only what the tool reads.** The tool documents the ID filename, the `# ` title, Markdown link references, directories, and configured fields. Each repository keeps its own `WORK_CHECKLIST.md` card protocol.
3. **Issue links: out of scope.** Coupling's issues link to their cards, and no active Coupling card links to its issue, so there is nothing to read. If a card ever writes an issue link, `explain` already shows it in the card text, and a configured field could extract it. Closing issues stays in Coupling's closeout.

## Constraints and acceptance evidence

- Settle these decisions before TOOL-86 fixes coordinates, so the first published version does not need a breaking change to add them.
- Acceptance: Coupling's `listOpenWorkCards` output can be reproduced with the published tool's configuration, or the maintainer records that Coupling keeps its own task.

## Outcome

Repositories can list card metadata through configured fields in the core library, the Gradle plugin, and the CLI, using flags or the `.work-cards` file. Fields read either a frontmatter key or the last pattern match in a `## ` section. Coupling's estimate report is reproducible, so TOOL-86 can publish this surface. The Coupling migration (apply the published plugin with the [plugin README](../../tools/work-cards-plugin/README.md#section-patterns)'s estimate field, then delete `scripts/work-cards`) is Coupling's work after [TOOL-86](../work_completed/TOOL-86-publish-work-card-cli-and-plugin.md) publishes. Conventions from this card live in [Tool Design](../context/TOOL_DESIGN.md).

### Component map

| Component | Responsibility | Caller → passes on |
| --- | --- | --- |
| [`WorkCardField`, `WorkCardFieldSource`](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/WorkCardField.kt) (new) | Field model; `from` validates adapter settings and builds `FrontmatterKey` or `SectionPattern` | Plugin and CLI adapters → `listWorkCards` |
| [`listWorkCards`, `ListedWorkCard.fields`, `toText`](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCards.kt) (changed) | Read field values and the title after frontmatter; render values after the title | Adapters → Markdown report |
| [`WorkCardFieldSpec`](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/WorkCardFieldSpec.kt), [`WorkCardsExtension.field`](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/WorkCardsExtension.kt) (new / changed) | Gradle DSL with an ordered `ListProperty` (a named container would sort by name) | Build script → `ListWorkCardsTask.fields` (`@Nested`) |
| [`fieldOption`](../../command-line-tools/work-cards-cli/src/commonMain/kotlin/com/zegreatrob/tools/workcards/cli/FieldOption.kt) (new) | Repeatable `--field` JSON, decoded and validated through `WorkCardField.from` | CLI `list` → `listWorkCards` |
| [`SettingsFileSource`](../../command-line-tools/work-cards-cli/src/commonMain/kotlin/com/zegreatrob/tools/workcards/cli/SettingsFileSource.kt) (new) | Clikt value source that supplies options other than `--workspace` from the workspace `.work-cards` file | `list` and `explain` → their options |

### Test walkthrough

- **Ordinary use, per adapter.** [`ListWorkCardFieldsTestSpec`](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCardFieldsTestSpec.kt) runs against core ([`ListWorkCardFieldsCoreTest`](../../tools-tests/work-cards-test/src/commonTest/kotlin/com/zegreatrob/tools/workcards/ListWorkCardFieldsCoreTest.kt)), Gradle TestKit ([`ListWorkCardFieldsFunctionalTest`](../../tools-tests/work-cards-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/workcards/ListWorkCardFieldsFunctionalTest.kt)), and the packaged CLI through flags ([`ListWorkCardFieldsCliTest`](../../command-line-tools/work-cards-cli/src/commonTest/kotlin/com/zegreatrob/tools/workcards/cli/ListWorkCardFieldsCliTest.kt)) and through the file ([`ListWorkCardFieldsSettingsFileCliTest`](../../command-line-tools/work-cards-cli/src/commonTest/kotlin/com/zegreatrob/tools/workcards/cli/ListWorkCardFieldsSettingsFileCliTest.kt)). The spec covers:
  - `fieldReportsCaptureFromLastMatchingLineInItsSection`: matches before the heading and after the next `## ` are ignored, `###` subsections are included, and the last match wins.
  - `cardWithoutMatchInSectionShowsMissingText`: covers a card with no section and a section with no match.
  - `patternWithoutCaptureGroupReportsWholeMatch`.
  - `fieldsAppearInConfiguredOrderWithMarkdownEscaped`: declaration order differs from both name order and card order.
  - `frontmatterKeyReportsTopLevelValueFromLeadingBlock`: a nested key and a body line don't match, and quotes are stripped.
  - `frontmatterKeyOutsideLeadingBlockShowsMissingText`: covers body-only text, a mid-document `---` rule, and an empty value.
- **Title after frontmatter.** `ListWorkCardsTestSpec.titleSkipsFrontmatterComments` runs in every list adapter.
- **Validation in core.** [`WorkCardFieldTest`](../../tools-tests/work-cards-test/src/commonTest/kotlin/com/zegreatrob/tools/workcards/WorkCardFieldTest.kt) covers every invalid combination and both valid sources. Each adapter checks its wiring and message: `WorkCardsPluginFunctionalTest.fieldWithBothFrontmatterKeyAndSectionFailsNamingTheField` and `ListWorkCardFieldsCliTest.fieldWithBothSourcesFailsNamingTheField`.
- **Plugin mechanics.** `WorkCardsPluginFunctionalTest.listingTaskWithFieldReusesConfigurationCacheAndRunsAloneWithJavaApplied` shows a field's value after the configuration cache is reused.
- **CLI configuration.**
  - The list and explain specs also run through the file only, in `ListWorkCardsSettingsFileCliTest` and `ExplainWorkCardSettingsFileCliTest`.
  - `fieldOptionsReplaceSettingsFileFields` shows that flag fields replace the file's fields.
  - `workspaceOptionLocatesCardsAndSettingsFileFromAnotherDirectory` fails if the file is read from the current directory (fault-checked).
  - `malformedSettingsFileFailsNamingTheFile`.
- **Acceptance.** See the execution log: Coupling's report was reproduced at `HEAD` through the plugin and the CLI.

### Closeout review

The whole-change review in the main session covered `4a91d0ef..d1fb12f6`. Testmints review and the fault checks were run per slice and left nothing further for the whole diff. The code-style and simplification review found no leftover scaffolding, and the names match across the core, DSL, JSON, and READMEs. The `NamedDomainObjectContainer` attempt left nothing behind. The build change mirrors the Tagger and Digger CLIs' serialization setup, so a full Gradle audit was judged disproportionate. Both READMEs passed the IDE checks; the remaining warnings are on paths inside a fenced sample. No subagent was used, because no consequential question needed independent judgment. Known limits: duplicate field names collapse, and `explain` ignores `fields` in `.work-cards`.

## Execution log

- **2026-12-10** — The maintainer chose the decisions above. Evidence: Coupling's `scripts/work-cards/build.gradle.kts` (at `b0c78879e`) and closeout (`WORK_CLOSEOUT.md`, "update the issue's card link").

- **2026-12-10** — Landed configured fields in `work-cards-core` (`WorkCardField`, `ListedWorkCard.fields`) and the plugin (`workCards { field("name") { section; pattern; missing } }`). The CLI has no field options. Contract: `ListWorkCardFieldsTestSpec`, implemented by the core and plugin adapters. A `NamedDomainObjectContainer` was tried first and rejected because it iterates by name, not by declaration order, so the extension keeps an ordered `ListProperty`.
- **2026-12-10** — Acceptance: the plugin, applied from the `tools` included build to a scratch copy of Coupling's `agents.d/work` (Coupling `b0c78879e`) with Coupling's exact estimate regex, reported the same title, estimate, and path for all 18 cards as Coupling's `listOpenWorkCards`. The only differences are the `·` separator and Markdown escaping. Duplicate field names collapse in the fields map; no guard was added because nothing configures duplicates today.
- **2026-12-10** — At the maintainer's request, fields can also read a frontmatter key, because many Markdown users keep metadata in frontmatter (decided 2026-12-10). A field's source is now either `SectionPattern` or `FrontmatterKey`, and the plugin takes `frontmatterKey` in place of `section` and `pattern`. A key field reads only the top-level `key: value` line in a leading `---` block, without quotes, and does no nested YAML. The title lookup now skips frontmatter, so a YAML `# comment` is not read as the title. This affects every adapter, including the CLI.
- **2026-12-10** — Direction change: the maintainer expects every feature in every adapter. Leaving fields out of the CLI because "no caller needs it" was wrong. The CLI now takes a repeatable `--field <json>` and reads a workspace `.work-cards` settings file, as Tagger and Digger do. The file supplies every option except `--workspace`, and a flag replaces the file's value. The shared specs run through both CLI paths (`*CliTest` with flags, `*SettingsFileCliTest` with the file). The rule that a field sets exactly one source moved into core (`WorkCardField.from`), so the plugin and CLI report the same message. These rules and frontmatter support now live in [Tool Design](../context/TOOL_DESIGN.md).
- **2026-12-10** — Closeout acceptance at `d1fb12f6`: the plugin against Coupling's current cards (Coupling `5b40e16f8`, 17 cards) matched `listOpenWorkCards` on title, estimate, and path. The CLI, with the same field in `.work-cards`, printed output byte-identical to the plugin's.
