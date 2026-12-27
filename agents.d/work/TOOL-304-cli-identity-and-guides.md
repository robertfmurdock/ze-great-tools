# TOOL-304 — Derive CLI identity and share guide resources

**Work card protocol: 8**

## Goal

Let CLI authors specify descriptions, keywords and exceptional package settings once while keeping the existing npm, JVM and native command names. Proposed from TOOL-300. Await RoB’s review before migration.

## Flow

Derive command from the module name and namespace from the command. Reuse both for npm metadata, JVM scripts, native entry points and Linux fingerprints. Each guided CLI declares the guide on commonMain. Native packaging and tests take guide resources from the same source set.

## Constraints and acceptance evidence

Preserve all package metadata, Work Cards filenames, guide content and local source maps. Keep the explicit package name used by plugin fixtures. Preserve exact help file selection, including when unrelated files exist beside the guide. Confirm a changed guide affects the correct release fingerprint. A fourth CLI would also need versioned inventory handling in [CliPlan](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/CliPlan.kt) before changing package membership.

## Plan

1. After review, simplify [NpmCliPlugin](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/NpmCliPlugin.kt), [CLI root](../../command-line-tools/build.gradle.kts), all three producers and [native verification](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/CliVerification.kt) together. Keep script names configured after Kotlin target declaration.
2. Verify equivalent JVM and npm archives at the same version, installed guides on JVM, Node and available native target, metadata and Linux fingerprint inputs. Check compatibility with TOOL-303 whichever lands first.
3. Run check and request independent review of target-specific resource and launcher behavior.

## Execution log

- Prototype reduced extension fields from 15 to 5, removed two guide-copy tasks and saved 64 nonblank lines. Setting script names before Kotlin defaults broke launcher names. Per-module late assignment restored all six archive hashes. The prototype included the whole guide directory, so constrain it before adoption.
