# TOOL-76 — Publish JSON schemas for convention files

**Work card protocol: 4**

## Goal

Give users editor completion, documentation, and validation for `.tagger`, `.digger`, and the shared `.ze-great-tools`/`.zegreattools`/`.zgt` file introduced by [TOOL-75](../work_completed/TOOL-75-shared-tagger-digger-conventions.md). Schemas must track the fields each tool actually reads so they cannot drift from the serializers, and must not break existing files or older tool releases.

## Flow

A user edits a convention file and points their editor at a published schema, via a `$schema` key or an editor file mapping (`docs/convention-file-schemas.md`). The editor then shows key completion, descriptions, and defaults, and flags unknown keys, wrong types, and regexes missing a required named group, all before Tagger or Digger runs. The schemas come from the parsers' own serial descriptors: `@ConventionSetting` on `TaggerConfig`/`DiggerConfig` → `convention-schema` generator → `schemas/*.schema.json`, kept current by root `check` → attached to each GitHub release. Tagger reads `.tagger` through `decodeTaggerFile`, which tolerates `$schema` and still rejects other unknown keys. Tools keep accepting files without a schema reference.

## Constraints and acceptance evidence

- Decide the schema set. Proposed composition: `commit-conventions` (four semver regexes) referenced by open `tagger` and `digger` schemas (no `additionalProperties: false`); file schemas close them with `unevaluatedProperties: false` — `.tagger` = `tagger`, `.digger` = `digger`, shared = `allOf` [`tagger`, `digger`]. `additionalProperties: false` inside `allOf` members would make each reject the other's keys. `unevaluatedProperties` needs draft 2019-09+; first verify IntelliJ and VS Code honor it, else generate a flattened shared schema. The shared schema is the only place both tools' keys are known together; it can flag the typos lenient parsing ignores (see TOOL-75 log).
- Generate from the source of truth (`TaggerConfig`, `DiggerConfig` serial descriptors plus defaults such as `runtimeDefaultConfig`/`MessageDigger.Defaults`) via a Gradle task, or hand-write with a test that fails when schema keys and serializer keys differ. Record which and why.
- `$schema` in a file: the new files ignore unknown keys, but `.tagger` parsing rejects unknown keys in current and older Tagger releases. Either support `$schema` in `.tagger` (and say which release starts accepting it) or document editor-side mapping only for `.tagger`.
- Express what JSON Schema can: types, descriptions, defaults, `pattern` checks for required named groups (`(?<storyId>…)`, `(?<ease>…)`, Tagger `versionRegex` groups). Runtime validation stays authoritative; issue #410's request that a missing group names the setting is owned by the tools, not the schema.
- Publishing: choose stable URLs (e.g. release assets, GitHub Pages, or SchemaStore registration) and versioning across releases; publication needs maintainer agreement before acting.
- Evidence: a test that generated schemas validate representative good files and reject bad ones (unknown key in `.tagger`, wrong type, missing named group), and a check that schema output is current.

## Outcome

Three generated draft 2019-09 schemas (`tagger`, `digger`, and `ze-great-tools` as an `allOf` union) live in `schemas/`, are attached to every release, and are documented with release and raw URLs plus editor mappings. `.tagger` accepts `$schema` from 3.11.0. Remaining evidence gap: release-asset upload and the raw `main` URLs can only be observed after the maintainer pushes and the next release publishes (`gh release view <version>` should list the three `*.schema.json` assets).

## Component map

```
TaggerConfig / DiggerConfig  (@ConventionSetting per property)
        │ serial descriptors + runtime defaults
        ▼
conventionSchemas()  ──main──▶ :convention-schema:generateConventionSchemas → build/schemas
        │                                         │
        │                     root checkConventionSchemas (in check) ◀─┴─▶ updateConventionSchemas (Sync)
        ▼                                         │
   schemas/*.schema.json  ──────────────▶ tagger.githubReleaseAssets
```

