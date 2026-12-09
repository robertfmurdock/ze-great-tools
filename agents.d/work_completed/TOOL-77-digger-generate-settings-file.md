# TOOL-77 — Generate Digger and shared settings files

**Work card protocol: 4**

## Goal

Let users discover and adopt effective defaults without reading source: `digger generate-settings-file [--file[=<path>]] [--merge=true|false]`, mirroring `tagger generate-settings-file`, printing Digger's defaults (`majorRegex`, `minorRegex`, `patchRegex`, `noneRegex`, `storyIdRegex`, `easeRegex`, `tagRegex`, `label`) or writing `.digger`. Consider a way to write one shared file containing both tools' defaults. Requested in [issue #410](https://github.com/robertfmurdock/ze-great-tools/issues/410) item 1; reading the files shipped in [TOOL-75](TOOL-75-shared-tagger-digger-conventions.md).

## Flow

A user runs `digger generate-settings-file` (stdout) or `--file[=<name>]` (written in `PWD`, default `.digger`; refuses an existing file unless `--merge=true`). The JSON is `diggerDefaultConfig` (`digger-json`, built from `MessageDigger.Defaults`/`DiggerCore.Defaults`; `label` stays `null`, meaning the directory/project name). `--merge=true` keeps the existing object's keys and non-null values and adds missing or null defaults. The user commits the file and the Digger CLI and Gradle plugin read it through TOOL-75's `loadDiggerConfig`, with the same results as no file. For one shared file: `tagger generate-settings-file --file=.zgt`, then `digger generate-settings-file --file=.zgt --merge=true`. `digger guide`, `digger --help`, and the README point to the command.

## Constraints and acceptance evidence

- Match Tagger's command semantics (stdout by default, `--file` default name, `--merge`, refusal to overwrite) unless a deliberate difference is recorded. Note Tagger writes to `PWD`; decide whether Digger writes to `PWD` or a target directory.
- Generated output must round-trip: a test that writing then running a contribution command yields default behavior, and that `--merge` preserves user values.
- Decide whether a shared-file generator belongs in either CLI or neither; one tool emitting the other's keys couples their defaults. [TOOL-76](TOOL-76-convention-file-json-schemas.md) schemas may be the better discovery surface for the shared file.

## Outcome

`digger generate-settings-file [--file[=<name>]] [--merge=true|false]` prints or writes Digger's defaults; a generated `.digger` behaves like no file in every Digger entry point; the guide, root help, and README point to it, including the Tagger-then-Digger `.zgt` chain. No shared-file generator (user decision). Related: [TOOL-78](../work/TOOL-78-commit-pattern-case-sensitivity.md) owns the Tagger Gradle case-sensitivity gap for generated `.tagger` files. Follow-up: [TOOL-79](../work/TOOL-79-settings-file-merge-and-schema-reference.md) gives Tagger the same merge and has both generators write `$schema`. Not done, optional: a specific "must be a JSON object" message for a non-object file under `--merge` (it already fails cleanly with `Failed to parse <file> file: ...`).

## Component map

```
digger generate-settings-file ──▶ GenerateSettingsFile (digger-cli)
        │  diggerDefaultConfig (digger-json ◀ MessageDigger/DiggerCore.Defaults)
        │  existing <PWD>/<file>? ── --merge ──▶ withMissingValuesFrom
        ▼
  stdout | <PWD>/.digger ──▶ loadDiggerConfig (TOOL-75) ──▶ createDiggerCore / DiggerExtension
```

- `command-line-tools/digger-cli/.../GenerateSettingsFile.kt` — new command, registered in `Main.kt` `cli()`. Reads `PWD`, treats an empty target as absent, refuses a target with content unless `--merge=true`, parses it as a JSON object (`Failed to parse <file> file` otherwise), and overlays missing/null keys from `diggerDefaultConfig`, keeping its keys and order.
- `tools/digger-json/.../DiggerConfig.kt` — `diggerDefaultConfig`, moved from `convention-schema`'s `ConventionSchemas.kt`, so schema defaults and generator output share one definition. `digger-json` now depends on `digger-core` (implementation), mirroring `tagger-json` → `tagger-core`.
- `command-line-tools/digger-cli/.../Digger.kt` — root welcome printed only without a subcommand, so subcommand stdout is clean.
- Docs: `tools/digger-guide/.../digger-guide.md` (shown by `digger guide` and the npm package), `help/digger.md` command table, `command-line-tools/digger-cli/README.md` "Generate Settings File", `agents.d/context/CLI_EXECUTION.md`.

## Test walkthrough

- Ordinary use, generated file read back: `CurrentContributionDataTest.generatedSettingsFileKeepsDefaultBehavior` runs `current-contribution-data`, then `generate-settings-file --file` through `cli()`, then again, and requires identical contribution JSON; it also pins that the real output carries explicit nulls (`"label": null`). The shared spec `CurrentContributionTestSpec.diggerFileWithDefaultSettingsKeepsDefaultBehavior` proves the same with a `.digger` of `diggerDefaultConfig` in JVM CLI, JS CLI, and Gradle, asserting the baseline (Minor, `TICKET-75`, ease 3 from `[MINOR]`/`[Patch]` commits) so mixed-case markers are covered; narrowing the default `easeRegex` fails it.
- Command (`GenerateSettingsFileTest`, JVM and JS): `printsDefaultSettingsToStandardOutByDefault` (no file written), `fileOptionWithoutValueWritesDiggerFileInWorkingDirectory`, `emptyFileOptionWritesDiggerFileInWorkingDirectory`, `fileOptionWithValueWritesThatFile`; `whenFileAlreadyExistsRefusesToOverwriteIt` (file unchanged); `emptyExistingFileIsTreatedAsAbsentSoShellRedirectionWorks`; merge `mergeKeepsExistingValuesAndReplacesNullsWithDefaults` (mutation-checked) and `mergeIntoFileKeepsKeysDiggerDoesNotKnow` (the `.zgt` chain shape: `$schema`, `releaseBranch`, a user `majorRegex`; values and key order); `mergeWithMalformedFileReportsFileAndLeavesItUnchanged`; `helpExplainsCommandAndOptions`.
- Clean stdout: `CurrentContributionDataTest.withFormatJsonThroughDiggerOutputsOnlyJson` (red before the root-welcome change).
- Discovery: `GuideTest.guidePointsToSettingsFileGenerator`.
- Gap: the `.zgt` chain across both binaries was exercised manually (JVM smoke run), not by an automated test; its Digger half is `mergeIntoFileKeepsKeysDiggerDoesNotKnow`.

## Execution log

- Origin: TOOL-75 closed issue #410's core need (one committed file read by every entry point, with named-setting errors for invalid story/ease patterns); the generator was split out as a discoverability follow-up by user direction.
- Decision (user): no shared-file generator in either CLI. Digger's `--merge` keeps keys it does not know (`$schema`, Tagger settings), so running Tagger then Digger into `.zgt` produces one combined file without either tool emitting the other's keys. Tagger's merge drops unknown keys, so the order matters; documented in the guide and README. Schemas remain the discovery surface for the shared file's full key set.
- Deliberate differences from Tagger: merge preserves unknown keys and the existing key order, appending missing defaults (minimal diff for a committed file); a malformed file under `--merge` fails with `Failed to parse <file> file: ...` instead of a stack trace. an empty target counts as absent, so `digger generate-settings-file > .digger` works (the shell creates the file first; Tagger refuses it). Kept: writes to `PWD` like Tagger, and refuses a target with content even for stdout output without `--merge`.
- Finding and reversal: the round trip appeared to lose Digger's case-insensitive default matching (defaults are `IGNORE_CASE` regexes, file patterns compile without options). The user first chose inline `(?i:...)` defaults for both tools plus npm `engines` >=23 (Node regex modifiers). Then the new round-trip scenario passed with plain patterns: `MessageDigger` recombines every pattern into one `IGNORE_CASE` regex, so Digger ignores case regardless of source. With that correction the user dropped `(?i:...)` and the engines change. The remaining gap (Tagger Gradle plugin compiles `.tagger` patterns case-sensitively, including generated defaults) belongs to [TOOL-78](../work/TOOL-78-commit-pattern-case-sensitivity.md), whose description of Digger was corrected.
- Refactor: `diggerDefaultConfig` moved from `convention-schema` to `digger-json` (which now depends on `digger-core`, as `tagger-json` depends on `tagger-core`), so the schema defaults, generator output, and tests share one definition.
- Finding fixed: the root `digger` command printed "Welcome to Digger CLI." before every subcommand, corrupting redirected `generate-settings-file` output and `digger current-contribution-data --format=json`. It now prints only without a subcommand, like Tagger (`CurrentContributionDataTest.withFormatJsonThroughDiggerOutputsOnlyJson`).
- Evidence: the shared-spec scenario `diggerFileWithDefaultSettingsKeepsDefaultBehavior` (JVM CLI, JS CLI, Gradle) runs once without and once with a `.digger` of the defaults and requires the same contribution (Minor, `TICKET-75`, ease 3 from `[MINOR]`/`[Patch]` commits); confirmed discriminating by narrowing the default `easeRegex`. Merge null-replacement was confirmed discriminating by mutation. A manual JVM smoke run of the documented `.zgt` chain produced a combined file and the expected contribution.
- Final refactor review (subagent): 0 critical/major, 9 minor. Fixed: empty target treated as absent (shell redirection), docs state the refusal also applies when printing, key-order assertion, CLI round trip through real generator output, merge test renamed for null replacement, stdout test decodes instead of re-encoding. Kept: ~25 lines parallel to Tagger's command (merge rules differ; `cli-tools` has no Clikt/serialization dependency); non-object-file message left generic.
- Closed after full `./gradlew check`.
