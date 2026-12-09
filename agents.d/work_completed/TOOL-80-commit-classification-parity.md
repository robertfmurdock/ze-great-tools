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

## Outcome

Tagger and Digger classify a commit's semver identically from the same patterns: case-insensitive, from the commit subject, with a configured `versionRegex` alone deciding by find-all and highest-priority group. Gradle `Regex` options are honored, and patterns are ordinary regexes everywhere. Shipped as unreleased `[major]` commits `d998fe39`, `face2191`, `fc5a7bb0`, and `2b76ebd9`, plus the `[patch]` review fix `d148f824`. Follow-up: [TOOL-81](../work/TOOL-81-check-runtime-without-losing-confidence.md) (check runtime).

## Component map

```
CLI options / Gradle Regex / .tagger / .digger / shared file
  ├─ Tagger: loadConventionConfig → CalculateVersion.buildVersionRegex | TaggerExtension → VersionRegex
  │    └─ calculateNextVersion → VersionRegex.ignoringCase → changeType(subject)
  │         └─ unified? highestSemverGroup : individual containsMatchIn
  └─ Digger: loadDiggerConfig → DiggerConfig.messageDigger | DiggerExtension → MessageDigger
       └─ digIntoMessage: semverOf(subject) via highestSemverGroup or individual; tokens(full message) cursor scan
```

- [`SemverGroups.kt`](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/SemverGroups.kt) (new): `highestSemverGroup` finds every match and returns the highest-priority named group; `containsAllSemverGroups` validates unified patterns. Called by both cores so the unified rule lives once.
- [`MessageDigger`](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/MessageDigger.kt) (rewritten): compiles each pattern with its own options plus `IGNORE_CASE`/`MULTILINE` (`forMessages`); `semverOf` reads the subject (unified regex alone when set); `tokens`/`firstToken` scan the full message from a cursor, earliest match first and semver > story ID > ease > co-author at a tie, so semver markers block story IDs as the old combined regex did.
- [`ChangeType.kt`](../../tools/tagger-core/src/commonMain/kotlin/com/zegreatrob/tools/tagger/core/ChangeType.kt) (changed): `changeType` is internal; when `unified` is set it alone decides through `highestSemverGroup`.
- [`DiggerConfig`](../../tools/digger-json/src/commonMain/kotlin/com/zegreatrob/tools/digger/json/DiggerConfig.kt) and Tagger's [`ConventionFiles.kt`](../../tools/tagger-json/src/commonMain/kotlin/com/zegreatrob/tools/tagger/json/ConventionFiles.kt) (changed): `versionRegex` is a commit convention each tool reads from the other's file; [`schemas/`](../../schemas/) regenerated with subject wording.
- Entry points: Digger CLI `--version-regex` on both contribution commands into [`DiggerCoreFactory`](../../command-line-tools/digger-cli/src/commonMain/kotlin/com/zegreatrob/tools/digger/cli/DiggerCoreFactory.kt); Gradle `versionRegex` in [`DiggerExtension`](../../tools/digger-plugin/src/main/kotlin/com/zegreatrob/tools/digger/DiggerExtension.kt). Both pass patterns to `MessageDigger` unchanged.

## Test walkthrough

- Outermost, every form factor (Digger CLI JVM/JS, Digger plugin; Tagger CLI JVM/JS, Tagger plugin) through the shared specs:
  - [`CurrentContributionTestSpec`](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/CurrentContributionTestSpec.kt): `semverComesFromCommitSubjectWhileStoryIdMayComeFromBody` (body `[major]` ignored, body story ID kept: `Patch`/`TICKET-80`); `versionRegexAloneDecidesSemver`, `sharedFileVersionRegexDecidesSemver`, `taggerFileVersionRegexDecidesSemver` (`[major] improve MID-tier login` → `Minor`); `patternStartingWithSlashIsAnOrdinaryRegex` (`/api/` does not match `api`, `[patch]` control → `Patch`).
  - [`CalculateVersionTestSpec`](../../tools-tests/tagger-test/src/commonMain/kotlin/com/zegreatrob/tools/tagger/CalculateVersionTestSpec.kt): `unifiedGroupRegexMayMatchPartOfSubject` (unpadded marker mid-subject → `1.3.0`); `unifiedGroupRegexAloneDecidesWhenItFindsNothing` (`[minor]` subject, alternation pattern → `1.2.3-SNAPSHOT`); `patternStartingWithSlashIsAnOrdinaryRegex`. [`CalculateVersionConventionFileTestSpec.diggerFileVersionRegexConfiguresTagger`](../../tools-tests/tagger-test/src/commonMain/kotlin/com/zegreatrob/tools/tagger/CalculateVersionConventionFileTestSpec.kt) proves Tagger reads `.digger`'s unified pattern.
