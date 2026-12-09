# TOOL-79 — Keep keys on merge and write schema references in generated settings files

**Work card protocol: 4**

## Goal

`tagger generate-settings-file` and `digger generate-settings-file` should produce files that editors can validate immediately and that merge the same way. Both commands write a `$schema` reference, and `--merge` keeps every existing key (including `$schema` and the other tool's settings) while upgrading a recognized schema reference to match what the file now holds. Today Tagger's merge drops unknown keys, deleting the `$schema` that `.tagger` accepts since 3.11.0, and neither generator writes `$schema`, so editor assistance needs manual setup. Follows [TOOL-77](../work_completed/TOOL-77-digger-generate-settings-file.md), which gave Digger the key-preserving merge, and [TOOL-76](../work_completed/TOOL-76-convention-file-json-schemas.md), which published the schemas (`docs/convention-file-schemas.md`).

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

## Plan

1. **Owner: unassigned.** Implement the shared function with unit tests.
2. Wire both CLIs to it. Update the Tagger spec and the Digger tests, add the other-tool-file refusal and the round-trip scenarios, and validate output against the schemas.
3. Docs: drop the "Tagger first" order caveat from `digger-guide.md` and the Digger README. Mention the generated `$schema` and the upgrade rule in both READMEs and `docs/convention-file-schemas.md`.

## Execution log

- Origin: after TOOL-77, the user asked to give Tagger the key-preserving merge and to use the change to write schema references, including upgrading a file that references one tool's schema to the shared schema once it holds both tools' settings.
- Decision (user): no `--schema=false` opt-out. Teams typically run one Tagger version across the CLI and Gradle plugin, so the only incompatible case (an older plugin reading a new CLI's `.tagger`) is unlikely; the 3.11.0 note is enough.
