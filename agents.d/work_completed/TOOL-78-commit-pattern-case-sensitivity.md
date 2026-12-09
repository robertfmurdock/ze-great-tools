# TOOL-78 — Make commit pattern case sensitivity consistent

**Work card protocol: 4**

## Goal

The same commit pattern should classify the same commit identically in the Tagger CLI, the Tagger Gradle plugin, and Digger (CLI and Gradle). Today the Tagger CLI compiles `majorRegex`/`minorRegex`/`patchRegex`/`noneRegex`/`versionRegex` with `RegexOption.IGNORE_CASE` (`command-line-tools/tagger-cli/.../CalculateVersion.kt`), while the Tagger plugin (`TaggerExtension.kt`) compiles them case-sensitively and Tagger core honors each regex's own options. Digger (CLI and Gradle) always matches case-insensitively: `MessageDigger` recombines every pattern into one `IGNORE_CASE` regex, dropping per-pattern options. Since [TOOL-75](../work_completed/TOOL-75-shared-tagger-digger-conventions.md), one shared file feeds all of them, so `"minorRegex":"feat:"` matches `FEAT: ...` in the Tagger CLI and Digger but not the Tagger plugin. A `.tagger` written by `tagger generate-settings-file` also makes the plugin case-sensitive for the default `[major]`-style markers, which match case-insensitively when no file is present. Resolve this deliberately, preserving compatibility where users likely depend on current behavior.

## Flow

A user writes a version or message pattern once (CLI option, Gradle DSL `Regex`, `.tagger`, `.digger`, or shared file) and runs any entry point. Tagger CLI and plugin hand a `VersionRegex` to Tagger core, which matches commit subjects case-insensitively regardless of each `Regex`'s own options (`VersionRegex.ignoringCase()` in `calculateNextVersion`). Digger CLI and plugin hand patterns to `MessageDigger`, which applies `IGNORE_CASE` to each pattern ([TOOL-80](TOOL-80-commit-classification-parity.md) replaced its single combined regex). A user who needs exact case wraps that part of the pattern in an inline `(?-i:...)` group, which the JVM and Node 23+ both support; the npm packages declare `engines.node >=23.0.0`.

## Constraints and acceptance evidence

- Shared specs prove every form factor (Tagger CLI JVM/JS, Tagger plugin, Digger CLI JVM/JS, Digger plugin) gives the same result for a mixed-case commit, for option/DSL patterns and for shared-file patterns, and that `(?-i:...)` restores exact-case matching: `CalculateVersionTestSpec.replacedRegexIgnoresCase`, `unifiedGroupRegexIgnoresCase`, `inlineFlagMakesReplacedRegexCaseSensitive`; `CalculateVersionConventionFileTestSpec.sharedFilePatternsIgnoreCase`; `CurrentContributionTestSpec.sharedFilePatternsIgnoreCase`, `replacedRegexIgnoresCase`, `inlineFlagMakesReplacedRegexCaseSensitive`.
- `NpmCliPluginTest.packageJsonRequiresNodeThatSupportsInlineRegexModifiers` proves the generated `package.json` declares the Node floor. npm only warns on `engines` unless `engine-strict` is set; older Node fails at pattern compile only when a pattern uses `(?-i:...)`.
- Release: `[major]`. Tagger plugin users whose DSL `Regex` or file patterns relied on case-sensitive matching may see different computed versions; npm users on Node <23 are outside the declared support range.

## Outcome

Every entry point matches version and message patterns case-insensitively, keeping each `Regex`'s other options; `(?-i:...)` opts out, and the npm packages declare Node `>=23.0.0`. Landed in `d998fe39` (`[major]`, with TOOL-80's first slice). Related outcomes continued in [TOOL-80](TOOL-80-commit-classification-parity.md).

## Component map

