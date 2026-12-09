# TOOL-84 — Simplify commit regex extraction

**Work card protocol: 4**

## Goal

Simplify how Tagger and Digger turn configured commit patterns into results. Test whether the individual patterns can be composed into a single regex whose matches supply all extraction for each tool. If composition cannot preserve supported behavior with a simpler implementation, share subject classification and retain the matching logic Digger needs for metadata overlap.

## Flow

1. CLI options, Gradle DSL `Regex` values, and convention files resolve to effective patterns at the existing entry points. A configured `versionRegex` still controls subject classification by itself. Otherwise the individual major, minor, patch, and none patterns decide by priority.
2. Tagger applies subject classification to the commits in its selected Git range and uses the result in its version increment calculation. Digger uses the same subject classification for contribution data and extracts story ID, ease, and co-authors from the full message. Its metadata rules also use version markers to decide which overlapping matches to keep.
3. The composition experiment builds a regex from those effective patterns and checks whether its match stream can supply the same results. Use [Tagger classification](../../tools/tagger-core/src/commonMain/kotlin/com/zegreatrob/tools/tagger/core/ChangeType.kt), [Digger extraction](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/MessageDigger.kt), and [shared named-group selection](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/SemverGroups.kt) as the baseline.

## Constraints and acceptance evidence

- Prototype on JVM and Node. Compare observable version increments and extracted contribution fields against the existing implementation. Cover defaults, an explicit unified pattern, and individual custom patterns. Use existing CLI and Gradle specs to verify any production change still receives the effective configuration through normal entry points.
- Challenge composition with patterns that match at the same offset, partially overlapping version markers, zero-width matches, numbered backreferences, and named groups reused across separate patterns. Start with `minorRegex = ab`, `majorRegex = bc`, subject `abc`. Independent matching finds both and major wins, while a consuming alternation can hide the later match. Check preservation of scoped case opt-outs and JVM `Regex` options such as `LITERAL` and `COMMENTS`. Record the smallest counterexample for any approach that fails.
- Preserve subject-only version classification and full-message metadata. Check a body-only version marker alongside valid body metadata, and exercise absent, equal, contained, and partially overlapping spans. Revisit the padded-group case from [TOOL-81](../work_completed/TOOL-81-check-runtime-without-losing-confidence.md) with a version marker and a story ID inside the same named group. If the configured pattern cannot distinguish their roles, record that limit and keep the documented narrow-group guidance.
- Check whether Digger's added `MULTILINE` changes subject classification with anchors and a separator recognized by the regex engine. Pin any confirmed divergence at the classifier boundary before reconciling it under the shared subject contract. Preserve Digger's full-message anchor behavior.
- If the chosen design still uses JS match indices, record the runtime requirement and check it against existing supported targets. The CLI's Node 23 minimum already covers match indices. A broader standalone JS compatibility commitment needs evidence of a supported consumer and runtime.
- A production change must make the classification or extraction path easier to follow while preserving the verified contract. Run the focused JVM and JS checks and `./gradlew check -q --console=plain`. If no simplification meets that bar, close with the prototype results and the behavior each rejected design loses.

## Outcome

Tagger and Digger use one subject classifier. Individual patterns are evaluated independently in priority order, and an explicit unified pattern still decides by the highest participating named group. Digger keeps the full-message token scan for metadata and applies multiline matching at that boundary. Subject matching preserves explicitly supplied regex options and no longer adds multiline in Digger.

## Component map

1. Tagger's [version increment calculation](../../tools/tagger-core/src/commonMain/kotlin/com/zegreatrob/tools/tagger/core/ChangeType.kt) gets configured patterns via [VersionRegex](../../tools/tagger-core/src/commonMain/kotlin/com/zegreatrob/tools/tagger/core/VersionRegex.kt). It prepares one classifier per selected commit range and maps each classification to a version change.
2. Digger's [MessageDigger](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/MessageDigger.kt) prepares the same classifier once per configuration and passes it each full commit message. Its full-message scan uses the separate multiline version-marker spans to resolve metadata overlaps.
3. [CommitSubjectClassifier](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/CommitSubjectClassifier.kt) preserves regex options, adds case-insensitivity, and extracts the trimmed first line. It owns individual pattern priority and delegates unified group selection to the existing helper.

## Test walkthrough

- The shared CLI and Gradle specs exercise custom individual and unified patterns, case opt-outs, and settings-file configuration. Tagger's [increment tests](../../tools/tagger-core/src/commonTest/kotlin/com/zegreatrob/tools/tagger/core/VersionIncrementTest.kt) cover subject-only matching and the mapping to version changes.
- [MessageDiggerTest](../../tools-tests/digger-core-test/src/commonTest/kotlin/com/zegreatrob/tools/digger/MessageDiggerTest.kt) keeps the independent-pattern overlap example as a regression. The previous greedy-story and unified-span tests continue to verify the metadata precedence rules on JVM and Node.
- [MessageDiggerRegexOptionsTest](../../tools-tests/digger-core-test/src/jvmTest/kotlin/com/zegreatrob/tools/digger/MessageDiggerRegexOptionsTest.kt) verifies that JVM subject anchors do not acquire implicit multiline behavior. Before the fix, NEL inside the first line allowed an anchored minor pattern to match. The existing literal and comments option tests cover preservation of caller-supplied options.

## Execution log

- Follow-up to [TOOL-78](../work_completed/TOOL-78-commit-pattern-case-sensitivity.md), [TOOL-80](../work_completed/TOOL-80-commit-classification-parity.md), and [TOOL-81](../work_completed/TOOL-81-check-runtime-without-losing-confidence.md). The maintainer proposed testing whether both tools could build one regex from the configured patterns and use its matches as the sole source of extraction. The earlier Digger alternation dropped per-pattern options. The later cursor scan fixed a greedy story-ID regression. Both findings are compatibility checks for the experiment.

- A temporary Kotlin prototype ran on JVM and Node. On `abc`, composing minor `ab` and major `bc` as a consuming alternation yielded Minor instead of Major. A lookahead recovered Major in that example. Independent matching also classified an empty major match at the same offset as a consuming minor match. Wrapping `^(a)\1$` in a new named capture changed the numbered backreference, and lookaheads combining separately valid expressions with the same named group failed to compile. A working general composer would need to preserve each pattern's matching options and capture namespace as well as match positions and precedence.
- The Digger prototype kept an earlier-starting story token when a unified group overlapped only its end. A broad group on `[MID] [ABC-123]` yielded `MID` as the story ID because both bracketed values qualified. The guide's narrow-group advice still applies. The supported Node CLI has match indices. No standalone JS runtime without indices was verified.
- Chose independent pattern matching behind one subject classifier. Kept the full-message scan and its precedence because it handles metadata independently of subject classification. The JVM anchor regression failed before this change and passed with it. Focused Digger and Tagger core suites passed on JVM and Node.
- Independent Testmints review checked the overlap and anchor assertions against their plausible regressions and traced Digger token precedence. It found no actionable issues. The full Gradle check passed.
