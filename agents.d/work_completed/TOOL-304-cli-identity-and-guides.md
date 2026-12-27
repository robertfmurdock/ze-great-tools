# TOOL-304 — Derive CLI identity and share guide resources

**Work card protocol: 8**

## Goal

Let CLI authors specify descriptions, keywords and exceptional package settings once while keeping the existing npm, JVM and native command names. Proposed from TOOL-300.

## Flow

Derive command from the module name and namespace from the command. Reuse both for npm metadata, JVM scripts, native entry points and Linux fingerprints. Each guided CLI declares the guide on commonMain. Native packaging and tests take guide resources from the same source set.

## Constraints and acceptance evidence

Preserve all package metadata, Work Cards filenames, guide content and local source maps. Keep the explicit package name used by plugin fixtures. Preserve exact help file selection, including when unrelated files exist beside the guide. Confirm a changed guide affects the correct release fingerprint. A fourth CLI would also need versioned inventory handling in [CliPlan](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/CliPlan.kt) before changing package membership.

## Outcome

RoB approved both TOOL-300 migrations. The internal [npm CLI convention](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/NpmCliPlugin.kt) now derives scoped package, command and namespace and keeps five extension fields. [Digger](../../command-line-tools/digger-cli/build.gradle.kts) and [Tagger](../../command-line-tools/tagger-cli/build.gradle.kts) opt into the named guide. [Work Cards](../../command-line-tools/work-cards-cli/build.gradle.kts) retains its package exceptions. The [CLI root](../../command-line-tools/build.gradle.kts) and [native tests](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/CliVerification.kt) consume commonMain resources directly. Two guide-copy tasks are gone. The public comparison plugin is unchanged.

**Independent review** — The TOOL-304 reviewer found the explicit package override now matched the default. The fixture uses a distinct override and checks both metadata fields on configuration cache reuse. A follow-up review confirmed Gradle skipped stale processed launchers. I declared the executable path as an input and verified the incremental repair and repeat locally without another independent pass.

## Execution log

- [Plugin tests](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/NpmCliPluginTest.kt) initially received sample-tool-cli instead of @continuous-excellence/sample-tool. The new fixture checks the hyphenated bin path, repository directory, and JS and JVM resource selection with a local file and an unrelated sibling beside the guide.
- A fresh npm link passed, but reusing the prefix after Kotlin sync left Digger and Work Cards at 0644. The fixture reproduced it with a non-executable source. jsProcessResources now sets the launcher mode before synchronization. See [verification correction](../failure-log.md#tool-303-and-tool-304).
- Changing only Digger’s guide in a disposable copy changed only Digger’s linuxX64 fingerprint on configuration cache reuse. Linux binaries were not run on macOS.
- All six version 9.8.7 archives still matched the pre-migration baseline byte for byte. After two builds into the existing isolated prefix including configuration cache reuse, all three linked commands had mode 0755, matching documentation, version and help. Both guided commands returned their guide content.
- Repository check passed with in-process Kotlin compilation, including 31 macOS ARM64 native distribution tests covering installed commands and JVM comparisons. The three linked commands remained executable after this separate rebuild.
