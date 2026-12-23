# TOOL-291 — Let callers fail on any tool warning, including upcoming major changes

**Work card protocol: 7**

## Goal

Let a caller of any Tools adapter opt into failing when the tool warns, so CI catches problems that a log line would let through. Make every approved January 2027 major change ([TOOL-156](TOOL-156-january-major-removals.md)) warn on the current major when a caller relies on behavior that will change, especially an omitted setting whose default switches. Callers can then find and migrate each reliance before upgrading and enforce that with the same setting.

Compatibility: no major change. `warningsAsErrors` defaults to false everywhere. New warnings only report: they don't change results, outputs, defaults or exit codes unless the caller opts in. Existing Tagger `warningsAsErrors` behavior is unchanged.

Dogfood in this repository: enable the setting for every tool Tools applies to itself and resolve each warning that results.

## Flow

1. The caller enables `warningsAsErrors` in their usual configuration. CLI: `--warnings-as-errors=true` or `"warningsAsErrors": true` in `.tagger`, `.digger` or `.work-cards` (a flag overrides the file). Action: `warnings-as-errors`. Gradle: the `tagger`, `digger` (both also read their settings file), `workCards` and `fingerprintConfig` extensions, and `tasks.installCert` for Certifier. GitHub Checks: `GRADLE_CHECKS_WARNINGS_AS_ERRORS=true` alongside its other environment settings.
2. The tool runs normally and reports every warning through one warning path per adapter.
3. Deprecation warnings join the same path when a caller relies on an approved major change:
   - Tagger `tag` with push scope omitted: the default switches from all tags to the requested tag (TOOL-195).
   - Digger reports with `requireFreshTags` omitted: verification becomes the default (TOOL-182).
   - Fingerprint aggregation with `publicationManifest` omitted: Maven inclusion becomes the default (TOOL-233).
   - Fingerprint with `includedProjects` restricted and `publicationProjects` omitted: Maven selection widens to all subprojects (TOOL-237).
   - Work Cards `--completion` (flag, settings key, Gradle property and option): deprecated in favor of `--sort` (TOOL-120).
   Each message names the change, the setting that keeps today's behavior and the one that adopts the future default.
4. When warnings were raised and the setting is off, the tool prints them and keeps its current result. When it's on, the tool fails: the CLI exits nonzero (JSON output reports `WARNINGS_AS_ERRORS`) and the Gradle task throws. Tagger `tag` and Certifier fail before any side effect. GitHub Checks fails the build when it finishes. Its only warning is its own configuration check; a failed exchange with GitHub is logged as a non-blocking error and never fails the build.

## Constraints and acceptance evidence

- Shared specs in `tools-tests/<tool>-test` run against core and CLI on JVM and JS for Digger and Work Cards. Gradle TestKit covers each plugin. For each tool: an unchanged caller still gets today's output plus the warning, and an opted-in caller fails on the same warning. Explicit settings that pin either behavior produce no deprecation warning.
- Settings files accept `warningsAsErrors`, and the published convention schemas stay in sync (`checkConventionSchemas`).
- Repository dogfooding: `./gradlew check -q --console=plain` passes with every applied tool set to `warningsAsErrors`.
- Unapproved candidates get no warning, because none of their defaults is approved to change: Tagger provenance (TOOL-165), action force-snapshot (TOOL-164), strict selective inputs (TOOL-269) and Certifier verification (TOOL-177). Compile-time `@Deprecated` already covers library APIs (`Contribution.storyId`, `TaggerExtension.core`).
- Escalation tests feed a synthetic warning through each adapter's warning path. No production warning is needed to prove the feature, so any warning can later be removed with only its own emission test ([tool design](../context/TOOL_DESIGN.md#warnings)).

## Plan

1. Write the component map and test walkthrough, and archive.

## Execution log

