# TOOL-78 — Make commit pattern case sensitivity consistent

**Work card protocol: 4**

## Goal

The same commit pattern should classify the same commit identically in the Tagger CLI, the Tagger Gradle plugin, and Digger (CLI and Gradle). Today the Tagger CLI compiles `majorRegex`/`minorRegex`/`patchRegex`/`noneRegex`/`versionRegex` with `RegexOption.IGNORE_CASE` (`command-line-tools/tagger-cli/.../CalculateVersion.kt`), while the Tagger plugin (`TaggerExtension.kt`) compiles them case-sensitively and Tagger core honors each regex's own options. Digger (CLI and Gradle) always matches case-insensitively: `MessageDigger` recombines every pattern into one `IGNORE_CASE` regex, dropping per-pattern options. Since [TOOL-75](../work_completed/TOOL-75-shared-tagger-digger-conventions.md), one shared file feeds all of them, so `"minorRegex":"feat:"` matches `FEAT: ...` in the Tagger CLI and Digger but not the Tagger plugin. A `.tagger` written by `tagger generate-settings-file` also makes the plugin case-sensitive for the default `[major]`-style markers, which match case-insensitively when no file is present. Resolve this deliberately, preserving compatibility where users likely depend on current behavior.

## Flow

A user writes a pattern once (option, extension, `.tagger`, `.digger`, or shared file) and runs any entry point; each computes the same semver classification for the same commit. Start by establishing current behavior and its history before choosing a direction.

## Constraints and acceptance evidence

- Investigate first: Git history for when and why the CLI added `IGNORE_CASE`, whether the plugin ever had it, whether default patterns (`[major]`, `[minor]`, ...) or docs imply either behavior, and whether Tagger core or tests already assume one. Record findings before choosing.
- Options to weigh: case-insensitive everywhere (matches CLI; could reclassify commits for Gradle/Digger users), case-sensitive everywhere (matches plugin/Digger; could change CLI versions), or explicit control (inline `(?i)` already works in Java and JS regexes; possibly a documented flag). Consider which change could silently alter computed versions or contribution data, and whether that warrants a major release or a deprecation path.
- Digger CLI also runs on JS: confirm the chosen behavior matches between JVM and JS regex engines.
- Evidence: a scenario in the shared specs (`CalculateVersionTestSpec`, `CurrentContributionTestSpec`) using a mixed-case commit, so every form factor proves the same result.

## Plan

1. **Owner: unassigned.** Investigate history and current behavior across entry points; record findings and a recommendation for the maintainer.
2. Implement the agreed behavior with shared-spec scenarios; update docs only where behavior is described.

## Execution log

- Origin: TOOL-75's final refactor review found the divergence; the user asked for a card to investigate and resolve it intelligently.
- Correction (TOOL-77): Digger was described as case-sensitive; tracing `MessageDigger` showed it always ignores case, and a `.digger` holding the generated defaults classifies `[MINOR]` like the built-in defaults (`CurrentContributionTestSpec.diggerFileWithDefaultSettingsKeepsDefaultBehavior`). The remaining divergence is the Tagger Gradle plugin. An inline `(?i:...)` default was considered and dropped: Node supports regex modifiers only from 23, and the gap belongs here.
