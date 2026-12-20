# TOOL-172 — Keep CLI checkout paths out of release fingerprints

**Work card protocol: 6**

## Goal

Moving an unchanged checkout should leave the aggregate fingerprint equal so CI can recognize a repeat build. [TOOL-160](../work_completed/TOOL-160-assess-fingerprint.md) isolated differences to the Digger, Tagger and Work Cards JS KLIBs. This affects the existing aggregate independently of [Maven coverage](../work_completed/TOOL-171-fingerprint-maven-publications.md).

## Flow

1. Build the same revision at two absolute paths using the same toolchain, version and targets.
2. Make [CLI compilation](../../command-line-tools/build.gradle.kts) emit reproducible JS KLIBs including generated version sources. The CLI Kotlin Multiplatform callback and the Tools mp convention both call [configureRelativeKlibPaths](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/KlibPaths.kt). It sets each Kotlin2JsCompile task’s path base to its own project directory through configureEach. Neither build needs the other’s packaging conventions.
3. Ordinary aggregate comparison matches across paths. Keep hashing actual files so a real CLI edit remains visible.

## Defect escape

[TOOL-153](../work_completed/TOOL-153-reproducible-publication-files.md) added `-Xklib-relative-path-base` in the [Tools multiplatform convention](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/mp.gradle.kts) at `9ffc6ab7`. All 11 JS KLIBs in the Tools Maven inventory matched across checkouts. [Digger](../../command-line-tools/digger-cli/build.gradle.kts), [Tagger](../../command-line-tools/tagger-cli/build.gradle.kts) and [Work Cards](../../command-line-tools/work-cards-cli/build.gradle.kts) apply Kotlin Multiplatform directly and never received that setting. Their KLIBs contribute to the aggregate but fall outside the Maven inventory.

TOOL-160 reproduced the gap with identical Maven inventories. The relocated Java composite scenario checks project ownership without exercising CLI compilation. Compare actual release inputs across fresh builds to catch paths embedded inside the KLIBs.

## Constraints and acceptance evidence

- In fresh source trees at different paths run `./gradlew aggregateFingerprints -Pversion=5.11.1 --no-build-cache` with default targets. Compare all three CLI JS KLIBs byte for byte, check decompressed entries for checkout roots and require identical project manifests and aggregate digests. Run compareAggregateFingerprints against the saved first digest. Include the existing CLI package checks.
- Change only the Work Cards next-command help text. Require a changed CLI artifact, npm tarball and aggregate. Revert and require the original digest. Keep the tracked artifact set and Fingerprint’s byte comparison intact.
- Current-major producer fix, no caller migration. Document the possible first mismatch against previously path-dependent bytes. No change to published interfaces, release policy or default selection. No uploads. RoB decides priority. Any breaking alternative requires separate consideration under [TOOL-156](../work/TOOL-156-january-major-removals.md).

## Outcome and verification

At 5.11.1 with default targets and no build cache, two fresh local builds of f3109dc3 plus the fix produced byte-identical CLI KLIBs and project TSVs. No decompressed entry contained its checkout root. The IR strings retained project-relative build/generated-sources paths for Versions.kt (Digger and Tagger) and Version.kt (Work Cards). Both aggregate digests began 51e84b02. Running compareAggregateFingerprints with -PfingerprintCompareToFile pointing to the first build’s aggregate-fingerprint.txt printed FINGERPRINT_MATCH=true.

Changing only “Suggest” to “Recommend” in [next help](../../command-line-tools/work-cards-cli/src/commonMain/kotlin/com/zegreatrob/tools/workcards/cli/NextWorkCard.kt) changed exactly four project rows — the source, JS KLIB, JVM JAR and work-cards-js.tgz. Comparison failed as expected at a890067c. Restoring the source restored the TSV and a match. No uploads or cross-host claims.

The CLI check exercises [Digger](../../command-line-tools/digger-cli/build.gradle.kts) and [Tagger](../../command-line-tools/tagger-cli/build.gradle.kts) launchers. Work Cards [installedPackageAllowsPublicationFromTheReleaseRepository](../../command-line-tools/work-cards-cli/src/jsTest/kotlin/com/zegreatrob/tools/workcards/cli/NpmPackageTest.kt) reads the installed package manifest and checks the private flag and repository URL. These checks cover packaging. The two-build comparison above catches embedded paths.

Earlier path-dependent digests may mismatch once. No migration, change to artifact selection, hashing or release policy.

## Execution Log

- 2026-12-20 — Fresh f3109dc3 archives at 5.11.1 produced d0c3478f and fdc16267. The three CLI KLIBs differed in default/manifest and default/ir/strings.knt, with each root in the latter. Use this actual two-build regression check for the fix. A permanent nested composite build pair would repeat the release graph in check, and a synthetic Java fixture misses the compiler.
- Shared the compiler option at the JS task boundary. Gradle and TestMints review found no further changes needed. The real builds exercise generated sources missing from the Java relocation fixture.
