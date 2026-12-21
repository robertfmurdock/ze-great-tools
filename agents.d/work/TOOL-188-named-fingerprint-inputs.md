# TOOL-188 — Fingerprint named classpaths and values without staging files

**Work card protocol: 6**

## Goal

Let a Gradle caller fingerprint several named classpaths and scalar values alongside sources, then identify which input changed. Use this API in the CLI build to remove the three dependency copies and generated toolchain properties file introduced by [TOOL-187](../work_completed/TOOL-187-reuse-fingerprint-for-cli-inputs.md). That rehearsal staged about 53 MiB to encode target membership in paths.

## Flow

1. A caller configures [FingerprintTask](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/FingerprintTask.kt) with sources, named file collections and named string values. For example, an application can supply `desktop` and `server` classpaths plus a `compiler` version. Accept lazy Gradle inputs and preserve producer dependencies.
2. Fingerprint includes each name and its associated content in the digest. The manifest from the same operation identifies the changed collection and entry or value name. A dependency shared by both collections remains visible in both.
3. The [CLI build](../../command-line-tools/build.gradle.kts) keeps one task per command. It selects local sources, resolves JVM, JS and Linux artifacts, and supplies Gradle, Kotlin and Java versions directly. Linux verification still produces `cli-inputs.tsv` before candidate substitution.
4. [Prepared preview](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PreviewPublication.kt) consumes the saved evidence with native targets disabled. [CliPlan](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/CliPlan.kt) owns compatibility, selection, retained origins and delivery checks.

## Constraints and acceptance evidence

- **Public API.** Demonstrate the [supported surface](../context/TOOL_DESIGN.md#supported-api-boundaries) in an unrelated Gradle build with two collections, a shared dependency, a private dependency and a value provider. Keep Kotlin targets, repository discovery, command grouping, release versions and registry policy outside Fingerprint. The example names and DSL spelling are open.
- **Identity and explanation.** Remove a shared entry from just one collection while leaving the union unchanged. Require a different digest and a manifest diff identifying the affected collection and file. Change only the compiler value and identify it by name. Preserve distinct same-named files. Define duplicate names, empty collections and ordering explicitly. Use unambiguous encoding. Checkout relocation and declaration order of named groups must leave evidence stable.
- **Gradle correctness.** Compare incremental and build-cache results with fresh uncached runs after an archive rename, a raw archive byte change that classpath normalization can ignore, a membership change and a scalar edit. Preserve the CLI's sensitivity to names and raw bytes. Verify producer tasks run when needed, configuration cache reuse works and unrelated tasks avoid resolution.
- **Compatibility.** Preserve existing digest and report behavior for callers that supply no named inputs. Compare against saved CLI v2 evidence. Prefer continuity where practical. If encoding changes, version the evidence, explain the one-time full selection and preserve old release retries. Missing or incompatible evidence must never authorize reuse.
- **Migration.** Compare staged and direct decisions on the same inputs. A Digger-only edit selects Digger, a shared toolchain edit selects every consumer and a candidate-only bump selects none against a compatible baseline. Rehearse Linux collection with explicit version and `-PnativeCli=linuxX64`, then stable planning without native targets. Use fixtures and dry runs for release effects. Verify from a clean build that no dependency staging or toolchain file is needed and ordinary checks gain no native prerequisites.

## Plan

1. Start with the two-collection membership change in a plugin functional test. Use it to settle the smallest API, input normalization and manifest contract. Deliver direct named inputs with an independent usage example and compatibility checks.
2. Migrate the CLI tasks, compare decisions and handle any evidence transition. Remove the Sync and WriteProperties wiring and temporary probes. Update [selection diagnosis](../context/GRADLE_PLAYBOOK.md#diagnosing-cli-selection) and run the repository check.

## Execution log

- 2026-12-20 — RoB welcomed extending Fingerprint after reviewing TOOL-187's staging tradeoff and asked for this follow-up. The reusable capability is naming inputs. Each consumer decides what those names mean.
