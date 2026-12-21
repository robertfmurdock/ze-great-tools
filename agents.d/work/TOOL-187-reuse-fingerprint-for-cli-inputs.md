# TOOL-187 — Reuse Fingerprint for CLI inputs and remove duplicate hashing

**Work card protocol: 6**

## Goal

A maintainer can tell which shipped inputs changed for each command and why, without maintaining a second fingerprint implementation in this build. Reuse existing Fingerprint capabilities first. Move generally useful missing behavior into the plugin where a caller outside this repository can use it. Finish by migrating the CLI build and deleting the redundant path.

## Flow

1. Today Linux verification runs [cliReleaseInputs](../../command-line-tools/build.gradle.kts). It resolves JVM, JS and Linux dependencies, finds local sources and packaging inputs, sorts files and computes its own SHA-256 per command. [TOOL-185](../work_completed/TOOL-185-selective-cli-publication.md) records why the existing project report alone was insufficient.
2. Trace one command from its declared inputs to an explanation of a change. [FingerprintTask](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/FingerprintTask.kt) already accepts sources, classpaths and published artifacts. [FingerprintPlugin](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/FingerprintPlugin.kt) indexes project ownership. [ProjectEvidence](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/ProjectEvidence.kt) retains shared owners and falls back to `@build` for unindexed additions. Check what [project comparison](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/CompareProjectFingerprintsTask.kt) can explain before extending it.
3. Have this build declare what each command ships. Let Fingerprint produce deterministic evidence for the declared inputs. Show which input changed for which consumer using the same evidence that drives comparison. Keep command names, repository paths, target choices, version substitution and grouping of formats here.
4. Feed that evidence into [prepared preview](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PreviewPublication.kt). The [CLI planner](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/CliPlan.kt) continues to own selection, version and tag retention, origin verification and recovery. GitHub and npm remain outside Fingerprint.

## Constraints and acceptance evidence

- **Reuse first.** Try the current task inputs and ownership model against a shared input and a command-only input that currently lands under `@build`. Distinguish the Gradle project producing a file from the consumers that ship it. Record the smallest gap with an observable example. A new DSL or named grouping feature needs evidence that existing APIs cannot express the use case.
- **Independent consumer.** Demonstrate any new supported surface through the plugin in a small unrelated Gradle build with two consumers, one shared dependency and a private resource. Require correct attribution and a useful explanation without this repository's layout, Kotlin targets, command names, release files or credentials. Keep the [public API boundary](../context/TOOL_DESIGN.md#supported-api-boundaries) narrow. If existing APIs suffice, use them directly.
- **Equivalence and cleanup.** Compare old and new decisions on the same inputs during development. Candidate version alone and checkout relocation leave all commands unchanged. A Digger guide or Digger CLI native-only edit affects only Digger. A shared runtime change affects every actual consumer. Exercise a resolved external dependency, launcher, toolchain and packaging change. Explain discrepancies, including unnecessary advances. Remove the parallel digest loop, redundant discovery and any temporary comparison wiring once verified. Identify what remains local and why.
- **Release safety.** Rehearse Linux verification with explicit version and `-PnativeCli=linuxX64`, followed by stable planning without native targets. Check the aggregate snapshot shortcut, existing project and Maven reports, and full, mixed and empty selection through two consecutive skips. Use a saved TOOL-185 record. Preserve comparable evidence or explicitly handle a format change with a safe, explained baseline transition. Missing or incompatible evidence must never silently authorize reuse. Check that ordinary builds do not acquire new platform or publication prerequisites.
- Use staged fixtures and dry runs for release effects. Run the repository check and verify Gradle configuration cache reuse. If a plugin change is needed, show how the repository consumes it from a clean checkout without requiring an unpublished plugin version.

## Plan

1. Map each part of `cliReleaseInputs` to existing plugin behavior or a demonstrated gap. Try configuring the existing task before choosing an extension. Compare the alternatives on correctness, diagnostic value, public API cost and local code removed.
2. Implement the smallest reusable change justified by the two builds, if needed. Verify the independent consumer and preserve existing Fingerprint behavior.
3. Switch the CLI build to the shared implementation, verify release compatibility, remove superseded code and document how to diagnose a command selection. Close on the working migration and cleanup.

## Execution log

- 2026-12-20 — RoB requested cleanup after TOOL-185 introduced separate per-command hashing. Existing file inputs and ownership tracking are candidates for reuse. Whether a public extension is needed remains open.
