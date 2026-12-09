# TOOL-80 — Classify commits the same way in Tagger and Digger

**Work card protocol: 4**

## Goal

Finish the major release started by [TOOL-78](TOOL-78-commit-pattern-case-sensitivity.md): the same patterns should classify the same commit identically in Tagger and Digger, and a Gradle `Regex` should behave like the regex it is. Three gaps remain:

1. **Subject vs. full message.** Tagger classifies semver from the commit subject only (deliberate since `ac74826b`, so commit bodies can discuss `[major]` safely). Digger classifies semver from the whole message, so a body-only marker changes Digger's semver but not Tagger's version.
2. **Unified `versionRegex` must match the entire subject**, while individual patterns need only occur in it. Patterns without `.*` padding silently classify nothing.
3. **Digger drops per-pattern `Regex` options.** `MessageDigger` concatenates every pattern into one regex, so options a Gradle user sets (for example `DOT_MATCHES_ALL`, `COMMENTS`) are ignored. Tagger honors them, adding `IGNORE_CASE` (TOOL-78).

Compatibility: ships in the same unreleased `[major]` as TOOL-78. Digger contribution data can change for commits whose semver marker is only in the body.

## Flow

A user configures patterns (CLI option, Gradle DSL `Regex`, `.tagger`, `.digger`, or shared file) and runs any entry point.

- Tagger: `calculateNextVersion` classifies each commit subject with `VersionRegex.changeType`. Individual patterns: highest-priority pattern found anywhere in the subject. Unified pattern: every match in the subject is considered; the highest-priority named group that participated wins (matching how Digger reads its combined pattern).
- Digger: `MessageDigger.digIntoMessage` classifies semver from the subject with the same rule as Tagger's individual patterns. Story ID, ease, and co-authors still come from the full message. Each pattern is matched on its own with its own options plus `IGNORE_CASE` and `MULTILINE`; overlapping matches resolve as before (earliest start wins; at the same position semver > story ID > ease > co-author), so `[patch]` is never read as a story ID and an ease marker inside a story ID is not read as ease.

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
