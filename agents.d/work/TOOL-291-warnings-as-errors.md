# TOOL-291 — Let callers fail on any tool warning, including upcoming major changes

**Work card protocol: 7**

## Goal

Let a caller of any Tools adapter opt into failing when the tool warns, so CI catches problems that a log line would let through. Make every approved January 2027 major change ([TOOL-156](TOOL-156-january-major-removals.md)) warn on the current major when a caller relies on behavior that will change, especially an omitted setting whose default switches. Callers can then find and migrate each reliance before upgrading and enforce that with the same setting.

Compatibility: no major change. `warningsAsErrors` defaults to false everywhere. New warnings only report: they don't change results, outputs, defaults or exit codes unless the caller opts in. Existing Tagger `warningsAsErrors` behavior is unchanged.

Dogfood in this repository: enable the setting for every tool Tools applies to itself and resolve each warning that results.

## Flow

1. The caller enables `warningsAsErrors` in their usual configuration. CLI: `--warnings-as-errors=true` or `"warningsAsErrors": true` in `.tagger`, `.digger` or `.work-cards` (a flag overrides the file). Gradle: `tagger`, `digger`, `workCards`, `fingerprintConfig` or `certifier` configuration; GitHub Checks follows its environment configuration.
2. The tool runs normally and reports every warning through one warning path per adapter.
3. Deprecation warnings join the same path when a caller relies on an approved major change:
   - Tagger `tag` with push scope omitted: the default switches from all tags to the requested tag (TOOL-195).
   - Digger reports with `requireFreshTags` omitted: verification becomes the default (TOOL-182).
   - Fingerprint aggregation with `publicationManifest` omitted: Maven inclusion becomes the default (TOOL-233).
   - Fingerprint with `includedProjects` restricted and `publicationProjects` omitted: Maven selection widens to all subprojects (TOOL-237).
   - Work Cards `--completion` (flag, settings key, Gradle property and option): deprecated in favor of `--sort` (TOOL-120).
   Each message names the change, the setting that keeps today's behavior and the one that adopts the future default.
4. When warnings were raised and the setting is off, the tool prints them and keeps its current result. When it's on, the tool fails: the CLI exits nonzero (JSON output reports a structured error) and the Gradle task throws.

## Constraints and acceptance evidence

- Shared specs in `tools-tests/<tool>-test` run against core and CLI on JVM and JS for Digger and Work Cards. Gradle TestKit covers each plugin. For each tool: an unchanged caller still gets today's output plus the warning, and an opted-in caller fails on the same warning. Explicit settings that pin either behavior produce no deprecation warning.
- Settings files accept `warningsAsErrors`, and the published convention schemas stay in sync (`checkConventionSchemas`).
- Repository dogfooding: `./gradlew check -q --console=plain` passes with every applied tool set to `warningsAsErrors`.
- Unapproved candidates get no warning, because none of their defaults is approved to change: Tagger provenance (TOOL-165), action force-snapshot (TOOL-164), strict selective inputs (TOOL-269) and Certifier verification (TOOL-177). Compile-time `@Deprecated` already covers library APIs (`Contribution.storyId`, `TaggerExtension.core`).
- Escalation tests feed a synthetic warning through each adapter's warning path. No production warning is needed to prove the feature, so any warning can later be removed with only its own emission test ([tool design](../context/TOOL_DESIGN.md#warnings)).

## Plan

1. Tagger: push-scope deprecation warning through the existing `warningsAsErrors` on CLI, Action and Gradle.
2. Digger: `warningsAsErrors` on CLI, `.digger` and Gradle, plus the `requireFreshTags` deprecation warning.
3. Work Cards: `warningsAsErrors` on CLI, `.work-cards` and Gradle, plus the `--completion` deprecation warning.
4. Fingerprint: `warningsAsErrors` on `fingerprintConfig`, plus the two Maven default warnings. GitHub Checks: warnings as errors for its configuration warning.
5. Certifier: `warningsAsErrors` on `installCert`.
6. Enable the setting in this repository, fix the resulting warnings, link from TOOL-156 and close out.

## Execution log

- 2026-12-23 — RoB requested the card and immediate delivery, ruled out any major change, and asked for the tool design guideline that all tools support warnings as errors. RoB then clarified that a tool supports the setting even without warnings, that escalation tests must not make any warning permanent by proxy, and that documentation of the setting must not enumerate which warnings exist.
