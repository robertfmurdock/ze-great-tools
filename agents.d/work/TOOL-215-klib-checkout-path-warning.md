# TOOL-215 — Warn when a fingerprinted KLIB embeds checkout paths

**Work card protocol: 7**

## Goal

Help maintainers spot a known cause of unstable fingerprints on the first build, before they have a second checkout to compare. Include the warning in ordinary generation only if detection is cheap. [Tools libraries](../work_completed/TOOL-153-reproducible-publication-files.md), [CLIs](../work_completed/TOOL-172-reproducible-cli-klibs.md) and the [Jsmints runner](../fingerprint-dogfooding.md#make-the-runner-klib-relocatable) all needed manual archive inspection to explain this problem.

## Flow

1. A maintainer runs `aggregateFingerprints` or `generatePublicationFingerprints`. Today the [project task](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/FingerprintTask.kt) and [Maven file index](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationFingerprintsTask.kt) hash the selected files. Saved reports contain digests and cannot reveal embedded paths.
2. During generation, inspect selected producer `.klib` files for the current checkout root in Kotlin source paths in known IR string tables. Cover project-only and publication-only artifacts. Keep dependencies and offline report comparison out of scope.
3. On a hit, warn once per artifact, even when both routes select it. Identify the owner, artifact and archive member without printing absolute paths. Explain that moving the checkout may change the bytes. Suggest investigating `-Xklib-relative-path-base` and checking source-map resolution if adopted. Leave compiler settings and release decisions to the producer.

## Constraints and acceptance evidence

- **Cost determines delivery.** Use existing artifact selection. Read only relevant archive members with bounded memory and work, stop on a hit and avoid duplicate scans. No new producer tasks, dependency resolution or second build for detection. Measure extra bytes inspected and compare repeated generation times with and without detection on the Tools build, including clean KLIBs where a miss scans the most. Keep inputs and task execution comparable. If overhead is material or uncertain, bring the measurements to RoB before enabling it by default.
- **Evidence and noise.** Exercise each route alone and both together. Check the warning against the [runner control](../fingerprint-dogfooding.md#reproduce-the-runner-comparison) and silence after the relative-path fix. Cover a similar directory prefix, an unrelated archive member and an unreadable or unfamiliar KLIB layout. A missed match cannot establish reproducibility. Document detection limits, including behavior when Gradle skips or restores work.
- **Compatibility.** Diagnostic inspection must never turn an otherwise successful fingerprint into a failure. Verify the same raw digests, TSVs and comparison decisions with detection enabled and disabled on identical inputs. Preserve task cacheability across checkout locations. Keep checkout paths out of reports and warning text. No source-map validator or general archive scanner.

## Plan

1. Trace overlapping artifact selection and measure a bounded string-table probe against affected and fixed KLIBs. Establish the cost and how to avoid duplicate work without making the checkout root part of the fingerprint.
2. If cheap, ship the warning with Gradle integration coverage, usage guidance and recorded before/after evidence in the [Fingerprint log](../fingerprint-dogfooding.md).