- Core, where precedence and options live:
  - [`MessageDiggerTest`](../../tools-tests/digger-core-test/src/commonTest/kotlin/com/zegreatrob/tools/digger/MessageDiggerTest.kt): `greedyStoryIdRegexStillFindsStoryAfterSemverMarker` (the review's regression), `easeMarkerInsideStoryIdIsNotEase`, `versionRegexAloneDecidesSemver`, `versionRegexWithoutAllGroupsWillFail`; the pre-existing cases (`includingStoryIdAndPatchWorksAsExpected`, `includingMajorAndStoryIdWorksAsExpected`, `canGetAllGroupsFromRegex`) pin the overlap rules the rewrite kept.
  - [`MessageDiggerRegexOptionsTest`](../../tools-tests/digger-core-test/src/jvmTest/kotlin/com/zegreatrob/tools/digger/MessageDiggerRegexOptionsTest.kt) (JVM only): `LITERAL` and `COMMENTS` change the outcome, so dropped options fail.
- Evidence gaps: option evidence is core-level and JVM-only (see log). Co-authors from the body are covered by pre-existing specs, not re-asserted here.

## Execution log

- Origin (2026-12-08): during TOOL-78 the maintainer chose to fold nearby breaking changes into the same major release: subject-only classification in Digger, honoring `Regex` options as the nicer data type, and a natural resolution of the unified regex's full-match rule. Raising the Node floor past 23 was declined: the floor states minimum functionality, not a recommendation.
- Landed `d998fe39` (with TOOL-78, one `[major]` commit): `MessageDigger` matches each pattern separately, semver from the subject (`CurrentContributionTestSpec.semverComesFromCommitSubjectWhileStoryIdMayComeFromBody`), per-pattern options honored (`MessageDiggerRegexOptionsTest`); Tagger unified regex uses find-all (`CalculateVersionTestSpec.unifiedGroupRegexMayMatchPartOfSubject`). Verified: the default rule is expressible as an unpadded unified regex only with find-all; the `.*`-padded form behaves the same before and after.
- Evidence limit: option evidence is core-level and JVM-only. Common Kotlin `RegexOption` has only `IGNORE_CASE` and `MULTILINE` (both always applied), and CLI/file patterns are strings, so only a Gradle `Regex` can carry other options; the plugin passes it to `MessageDigger` unchanged.
- Final refactor review found a regression in the first rewrite: each pattern's precomputed `findAll` skipped matches starting inside a rejected span, so a greedy story-ID regex lost `ABC-123` after `[patch]`. Fixed with a cursor scan (`MessageDiggerTest.greedyStoryIdRegexStillFindsStoryAfterSemverMarker`); `easeMarkerInsideStoryIdIsNotEase` pins the overlap rule. Also made `VersionRegex.changeType` internal so no caller skips case-insensitivity, and corrected "commit message" to "commit subject" in docs.
- Decision (maintainer, to avoid accidents): a configured `versionRegex` alone decides. Previously a unified pattern that cannot match empty (e.g. an alternation) fell back to the individual `[major]`-style patterns when it found nothing (`CalculateVersionTestSpec.unifiedGroupRegexAloneDecidesWhenItFindsNothing`). History: the fallback existed since `f6f66aae` (2023-09), but `.*`-padded all-optional patterns always matched empty, so in practice the unified regex usually overrode.
- Gap 4 (maintainer, 2026-12-08: add it now so later support is not a breaking change): Digger accepts `versionRegex` from every entry point, validated for all four groups, and Tagger reads it from `.digger`. The find-all rule moved to digger-core (`highestSemverGroup`, `containsAllSemverGroups`) and Tagger reuses it. Schema descriptions now say commit subjects. Evidence: `CurrentContributionTestSpec.versionRegexAloneDecidesSemver`, `sharedFileVersionRegexDecidesSemver`, `taggerFileVersionRegexDecidesSemver`; `CalculateVersionConventionFileTestSpec.diggerFileVersionRegexConfiguresTagger`; `MessageDiggerTest.versionRegexAloneDecidesSemver`, `versionRegexWithoutAllGroupsWillFail`.
- Delimiters (maintainer: removing Digger's stripping is the safe direction): `MessageDigger` stripped a leading `/` through the last `/` (a 2024 Kotlin/JS `toString()` workaround, `62944c59`), dropping trailing flags and mangling patterns such as `/api/ change`. Patterns are now ordinary regexes in both tools (`patternStartingWithSlashIsAnOrdinaryRegex` in both shared specs).
