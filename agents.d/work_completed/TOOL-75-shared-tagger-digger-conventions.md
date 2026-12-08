# TOOL-75 — Design shared Tagger and Digger conventions

**Work card protocol: 4**

## Goal

Make consistent release/tag and commit-message conventions easier to configure when using Tagger and Digger together across CLI and Gradle, while preserving existing behavior and each tool's role. Determine whether a shared configuration capability is warranted and independently deliverable.

## Flow

A user chooses commit and release-tag conventions, configures the tools they use, then runs Tagger and Digger through CLI and/or Gradle. Matching inputs should be understandable and maintainable across those entry points. Begin by examining existing configuration and real workflows before specifying a format or precedence.

## Constraints and acceptance evidence

- Compare extending Tagger's existing `.tagger` file with a tool-neutral shared file and existing scripts or Gradle build logic. Include migration, compatibility, optional tool-specific settings, regex and tag semantics, precedence, and private Git-based use.
- Distinguish observed maintenance friction from demonstrated or hypothetical divergence. Exercise representative conventions through the relevant entry points and establish what each tool actually interprets; shared text alone does not guarantee identical semantics.
- Define an independently releasable outcome and boundary tests before implementing any capability. Preserve Digger's extraction-only behavior and downstream data shape.

## Plan

1. **Owner: implementing contributor.** Land "shared file carries every setting" after full validation.
2. Document file names, precedence, key scope, and the `.tagger` location change in both guides/READMEs and CLI help; full validation.
3. Final refactor review and closeout. Keep the card open until issue #410's requested Digger workflow has a disposition.

## Execution log

- Origin: [TOOL-74](../work_completed/TOOL-74-digger-extraction-conventions.md) exercised duplicated CLI and Gradle overrides and demonstrated divergent extraction when one value changed. The user wants consistent commit patterns, release/tag patterns, and a shared configuration experience, and asked to compare extending `.tagger` with a tool-neutral file.
- Investigation: A temporary repo with an annotated `1.0.0` tag followed by `feat: improve login TICKET-75 -4-`, and `minorRegex=feat:` configured separately, produced Tagger `1.1.0-SNAPSHOT` and Digger `Minor`, `TICKET-75`, ease 4 through both CLI and Gradle. This shows repeatable configuration, not field or boundary equivalence: Tagger inspects subjects and Git describe's annotated tags, whereas Digger inspects full messages and filters listed tags. Tagger has `implicitPatch` and `versionRegex`; Digger has story/ease/tag fields. Existing `.tagger` parsing rejects unknown fields in older releases, so extending it with Digger keys would break those releases. A new tool-neutral JSON file avoids that break and gives both tools one place for overlapping values; scripts/build logic avoid a new format but leave wiring to each user. The user chose automatic discovery with explicit options taking precedence. Proposed order: explicit options/extension, existing `.tagger` values for Tagger, shared file, defaults. Preserve existing `.tagger` location and behavior. Investigate shared-file location at each boundary and tag handling explicitly rather than claiming matching regexes imply identical results.
- Work in progress: `.ze-great-tools` is the candidate shared file. Digger CLI tests for current and all contributions failed first with missing `Minor` and then passed after reading the shared file. Gradle and Tagger integration, precedence and error-path tests, documentation, and full validation remain. Do not close [issue #410](https://github.com/robertfmurdock/ze-great-tools/issues/410) until its settings generation and validation requirements have been addressed or explicitly resolved with the user.
- Decision (user): support `.tagger`, `.digger`, `.ze-great-tools`, `.zegreattools`, `.zgt`. Every tool reads all of them. Own file (`.tagger` for Tagger, `.digger` for Digger) carries all of that tool's settings; the other tool's file and the shared file contribute only commit conventions (`majorRegex`, `minorRegex`, `patchRegex`, `noneRegex`). Precedence: explicit option/extension > own file > other tool's file > shared file > defaults. The three shared names are aliases; more than one present is an error. New files ignore unknown keys for forward compatibility; `.tagger` keeps rejecting unknown keys in Tagger.
- Digger slice: `loadDiggerConfig` in `digger-json` takes a file reader so the CLI (target directory) and Gradle plugin (`workingDirectory`) share discovery and precedence. Precedence tests were made discriminating (winning source is the only way to get `Minor`) and confirmed by reversing the order temporarily. Shared alias list is duplicated in `tagger-json` once Tagger lands, since there is no common module both json modules depend on.
- Landed: Digger slice (`c010a8e7`), then scenarios moved into `CurrentContributionTestSpec`/`AllContributionTestSpec` (`226f45a8`) so JVM CLI, JS CLI, and Gradle run the same cases; errors go through a `runCurrentContributionDataExpectingFailure` adapter. `digger-test` now uses `cli-tools`' existing `writeToFile` instead of a new helper.
- Tagger slice: `loadCommitConventions` in `tagger-json` (`.digger` > shared alias) feeds the CLI (`option ?: .tagger ?: conventions ?: default`) and the plugin (`.tagger` merged over conventions). Scenarios live in `CalculateVersionConventionFileTestSpec`, implemented by the CLI option, CLI `.tagger`, Gradle DSL, and Gradle `.tagger` tests.
- Decision (user): Tagger CLI reads `.tagger` from the target repository (git-repo argument, else `--git-repo`/`PWD`) instead of `PWD`, for both `calculate-version` and `tag`. `ConfigFileSource` resolves the directory lazily (Clikt finalizes arguments first and retries options that read unfinalized ones) and skips `--git-repo` itself to avoid a cycle. "Target repository" means the directory Tagger is pointed at, not Git's top level. `generate-settings-file` still writes to `PWD` since it has no target argument.
- Landed: Tagger slice (`bf752e07`). Audit against `885866fc` found no pre-existing test assertions changed; it did find the WIP had dropped `.default(...)` from Tagger's `--*-regex` options, removing `(default: …)` from help. Fixed by making `.tagger` and the convention files ordered Clikt value sources, restoring the original option declarations; `helpTextShowsCommitConventionDefaults` guards it.
- Decision (user): any shared file (`.ze-great-tools`/`.zegreattools`/`.zgt`) may hold every Tagger and Digger setting so one file can configure both tools. Each tool reads the keys it knows from it; the other tool's file still contributes only commit conventions. Precedence: option/extension > own file > other tool's file (commit conventions) > shared file > defaults. `tag` now also consults the shared file (`releaseBranch`, user identity). Lenient parsing means typos in the shared file are ignored; [TOOL-76](TOOL-76-convention-file-json-schemas.md) covers schemas that can flag them.
