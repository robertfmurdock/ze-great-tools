# TOOL-80 — Classify commits the same way in Tagger and Digger

**Work card protocol: 4**

## Goal

Finish the major release started by [TOOL-78](TOOL-78-commit-pattern-case-sensitivity.md): the same patterns should classify the same commit identically in Tagger and Digger, and a Gradle `Regex` should behave like the regex it is. Three gaps remain:

1. **Subject vs. full message.** Tagger classifies semver from the commit subject only (deliberate since `ac74826b`, so commit bodies can discuss `[major]` safely). Digger classifies semver from the whole message, so a body-only marker changes Digger's semver but not Tagger's version.
2. **Unified `versionRegex` must match the entire subject**, while individual patterns need only occur in it. Patterns without `.*` padding silently classify nothing.
3. **Digger drops per-pattern `Regex` options.** `MessageDigger` concatenates every pattern into one regex, so options a Gradle user sets (for example `DOT_MATCHES_ALL`, `COMMENTS`) are ignored. Tagger honors them, adding `IGNORE_CASE` (TOOL-78).

4. **Digger has no `versionRegex`.** A shared or `.tagger` file's unified pattern drives Tagger but Digger silently falls back to the `[major]`-style defaults. Adding it later would change Digger data for such repositories, so it lands in this major.

Compatibility: ships in the same unreleased `[major]` as TOOL-78. Digger contribution data can change for commits whose semver marker is only in the body.

## Flow

A user configures patterns (CLI option, Gradle DSL `Regex`, `.tagger`, `.digger`, or shared file) and runs any entry point.

- Tagger: `calculateNextVersion` classifies each commit subject with `VersionRegex.changeType`. Individual patterns: highest-priority pattern found anywhere in the subject. Unified pattern: when set it alone decides; every match in the subject is considered and the highest-priority named group that participated wins.
- Digger: `MessageDigger.digIntoMessage` classifies semver from the subject with the same rules as Tagger: a `versionRegex` (CLI `--version-regex`, Gradle `versionRegex`, `.digger`, `.tagger`, or shared file) alone decides through the shared `Regex.highestSemverGroup` in digger-core, otherwise the individual patterns. Story ID, ease, and co-authors still come from the full message. Each pattern is matched on its own with its own options plus `IGNORE_CASE` and `MULTILINE`; matches are scanned from a cursor that restarts after each accepted match, like the former combined regex (earliest start wins; at the same position semver > story ID > ease > co-author), so `[patch]` is never read as a story ID and an ease marker inside a story ID is not read as ease.

## Constraints and acceptance evidence

- Shared specs (`CalculateVersionTestSpec`, `CurrentContributionTestSpec`) cover each gap across all form factors: body-only marker ignored by Digger semver while story ID/co-authors from the body still count; unified pattern without `.*` padding classifies; a Gradle/CLI pattern whose behavior depends on a non-case option is honored by Digger. CLI option strings cannot carry options, so the option scenario needs an inline flag in CLI adapters and a `Regex` option in Gradle adapters, or is limited to Gradle with the gap recorded.
- Existing `MessageDigger` and contribution specs keep passing, proving overlap precedence survives the move away from one combined regex.
- Docs: Digger guide's "options are not carried over" sentence and any description of what part of a message is classified.

## Plan

1. **Owner: Claude.** Digger classifies semver from the subject and honors per-pattern options (gaps 1 and 3 share the `MessageDigger` rewrite).
2. Tagger unified `versionRegex` uses find-all semantics (gap 2).
3. Closeout review for this card and TOOL-78, then archive both.

## Execution log

- Origin (2026-12-08): during TOOL-78 the maintainer chose to fold nearby breaking changes into the same major release: subject-only classification in Digger, honoring `Regex` options as the nicer data type, and a natural resolution of the unified regex's full-match rule. Raising the Node floor past 23 was declined: the floor states minimum functionality, not a recommendation.
- Landed `d998fe39` (with TOOL-78, one `[major]` commit): `MessageDigger` matches each pattern separately, semver from the subject (`CurrentContributionTestSpec.semverComesFromCommitSubjectWhileStoryIdMayComeFromBody`), per-pattern options honored (`MessageDiggerRegexOptionsTest`); Tagger unified regex uses find-all (`CalculateVersionTestSpec.unifiedGroupRegexMayMatchPartOfSubject`). Verified: the default rule is expressible as an unpadded unified regex only with find-all; the `.*`-padded form behaves the same before and after.
- Evidence limit: option evidence is core-level and JVM-only. Common Kotlin `RegexOption` has only `IGNORE_CASE` and `MULTILINE` (both always applied), and CLI/file patterns are strings, so only a Gradle `Regex` can carry other options; the plugin passes it to `MessageDigger` unchanged.
- Final refactor review found a regression in the first rewrite: each pattern's precomputed `findAll` skipped matches starting inside a rejected span, so a greedy story-ID regex lost `ABC-123` after `[patch]`. Fixed with a cursor scan (`MessageDiggerTest.greedyStoryIdRegexStillFindsStoryAfterSemverMarker`); `easeMarkerInsideStoryIdIsNotEase` pins the overlap rule. Also made `VersionRegex.changeType` internal so no caller skips case-insensitivity, and corrected "commit message" to "commit subject" in docs.
- Known gaps, not in scope: only Digger strips JS-style `/pattern/` delimiters.
- Decision (maintainer, to avoid accidents): a configured `versionRegex` alone decides. Previously a unified pattern that cannot match empty (e.g. an alternation) fell back to the individual `[major]`-style patterns when it found nothing (`CalculateVersionTestSpec.unifiedGroupRegexAloneDecidesWhenItFindsNothing`). History: the fallback existed since `f6f66aae` (2023-09), but `.*`-padded all-optional patterns always matched empty, so in practice the unified regex usually overrode.
- Gap 4 (maintainer, 2026-12-08: add it now so later support is not a breaking change): Digger accepts `versionRegex` from every entry point, validated for all four groups, and Tagger reads it from `.digger`. The find-all rule moved to digger-core (`highestSemverGroup`, `containsAllSemverGroups`) and Tagger reuses it. Schema descriptions now say commit subjects. Evidence: `CurrentContributionTestSpec.versionRegexAloneDecidesSemver`, `sharedFileVersionRegexDecidesSemver`, `taggerFileVersionRegexDecidesSemver`; `CalculateVersionConventionFileTestSpec.diggerFileVersionRegexConfiguresTagger`; `MessageDiggerTest.versionRegexAloneDecidesSemver`, `versionRegexWithoutAllGroupsWillFail`.
