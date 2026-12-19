# TOOL-135 — Explain fingerprint changes by Gradle project

**Work card protocol: 5**

## Goal

Let a maintainer answer “Which projects changed since the last release, and why?” from the production inputs Fingerprint already collects. Keep one Tagger version for the repository. Use the report to evaluate selective publication before changing how anything ships.

## Flow

1. Today the [workflow](../../.github/workflows/main.yml) runs `compareAggregateFingerprints` at the previous version. The aggregate result informs Tagger. A manifest diff shows individual files when the aggregate differs.
2. The [Fingerprint plugin](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/FingerprintPlugin.kt) already indexes each participating project's sources, resources, non-test compile classpaths and outgoing artifacts. Preserve ownership before the root combines those inputs. Identify a project by build and full Gradle path. Keep inputs added directly to a build visible at that scope.
3. Alongside the existing [aggregate outputs](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/AggregateFingerprintsTask.kt), emit a deterministic, machine-readable project manifest. Allow a local caller to supply a prior manifest. Compare both revisions at the same project version and target selection, following the existing previous-version comparison.
4. Show one result per project with the evidence behind it. For example, in a fixture that includes both projects, a source edit in `:git-adapter` changes its own fingerprint. If `:digger-core` sees a changed compile input, show the affected project and the input that changed. An unrelated project stays unchanged.
5. The ordinary Build `check` validates the report. Retain the current manifest with the existing release fingerprints so the next build can compare it. Keep comparison output available in CI even when the aggregate matches.

## Constraints and acceptance evidence

- Exercise the plugin through Gradle with a producer, a consumer and an unrelated project. Edit a production source or resource, change a compile dependency independently, and make a test-only edit. Verify the reported owners and reasons for each change. Attribute a dependency to a project only when the inputs establish that relationship.
- Compare identical builds in different checkout directories. Expect stable output without absolute paths. Include two builds with the same project path, a multiplatform project with several artifacts and a build-level input. Preserve distinct owners and identify the changed artifact.
- With comparable manifests distinguish added, removed, directly changed, dependency-affected and unchanged projects. Show both reasons when both apply. A missing or incompatible baseline must explain why comparison is unavailable. Exercise the first release with only legacy aggregate files.
- Preserve existing aggregate hashes, comparison behavior and diagnostic logs for the same inputs. Prove the existing Tagger decision is unchanged. Keep all routine verification under `./gradlew check` in the monitored Build step. Exercise a local two-release handoff using the actual manifest selected for upload, including the versioned asset validation in the [root build](../../build.gradle.kts). No registry write or live release is required.
- State the coverage of the report. An unchanged tracked binary cannot establish that a published POM, runtime dependency or plugin marker is unchanged. Leave publication selection, independent versions, BOM changes and registry recovery for separate decisions.

## Plan

1. Preserve project ownership through aggregation and expose the manifest to local callers. Verify deterministic output and backward compatibility with the existing plugin fixtures.
2. Compare saved manifests and explain project changes. Document the local invocation, baseline requirements and limits of the evidence.
3. Use the report in this repository. Carry the manifest through the existing release asset and baseline paths, verify the handoff under `check`, and inspect a representative comparison. Keep the existing publication graph intact.

## Execution log

- 2026-12-19 — The Central quota reached during [TOOL-134](TOOL-134-linux-native-clis.md) prompted a comparison of Tools 5.10.0 and 5.11.0. Matching versioned filenames across the two aggregate manifests showed identical content hashes for 28 of 39 tracked artifacts. The Work Cards plugin JAR matched while its POM advanced the work-cards-core-jvm dependency. This is evidence for reporting project changes, with publication safety still an open question.
