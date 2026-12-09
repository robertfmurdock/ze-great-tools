# TOOL-79 — Keep keys on merge and write schema references in generated settings files

**Work card protocol: 4**

## Goal

`tagger generate-settings-file` and `digger generate-settings-file` should produce files that editors can validate immediately and that merge the same way. Both commands write a `$schema` reference, and `--merge` keeps every existing key (including `$schema` and the other tool's settings) while upgrading a recognized schema reference to match what the file now holds. Today Tagger's merge drops unknown keys, deleting the `$schema` that `.tagger` accepts since 3.11.0, and neither generator writes `$schema`, so editor assistance needs manual setup. Follows [TOOL-77](TOOL-77-digger-generate-settings-file.md), which gave Digger the key-preserving merge, and [TOOL-76](TOOL-76-convention-file-json-schemas.md), which published the schemas (`docs/convention-file-schemas.md`).

## Flow

A user runs `<tool> generate-settings-file [--file[=<name>]] [--merge=true]`. The command passes its file name, its own default settings (`runtimeDefaultConfig` / `diggerDefaultConfig`), its own setting names (from its config serializer), its version (`Versions.taggerVersion` / `diggerVersion`), and the existing file's JSON object (if any) to one shared function, proposed in `convention-config`. That function returns the output object:

1. Settings: the existing object's keys and order, with missing or null values filled from defaults (TOOL-77's Digger rule).
2. Schema choice by file name: `.tagger` → `tagger.schema.json`, `.digger` → `digger.schema.json`, `.ze-great-tools`/`.zegreattools`/`.zgt` → `ze-great-tools.schema.json`. For any other name, use the tool's own schema unless the merged object has keys outside the tool's setting names (other than `$schema`), in which case use `ze-great-tools.schema.json`.
3. `$schema` value:
   - Absent: add the pinned release URL for the running version, `https://github.com/robertfmurdock/ze-great-tools/releases/download/<version>/<schema>`. Fall back to `releases/latest/download/<schema>` for development versions that have no release (`unspecified`, `-SNAPSHOT`).
   - Present, and its last path segment is one of the three schema file names: replace that segment with the chosen schema, keeping the base. Self-hosted copies keep all three files together, so swapping the name is safe. When the URL uses one of the documented GitHub forms pinned to a version (`releases/download/<v>/`, `raw.githubusercontent.com/.../<v>/schemas/`), also bump `<v>` to the running version. Keep `releases/latest` and raw `main` unpinned.
   - Present but not recognized: leave it unchanged.
   - Write `$schema` as the first key.

The command then prints the object, or writes it to `PWD/<name>`. With the existing file-level behavior, the chain `tagger ... --file=.zgt` plus `digger ... --file=.zgt --merge=true` works in either order and ends with the shared schema. `digger ... --file=settings.json --merge=true` run over a Tagger-generated `settings.json` upgrades `tagger.schema.json` to `ze-great-tools.schema.json`, because the file now holds both tools' keys. A merge into an older pinned reference refreshes the pin to the release that wrote the settings.

## Constraints and acceptance evidence

- **Refuse the other tool's own file.** `digger ... --file=.tagger` would add keys that Tagger rejects. `tagger ... --file=.digger` would write settings Digger ignores, since Digger reads only commit patterns from `.tagger` and Tagger reads only commit patterns from `.digger`. Fail with a message pointing to a shared file name. Test both.
- **Compatibility.** Tagger releases before 3.11.0 reject `$schema` in `.tagger`. There is no opt-out flag (user decision); the generator always writes the reference. Keep the existing 3.11.0 note in `docs/convention-file-schemas.md` and mention it where the READMEs describe the generated `$schema`.
- **Tagger behavior change.** Merge now keeps unknown keys and the existing key order. A `.tagger` holding a removed key (for example `disableDetached`, removed in `9264c26a`) or a typo now still fails to parse after a merge. The error names the key (`CalculateVersionTaggerFileTestSpec.taggerFileWithUnknownKeyIsRejected`). This replaces silent deletion. Record it in the Tagger README and release notes as `[minor]`.
- **Shared logic in one place.** The rules above must not be duplicated across the CLIs. `convention-config` already holds `sharedConventionFileNames` and is a dependency of both json modules. It needs `kotlinx-serialization-json` if it operates on `JsonObject`. Record the module choice. Callers pass in their own setting names and version, so neither tool learns the other's keys.
- **Evidence:**
  - Unit tests of the shared function for each schema-choice and `$schema` rule, including: name-based choice, the content-based upgrade for custom names, segment swap with a preserved base, pin bump, `latest` kept, unrecognized URL untouched, development-version fallback, and `$schema` first.
  - Tagger's `GenerateSettingsFileTestSpec` merge scenarios updated to compare parsed JSON and key order, plus new ones (`$schema` kept, unknown key kept, malformed file reported).
  - `GenerateSettingsFileTest` in digger-cli extended to match.
  - Round trip: a generated `.tagger` with `$schema` is read by the Tagger CLI and Gradle forms (extend `CalculateVersionTaggerFileTestSpec`). A generated `.digger` and the `.zgt` chain are read by Digger (`CurrentContributionTestSpec`).
  - Schema validity: `ConventionSchemasTest` validates the shared function's output for `.tagger`, `.digger`, and both chain orders of `.zgt` against the schema each one references, resolved locally.
