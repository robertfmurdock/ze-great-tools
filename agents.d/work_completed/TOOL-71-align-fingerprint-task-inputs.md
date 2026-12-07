# TOOL-71 — Align Fingerprint Task Inputs With Its Digest

**Work card protocol: 4**

## Goal

Determine whether Fingerprint can reuse a stale digest or manifest when an archive's name changes. Fix the issue in Fingerprint if it is reproducible and the correction preserves existing digest semantics, cache portability, and release behavior.

## Flow

`generateFingerprint` receives compile classpath entries and published artifacts from Fingerprint's project wiring. Gradle snapshots their normalized content and ordered basenames to decide whether to run the task or reuse its outputs. The task emits a digest and manifest. `aggregateFingerprints` combines them across the build, and CI calls `compareAggregateFingerprints` at the previous release's version using that release's saved digest. `tools-plugins` uses published Fingerprint 3.9.13 and relies on the task’s archive-name inputs.

## Constraints and Acceptance Evidence

- In a minimal TestKit fixture, rename a fingerprinted archive while holding its bytes, source inputs, and plugin version fixed. Record task outcomes and compare the digest and manifest with a fresh execution of the same inputs. Test up-to-date reuse with the build cache disabled, then check cache restore independently. Cover published artifacts and classpath entries if both exhibit the mismatch.
- Run the current and candidate implementations from scratch against identical representative inputs at the same Fingerprint implementation version. Require byte-for-byte equality of the digest and manifest, including ordering, format, and existing filename sensitivity. For a renamed archive, the candidate's normal execution must match what the current implementation produces when forced to run on the renamed archive. Verify that unchanged inputs still reuse outputs and equivalent checkouts at different paths can reuse cache entries.
- Verify the normal previous-release comparison using the old release version and a simulated new baseline. Use local checks without publishing. Check for extra task executions on representative unchanged builds before replacing the consumer-side input.
- Use `$testmints` for the regression test and `$gradle-best-practices` to review Gradle input normalization and cache implications.

## Outcome

Fingerprint 3.9.13 invalidates both up-to-date and build-cache reuse after an archive rename. `tools-plugins` now consumes that release and has removed `versionInArchiveFileNames`.

## Closeout Review

### Component Map

- [FingerprintPlugin](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/FingerprintPlugin.kt#L38) wires project files into `generateFingerprint`. The [tools-plugins build](../../tools-plugins/build.gradle.kts#L8) now resolves the published implementation with name tracking built in.
- [FingerprintTask](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/FingerprintTask.kt#L39) adds ordered basenames for Gradle input snapshotting alongside normalized content. The existing task action sends the same digest and manifest formats to the aggregate task.
- [AggregateFingerprintsTask](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/AggregateFingerprintsTask.kt#L16) merges local and included-build outputs. [CompareAggregateFingerprintsTask](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/CompareAggregateFingerprintsTask.kt#L13) compares the aggregate digest with the release baseline and reports the result to CI.

### Test Walkthrough

- At the release entry point, [compareAggregateFingerprints can be configured via -PfingerprintCompareToFile](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/FingerprintAggregateCompareFunctionalTest.kt#L90) exercises the baseline-file option used by CI. [The mismatch scenario](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/FingerprintAggregateCompareFunctionalTest.kt#L51) checks the failing build and the shell-readable result.
- At the aggregation boundary, [aggregateFingerprints triggers generateFingerprint in included builds](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/FingerprintAggregateFunctionalTest.kt#L64) exercises the handoff to an included build.
- At the generating task, [renamed published artifact invalidates up-to-date outputs](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/FingerprintArchiveNameFunctionalTest.kt#L14) and [renamed compile classpath entry invalidates up-to-date outputs](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/FingerprintArchiveNameFunctionalTest.kt#L17) check the normal result against a forced execution. [The paired cache scenarios](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/FingerprintArchiveNameFunctionalTest.kt#L20) check cache restores in another checkout for both names.

## Execution Log

- Commit `955648fd` added artifact filename, size, and content hash to the digest while declaring artifacts as `@Classpath`. Existing tests at the start of the investigation covered changes to artifact bytes.
- The Kotlinter investigation observed 3.9.10 archive names in the published 3.9.11 manifest and reproduced stale names locally after changing the build version. An explicit version input in `tools-plugins` corrected that case. The experiment did not distinguish up-to-date reuse from a cache hit. See the [Kotlinter work card](TOOL-70-decouple-kotlinter-from-tool-releases.md).
- TestKit reproduced both rename-only failures independently for published artifacts and compile classpath entries. An archive kept its exact bytes while its basename changed. With caching disabled, the old task returned `UP-TO-DATE`. With the original cache entry primed and outputs removed, it returned `FROM-CACHE`. Both reused the original digest and manifest. A forced execution produced the renamed entry and a different digest. No release was confirmed to have been caused solely by this issue.
- Fingerprint now declares the ordered basenames alongside the existing `@Classpath` inputs. The order keeps names paired with Gradle's ordered content fingerprints. The new inputs carry no absolute paths and resolve during input snapshotting. The [TestKit regressions](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/FingerprintArchiveNameFunctionalTest.kt) verify separate up-to-date and build-cache paths for each input, including cache restores across checkout paths.
- Built the pre-change and candidate implementations at Fingerprint version `1.8.74` and used a local-only plugin repository in a scratch checkout. Fresh executions against the same representative inputs at build version `3.9.12` produced byte-identical aggregate digests and manifests. In a separate fixture using built JARs and Java source, the candidate's normal execution after renaming matched the old implementation's forced execution byte for byte. All four `generateFingerprint` tasks and `aggregateFingerprints` were up-to-date on unchanged repeats with either implementation.
- The workflow comparison at `3.9.12` against the published asset returned `FINGERPRINT_MATCH=false` with both implementations and generated byte-identical local outputs. The published manifest already differs from the local one in classpath directory metadata and built artifacts. The candidate comparison against the baseline generated locally by the old implementation at `3.9.12` matched. A simulated `3.9.13` baseline also matched after removing the consumer version input in the scratch checkout, with a byte-identical manifest. Removing the input caused one `tools-plugins:generateFingerprint` execution, and the next unchanged run reused all fingerprint outputs.
- The repository consumer resolves published Fingerprint `1.8.74`. At the end of the implementation slice, removing the workaround depended on the corrected release.
- [Fingerprint 3.9.13](https://github.com/robertfmurdock/ze-great-tools/releases/tag/3.9.13) shipped the fix in `0045cf8b`. The consumer upgrade at build version `3.9.13` changed exactly one local manifest line, the `tools-plugins` Fingerprint implementation version. The published baseline comparison returned `FINGERPRINT_MATCH=false` before and after the upgrade. Before the upgrade, the local manifest already differed from the published one in classpath directories and built artifacts. The published baseline also records the old `tools-plugins` implementation version, which participates in the digest.
- With the consumer on published Fingerprint 3.9.13, captured a local baseline with the workaround and repeated the comparison after removing it. The digest and manifest were byte-identical. Only `tools-plugins:generateFingerprint` reran at removal, and the next comparison reused all four generator outputs. The independent closeout review found no blocking issues.