- `tools/convention-config/.../ConventionSetting.kt` — `@SerialInfo` annotation (description, `requiredGroups`), read from descriptors by the generator. `ConventionFiles.kt` holds `sharedConventionFileNames` (used by both json modules' loaders) and `CommitConventionDescriptions` (shared by both config classes).
- `tools/tagger-json/.../TaggerConfig.kt`, `tools/digger-json/.../DiggerConfig.kt` — annotated parser classes; the single definition of each setting.
- `tools/tagger-json/.../TaggerFile.kt` — `decodeTaggerFile` drops top-level `$schema` and then decodes strictly. Called by tagger-cli `taggerFileSource` (`ConfigFileSource.kt`) and tagger-plugin `TaggerExtension.readTaggerFileFrom`.
- `tools/convention-schema/.../ConventionSettingSchema.kt` — `SerialDescriptor.settings()` fails for an unannotated property; `Setting.schema` maps the kind to `[type, null]`, adds the default and the named-group lookahead `pattern`.
- `tools/convention-schema/.../ConventionSchemas.kt` — `conventionSchemas()` builds each tool's `$defs/settings` and `$defs/settingNames`. File schemas `allOf` those refs with `unevaluatedProperties: false`. `requireAgreementWith` fails when the tools describe a shared key differently. Digger defaults come from `MessageDigger.Defaults`/`DiggerCore.Defaults`, since digger-json has no core dependency.
- `WriteConventionSchemas.kt` plus `generateConventionSchemas` (JavaExec, `build/schemas`).
- Root `build.gradle.kts` — `CheckConventionSchemas` typed task (compares `*.schema.json` by name and content; wired into `check`), `updateConventionSchemas` (Sync), and `githubReleaseAssets` includes `schemas/*.schema.json`.

## Test walkthrough

- Ordinary use, Tagger with `.tagger` in CLI and Gradle form via `CalculateVersionTaggerFileTestSpec`. `taggerFileMayReferenceItsSchema` applies a `$schema`-bearing file (computed `1.1.0` proves `minorRegex` was read). `taggerFileWithUnknownKeyIsRejected` keeps strictness and names the key. Both were confirmed discriminating: the first was red before `decodeTaggerFile`, and the second fails with a lenient decoder. `reportsErrorForInvalidTaggerFile` covers malformed JSON.
- Editor validation through the generated schemas (`ConventionSchemasTest`, networknt validator, siblings resolved under one base URI):
  - Accept: `taggerSchemaAcceptsGeneratedSettingsFileWithSchemaReference` (the explicit nulls `generate-settings-file` writes), `taggerSchemaAcceptsVersionRegexWithEveryNamedGroup`, `sharedSchemaAcceptsSettingsOfBothTools`.
  - Reject: `taggerSchemaRejectsUnknownKey`, `diggerSchemaRejectsTaggerOnlyKey`, `sharedSchemaRejectsUnknownKey`, `taggerSchemaRejectsWrongType`, `taggerSchemaRejectsVersionRegexMissingNamedGroup`, `diggerSchemaRejectsStoryIdRegexWithoutNamedGroup`.
  - The exact-error-list assertions plus `sharedSchemaReportsOnlyTheInvalidSetting` pin the no-cascade behavior. Removing the `settingNames` refs fails four of them.
  - `schemaDefaultsComeFromRuntimeDefaults` ties defaults to `runtimeDefaultConfig`/`MessageDigger.Defaults`.
  - Mutations removing `null`, the pattern, or the defaults were each caught.
- Generation guards (`ConventionSettingSchemaTest`): `settingWithoutDescriptionFailsGeneration`, `sharedSettingDescribedDifferentlyByEachToolFailsGeneration`.
- Drift check: no automated test. It was exercised manually for edited, missing, and extra schema files (fail) and for `.DS_Store` (ignored), including a configuration-cache reuse. Its regular evidence is that root `check` and CI run it.

## Execution log

- Origin: TOOL-75 let one `.zgt` hold every Tagger and Digger setting with lenient parsing; the user asked for a follow-up to generate JSON schema(s) so that file and the tool-specific files are discoverable and validated.
- Decision (user): generate schemas with a Gradle task, not hand-written. Publish both as release assets and as checked-in files under top-level `schemas/` served from raw GitHub URLs (`…/<tag>/schemas/…` pinned, `…/main/…` latest); builds fail when the checked-in copy differs from generated output. `.tagger` accepts `$schema` from the next release.
- Design: schemas are draft-07 and flattened (`tagger`, `digger`, `ze-great-tools` = union) with `additionalProperties: false` plus `$schema`, so the `unevaluatedProperties` editor-support question does not arise; shared keys must agree in type, description, and default or generation fails. Keys and types come from `TaggerConfig`/`DiggerConfig` serial descriptors, defaults from `runtimeDefaultConfig` and `MessageDigger.Defaults`/`DiggerCore.Defaults`; a description table in the generator must cover every key or generation fails. Every key also allows `null` because `tagger generate-settings-file` writes explicit nulls and both parsers accept them. `.digger` and the shared file stay lenient at runtime; the schema flags unknown keys in the editor only.
- Decision (user): schema and parser share one structure. `@ConventionSetting(description, requiredGroups)` is a `@SerialInfo` annotation on `TaggerConfig`/`DiggerConfig` properties, so the generator reads only the parser's serial descriptor; generation fails for an undocumented property. It lives in a new published KMP module `convention-config` (user choice over per-module copies), which also holds the shared file-name aliases and commit-pattern descriptions. `ConventionFileException` stays duplicated because moving it would break binary compatibility.
- Decision (user), superseding the flattened design: the shared schema is a real union, draft 2019-09 — `allOf` of each tool's `$defs/settings` closed with `unevaluatedProperties: false`. Editor support verified in source: vscode-json-languageservice supports `unevaluatedProperties` since 5.0 (2022); IntelliJ has a 2019-09 strategy. Finding: a failing subschema discards its evaluated properties, so one invalid value also reported every other key of that tool as unknown; each tool schema therefore also publishes `$defs/settingNames` (all names → `true`), which the file schemas include. Schemas carry no `$id`, so relative refs resolve against wherever the file was fetched (a pinned tag pulls pinned siblings).
- Landed: schema generation and drift check (`a31b5271`, `[patch]`: no user-visible tool change yet).
- Slice: `decodeTaggerFile` in `tagger-json` removes a top-level `$schema` and decodes strictly; Tagger CLI `ConfigFileSource` and Gradle `TaggerExtension` both use it, so `$schema` never enters `TaggerConfig`, `generate-settings-file` output, or the schema's settings. `CalculateVersionConfigFileParseFailureTestSpec` became `CalculateVersionTaggerFileTestSpec` (CLI and Gradle `.tagger` forms) with `taggerFileMayReferenceItsSchema` (red before the change: `$schema` rejected) and `taggerFileWithUnknownKeyIsRejected` (confirmed discriminating with a lenient decoder).
- Landed: `.tagger` accepts `$schema` (`013130ea`, `[minor]`; first release containing it is 3.11.0).
- Slice: root `githubReleaseAssets` includes `schemas/` (confirmed by listing the extension's asset files with a throwaway task: all three schemas present). `docs/convention-file-schemas.md` documents the release-latest, release-pinned, and raw-tag URLs, `$schema` (with the 3.11.0 `.tagger` note), and VS Code/IntelliJ mappings; tagger-cli, tagger-plugin, digger-cli, digger-plugin READMEs and the Digger guide link to it. Schema URLs are code blocks, not links: they resolve only after push (raw `main`) and the next release (assets). Each URL pattern was verified against existing 3.10.0 files; the guide's absolute `blob/main` link resolves after push.
- Landed: release assets and docs (`8ab32183`, `[minor]`).
- Final refactor review (subagent): 0 critical/major, 9 minor. Fixed in `a511e2c2`: drift check and release assets limited to `*.schema.json`; check moved into a typed task, because a script function in `doLast` broke the configuration cache; defaults encoded once; `toolReferences` extracted; sentinel renamed `SAME_FILE_REFERENCE`; test `validate` takes the file name; `implicitPatch` expectation derived; added `sharedSchemaReportsOnlyTheInvalidSetting`; VS Code mapping covers all shared names; docs say `$schema` works in lenient files from 3.10.0. Kept: duplicated `readSharedConfig`/`ConventionFileException` (moving the exception breaks binary compatibility, per user decision).
- Note: IntelliJ auto-staged `.idea/artifacts/convention_config_{js,jvm}.xml` into `8ab32183`; consistent with the repo's tracked artifacts for every module.
- Closed after full `./gradlew check`; release observation follows the maintainer's push.

- Evidence (post-close): release 3.11.0 (CI run 48190728973 on `12bc8ee8`) attaches `tagger`, `digger`, and `ze-great-tools` `*.schema.json`; latest-release, pinned-release, and raw-tag URLs return 200, and the downloaded `digger.schema.json` matches `schemas/`. The Outcome's evidence gap is closed.