- 2026-12-23 — RoB requested the card and immediate delivery, ruled out any major change, and asked for the tool design guideline that all tools support warnings as errors. RoB then clarified that a tool supports the setting even without warnings, that escalation tests must not make any warning permanent by proxy, and that documentation of the setting must not enumerate which warnings exist.
- 2026-12-23 — Delivered the Tagger, Digger, Work Cards, Fingerprint, GitHub Checks and Certifier slices as separate commits. Each adapter routes warnings through one channel. Escalation tests feed it a synthetic warning: in-process CLI construction for the CLIs, an `@InternalToolsApi` `warn` or `configurationWarnings` seam for Gradle tasks, and `internal` seams exercised through `ProjectBuilder` for Fingerprint, whose bootstrap copy compiles without the annotations module. TestKit cannot restore a build script action that refers to plugin classes from the configuration cache, so synthetic warnings in build scripts are fed at configuration time or tested without the cache. Fault checks removing each escalation call failed the tests.
- 2026-12-23 — Digger cannot tell an explicit `requireFreshTags.set(false)` from its convention. Its convention now records when it supplies the default, a commented departure from the [data flow guidance](../context/PLAYBOOK_CODE_STYLE.md#data-flow). Making the property absent would have broken callers reading `get()`.
- 2026-12-23 — Dogfooding enabled the setting in `.tagger`, `.digger`, `.work-cards`, every `fingerprintConfig` and CI. The Maven selection warning fired in `command-line-tools` and `tools-plugins`. Each already selects every subproject, so `publicationProjects.set(emptySet())` left their publication fingerprints byte-identical. The manifest warning fired in each sub-build's standalone `aggregateFingerprints`, which nothing consumes. Those now include the Maven inventory as the root does. `./gradlew check` passes.
- 2026-12-23 — RoB confirmed that callers who enable Tagger `warningsAsErrors` are asking to fail on nonbreaking changes, so the push-scope warning escalates like any other.
- 2026-12-23 — Three of GitHub Checks' five warnings were transient, so the CI gate could fail a passing build when GitHub was slow. RoB agreed that checks only decorate the build: failed exchanges with GitHub, whatever the status code, are now non-blocking errors that the setting never escalates. Only the configuration check remains a warning, and CI keeps `GRADLE_CHECKS_WARNINGS_AS_ERRORS`. The rule is in the [warnings guideline](../context/TOOL_DESIGN.md#warnings).
- 2026-12-23 — RoB asked for consistent messages and seams. The [warnings guideline](../context/TOOL_DESIGN.md#warnings) now defines one format and one seam per adapter type, replacing the public `warn` functions and Digger's `reportingWarnings` described above. Digger, Work Cards and Certifier test escalation with the configuration cache on. Fingerprint tests it in-process. Tagger's tests ran without the cache until a follow-up added stored and reused runs, which passed without a production change.
- 2026-12-23 — The first Digger design never printed its deprecation warning under the configuration cache. Omission is now decided once at configuration time. See the [failure log](../failure-log.md#tool-291).
- 2026-12-23 — Fingerprint keeps `configurationWarnings` on `FingerprintTask` and `IndexPublicationFiles`, which only tests set. Moving ownership to the shared build service failed: the configuration cache recreates services at execution and drops what configuration registered. Service parameters survive but are shared, so every task would print warnings that belong to another.
- 2026-12-23 — Fingerprint's `configurationWarnings` changed from `@Internal` to `@Input`. A build cache hit from an explicit production-only run could otherwise skip the omission warning.
- 2026-12-23 — An independent review of the whole change raised ten findings. Failing tests confirmed the seven product defects now fixed. A subproject applying Fingerprint lost the root setting. Setting Tagger push scope on the task still warned that it was omitted. Work Cards `skill --install` wrote before escalating. Digger's extension methods and caller-registered report tasks never warned under the configuration cache. A second Fingerprint task reading a flagged KLIB passed and could be cached clean. A Work Cards task registered without the plugin failed on a missing input. Tagger failed without first printing its new warnings. Tests now also cover warnings raised during Fingerprint and Work Cards work, and a real build failing on a synthetic GitHub Checks warning. Tagger's shipped formats and its export before failure stay, recorded in [TOOL-156](TOOL-156-january-major-removals.md#candidate-register).
- 2026-12-23 — RoB asked that Gradle plugins follow Gradle conventions and CLIs follow CLI conventions. Gradle warnings now use `logger.warn`, so `-q` hides them. That reverses [TOOL-170](../work_completed/TOOL-170-work-cards-shallow-history.md) and the matching Digger choice, which logged incomplete-history warnings at quiet. An escalated failure still names each warning under `-q`.