- [`VersionRegex.ignoringCase`](../../tools/tagger-core/src/commonMain/kotlin/com/zegreatrob/tools/tagger/core/VersionRegex.kt) (new): rebuilds each pattern with `IGNORE_CASE` added to its options; `calculateNextVersion` in [`ChangeType.kt`](../../tools/tagger-core/src/commonMain/kotlin/com/zegreatrob/tools/tagger/core/ChangeType.kt) applies it once before classifying commits, so CLI strings, `.tagger`/shared-file strings, and Gradle `Regex` values all reach the same rule.
- Tagger CLI [`CalculateVersion.buildVersionRegex`](../../command-line-tools/tagger-cli/src/commonMain/kotlin/com/zegreatrob/tools/tagger/cli/CalculateVersion.kt) (changed): no longer adds `IGNORE_CASE` itself; core owns the rule.
- Digger [`MessageDigger.forMessages`](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/MessageDigger.kt) (reused, reshaped by TOOL-80): adds `IGNORE_CASE` per pattern.
- [`NpmCliPlugin`](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/NpmCliPlugin.kt) (changed): `nodeEngine` defaults to `>=23.0.0`, the first Node with inline regex modifiers.

## Test walkthrough

- A user writes `feat:` once and every form factor bumps minor for `FEAT: improve login`: [`CalculateVersionTestSpec`](../../tools-tests/tagger-test/src/commonMain/kotlin/com/zegreatrob/tools/tagger/CalculateVersionTestSpec.kt) `replacedRegexIgnoresCase` and `unifiedGroupRegexIgnoresCase` (failed on the Tagger plugin before the change), [`CalculateVersionConventionFileTestSpec.sharedFilePatternsIgnoreCase`](../../tools-tests/tagger-test/src/commonMain/kotlin/com/zegreatrob/tools/tagger/CalculateVersionConventionFileTestSpec.kt) (file path, also failed on the plugin), and [`CurrentContributionTestSpec`](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/CurrentContributionTestSpec.kt) `sharedFilePatternsIgnoreCase` and `replacedRegexIgnoresCase` (Digger parity).
- Opt-out: `inlineFlagMakesReplacedRegexCaseSensitive` in both specs, including JS on Node; `(?-i:feat):` leaves `FEAT:` unmatched (Tagger `1.2.4`; Digger `Patch` from a control commit).
- Packaging: [`NpmCliPluginTest.packageJsonRequiresNodeThatSupportsInlineRegexModifiers`](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/NpmCliPluginTest.kt) reads the generated `package.json`.
- Gap: npm only warns on `engines` unless `engine-strict` is set; older Node fails only when a pattern uses `(?-i:...)`.

## Execution log

- Origin: TOOL-75's final refactor review found the divergence; the user asked for a card to investigate and resolve it intelligently.
- Correction (TOOL-77): Digger was described as case-sensitive; tracing `MessageDigger` showed it always ignores case, and a `.digger` holding the generated defaults classifies `[MINOR]` like the built-in defaults (`CurrentContributionTestSpec.diggerFileWithDefaultSettingsKeepsDefaultBehavior`). The remaining divergence is the Tagger Gradle plugin. An inline `(?i:...)` default was considered and dropped: Node supports regex modifiers only from 23, and the gap belongs here.
- Findings (2026-12-08): case-insensitivity was the deliberate default. `c68f40d2` (2023-08) added it to Digger with mixed-case co-author tests; `5c2215b1` (2024-08) changed the plugin's default markers to `IGNORE_CASE`; the CLI was created with `IGNORE_CASE` on every user pattern (`1bb0093b`) and `ff7d96cc` unified the defaults. The plugin never applied it to user patterns: its DSL takes `Regex` objects, and the `.tagger` path (`9b9b24a2`, `e4f25204`, stated goal "matching CLI behavior") compiled strings with plain `Regex(pattern)`, contrary to that goal. Digger's DSL drops `Regex` options and documents it. No test exercised a mixed-case commit against a custom pattern. JVM (`CASE_INSENSITIVE | UNICODE_CASE`) and JS (`i`) agree for ASCII; `(?-i:...)` works on JVM and Node 23+, while bare `(?-i)` is rejected by JS.
- Decision (maintainer): ignore case everywhere in Tagger core, including DSL `Regex` objects, with `(?-i:...)` as the documented opt-out; raise the npm Node floor to 23; ship as one `[major]` commit. Tagger CLI's own `IGNORE_CASE` became redundant and was removed so core owns the rule.
