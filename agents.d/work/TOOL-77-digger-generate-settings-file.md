# TOOL-77 — Generate Digger and shared settings files

**Work card protocol: 4**

## Goal

Let users discover and adopt effective defaults without reading source: `digger generate-settings-file [--file[=<path>]] [--merge=true|false]`, mirroring `tagger generate-settings-file`, printing Digger's defaults (`majorRegex`, `minorRegex`, `patchRegex`, `noneRegex`, `storyIdRegex`, `easeRegex`, `tagRegex`, `label`) or writing `.digger`. Consider a way to write one shared file containing both tools' defaults. Requested in [issue #410](https://github.com/robertfmurdock/ze-great-tools/issues/410) item 1; reading the files shipped in [TOOL-75](../work_completed/TOOL-75-shared-tagger-digger-conventions.md).

## Flow

A user runs `digger generate-settings-file`, inspects the JSON, writes it to `.digger` (or merges missing defaults into an existing file), commits it, and both the Digger CLI and Gradle plugin read it through TOOL-75's discovery. The card ends when the command exists with help text and `digger guide` points to it.

## Constraints and acceptance evidence

- Match Tagger's command semantics (stdout by default, `--file` default name, `--merge`, refusal to overwrite) unless a deliberate difference is recorded. Note Tagger writes to `PWD`; decide whether Digger writes to `PWD` or a target directory.
- Generated output must round-trip: a test that writing then running a contribution command yields default behavior, and that `--merge` preserves user values.
- Decide whether a shared-file generator belongs in either CLI or neither; one tool emitting the other's keys couples their defaults. [TOOL-76](../work_completed/TOOL-76-convention-file-json-schemas.md) schemas may be the better discovery surface for the shared file.

## Plan

1. **Owner: unassigned.** Specify output and location choices, then implement `digger generate-settings-file` with tests mirroring Tagger's `GenerateSettingsFileTestSpec` where applicable.
2. Point `digger guide` to the command.

## Execution log

- Origin: TOOL-75 closed issue #410's core need (one committed file read by every entry point, with named-setting errors for invalid story/ease patterns); the generator was split out as a discoverability follow-up by user direction.