- **Unverified until release:** the pinned URL for the version being built resolves only after that release publishes. Tests check the URL text; the existing TOOL-76 evidence covers the URL forms.

## Outcome

Both `generate-settings-file` commands write a `$schema` reference first, chosen and upgraded by the Flow rules. `--merge` (now also accepted without a value) keeps every existing key and the key order in both tools. Each tool refuses the other tool's own file. The `.zgt` chain works in either order and ends with the shared schema. Not automated: the pinned URL for an unreleased version resolves only after that release, and tests check the URL text.

## Component map

```
tagger|digger generate-settings-file (Clikt options: --file, --merge)
        │ file, PWD, own defaults JSON, Versions.*, readFromFile
        ▼
ConventionTool.generateSettingsFile (convention-config) ── resolves name/path, pretty-prints
        ▼
ConventionTool.settingsFile ── other-tool refusal → existing parse/refuse → merge → schema choice → $schema update
        ▼
GeneratedSettingsFile(fileName, path, contents) ──▶ CLI echoes or writes, prints "Saved to <name>"
```

- `tools/convention-config/.../SettingsFiles.kt`: `ConventionTool` (each tool's own file and schema file), `SHARED_SCHEMA_FILE_NAME`, `SettingsFileException`, `generateSettingsFile` (I/O-free; takes a `readFile` function) and `settingsFile` (the rules). `convention-schema`'s `ConventionSchemas.kt` takes its schema file names from here.
- `command-line-tools/{tagger,digger}-cli/.../GenerateSettingsFile.kt`: option declarations, help text, own defaults and version, and mapping `SettingsFileException` to `CliktError`.

## Test walkthrough

- Ordinary use, round trip: Digger `CurrentContributionTestSpec.generatedDiggerFileKeepsDefaultBehavior` and `sharedFileGeneratedByTaggerThenDiggerKeepsDefaultBehavior` (JVM CLI, JS CLI, Gradle) run with and without the generated file and require the same contribution. Tagger `CalculateVersionTaggerFileTestSpec.generatedTaggerFileIsReadWithItsSchemaReference` (CLI and Gradle) computes `1.1.0` from a generated `.tagger`. `CurrentContributionDataTest.generatedSettingsFileKeepsDefaultBehavior` exercises the real Digger command end to end.
- Editor validity: `ConventionSchemasTest.generatedSettingsFilesValidateAgainstTheSchemaTheyReference` (`.tagger`, `.digger`, both `.zgt` orders, which are equal, and a custom name upgraded to shared).
- CLI boundary: Tagger `GenerateSettingsFileTestSpec` (schema first, shared-name schema, `.digger` refusal, refusal without merge, merge values, merge keeps `$schema`/unknown keys/order, malformed file); `GenerateSettingsFileCommandTest.mergeOptionWithoutValueMerges` plus `ReadmeTest.readmeUsesBooleanFlagExampleForMerge`. Digger `GenerateSettingsFileTest` (schema per name, `.tagger` refusal, merge, empty file, malformed file, bare `--merge`).
- Rules (`SettingsFileTest`, JVM and JS): pinned new reference, development fallback, shared names, custom names (own only / other-tool keys with and without an existing reference), merge values/order/nulls, other-tool upgrade, release and raw tag pin bumps, unpinned kept, undocumented pinned path kept, development version keeps pin, self-hosted and relative base swap, unrecognized kept, null replaced / non-string kept, existing refused, empty as absent, malformed and non-object errors, other tool's file refused, helper name/path/pretty-print.

## Execution log

- Origin: after TOOL-77, the user asked to give Tagger the key-preserving merge and to use the change to write schema references, including upgrading a file that references one tool's schema to the shared schema once it holds both tools' settings.
- Decision (user): no `--schema=false` opt-out. Teams typically run one Tagger version across the CLI and Gradle plugin, so the only incompatible case (an older plugin reading a new CLI's `.tagger`) is unlikely; the 3.11.0 note is enough.
- Slice (shared function): `ConventionTool.settingsFile(fileName, defaults, existingContents, merge, version)` in `convention-config` (now `api` on `kotlinx-serialization-json`) with `ConventionTool` (`TAGGER`/`DIGGER`: display name, own file, schema file) and `SHARED_SCHEMA_FILE_NAME`. It also owns the "File already exists." refusal, empty-file-as-absent, and `Failed to parse <file> file` errors (non-object: "expected a JSON object"), so both CLIs are thin wrappers. The tool's setting names are the keys of the defaults passed in. Finding: kotlinx `parseToJsonElement` accepts unquoted values (`{"label": invalid}` parses), so malformed-file tests use a missing value.
- Slice (wiring): both `GenerateSettingsFile` commands call it; `convention-schema` takes its schema file names from `ConventionTool`. Tagger merge behavior change as planned (`[minor]`).
- Finding fixed: TOOL-13 documented `tagger generate-settings-file --file --merge` and pinned it with `ReadmeTest.readmeUsesBooleanFlagExampleForMerge`, but Clikt `.boolean()` requires a value, so the documented command failed (`option --merge requires a value`, confirmed with the JVM binary). Both CLIs now use `.boolean().optionalValue(true)`, making bare `--merge` mean true while `--merge=true|false` still works (`mergeOptionWithoutValueMerges` in each CLI).
- Evidence: unit tests (`SettingsFileTest`, JVM and JS) cover every Flow rule; Tagger `GenerateSettingsFileTestSpec` (schema first, shared-name schema, `.digger` refusal, merge keeps `$schema`/unknown keys/order, malformed file); Digger `GenerateSettingsFileTest` (schema, `.tagger` refusal); `CalculateVersionTaggerFileTestSpec.generatedTaggerFileIsReadWithItsSchemaReference` in CLI and Gradle forms; `ConventionSchemasTest.generatedSettingsFilesValidateAgainstTheSchemaTheyReference` (`.tagger`, `.digger`, `.zgt` both orders — also equal to each other — and the custom-name upgrade). Manual JVM run: Digger-then-Tagger `.zgt` ends with the shared schema; `digger generate-settings-file > .digger` writes a referenced file. Development builds reference `releases/latest`.
- Docs: guide and Digger README drop the order rule; Tagger README describes `$schema`, the merge semantics, and the refusal; `docs/convention-file-schemas.md` explains generated references and upgrade rules.
- Final refactor review (subagent): 0 critical, 2 major, 7 minor. Fixed: Digger round-trip scenarios for a generated `.digger` and the Tagger-then-Digger `.zgt` (`digger-test` gains a `tagger-json` test dependency); CLI wrappers reduced to options and output via `generateSettingsFile`; KDoc removed; pin bump limited to the two documented URL shapes; doc wording for development builds, custom names, and pinned URLs; tests for null/non-string `$schema`, custom-name upgrade without a reference, undocumented pinned path, and the helper. Accepted: a whitespace-only `.tagger` is now treated as absent (it was refused before), noted in the release commit.
- Testmints skill review (missed at first, invoked after the user asked; guidelines updated so reviews invoke it): split the release-pin bump out of `mergeUpgradesOtherToolSchemaToSharedSchemaWhenFileHoldsBothToolsSettings` (`mergeBumpsPinnedReleaseReference`); removed subject calls from verify in `emptyExistingFileIsTreatedAsAbsent` and `generatedFileResolvesNameInDirectoryAndPrettyPrints`; the Tagger spec's merge-into-file scenario now runs one `execute(file = "", merge = true)` (the extra call only primed the adapter's sticky merge flag) and is renamed `givenMergeArgumentWithFileArgumentWillWriteMergedSettingsToExistingFile`.
- Closed after full `./gradlew check`.

- Evidence (post-close): release 3.12.0 (CI run 48211247913 on `6e4ff80c`) attaches the Tagger and Digger JVM zips and all three `*.schema.json` files; the pinned release-asset and raw-tag URLs for each schema return 200, and the downloaded `ze-great-tools.schema.json` matches `schemas/`. The released Digger JVM CLI (checksum verified) prints `"$schema": ".../releases/download/3.12.0/digger.schema.json"`, so a generated reference resolves. npm `@continuous-excellence/digger` is at 3.12.0. The Outcome's evidence gap is closed.
