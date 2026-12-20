# TOOL-172 — Keep CLI checkout paths out of release fingerprints

**Work card protocol: 6**

## Goal

Moving an unchanged checkout should leave the aggregate fingerprint equal so CI can recognize a repeat build. [TOOL-160](../work_completed/TOOL-160-assess-fingerprint.md) isolated differences to the Digger, Tagger and Work Cards JS KLIBs. This affects the existing aggregate independently of [Maven coverage](TOOL-171-fingerprint-maven-publications.md).

## Flow

1. Build the same revision at two absolute paths using the same toolchain, version and targets.
2. Make [CLI compilation](../../command-line-tools/build.gradle.kts) emit reproducible JS KLIBs including generated version sources. Look for a way to share the relative-path compiler setting across both builds without coupling CLI packaging to library conventions.
3. Ordinary aggregate comparison matches across paths. Keep hashing actual files so a real CLI edit remains visible.

## Defect escape

[TOOL-153](../work_completed/TOOL-153-reproducible-publication-files.md) added `-Xklib-relative-path-base` in the [Tools multiplatform convention](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/mp.gradle.kts#L23-L25) at `9ffc6ab7`. All 11 JS KLIBs in the Tools Maven inventory matched across checkouts. [Digger](../../command-line-tools/digger-cli/build.gradle.kts), [Tagger](../../command-line-tools/tagger-cli/build.gradle.kts) and [Work Cards](../../command-line-tools/work-cards-cli/build.gradle.kts) apply Kotlin Multiplatform directly and never received that setting. Their KLIBs contribute to the aggregate but fall outside the Maven inventory.

TOOL-160 reproduced the gap with identical Maven inventories. The relocated Java composite scenario checks project ownership without exercising CLI compilation. Compare actual release inputs across fresh builds to catch paths embedded inside the KLIBs.

## Constraints and acceptance evidence

- In fresh source trees at different paths run `./gradlew aggregateFingerprints -Pversion=5.11.1 --no-build-cache` with default targets. Compare all three CLI JS KLIBs byte for byte, check decompressed entries for checkout roots and require identical project manifests and aggregate digests. Run compareAggregateFingerprints against the saved first digest. Include the existing CLI package checks.
- Change only the Work Cards next-command help text. Require a changed CLI artifact, npm tarball and aggregate. Revert and require the original digest. Keep the tracked artifact set and Fingerprint’s byte comparison intact.
- Current-major producer fix, no caller migration. Document the possible first mismatch against previously path-dependent bytes. No change to published interfaces, release policy or default selection. No uploads. RoB decides priority. Any breaking alternative requires separate consideration under [TOOL-156](TOOL-156-january-major-removals.md).

## Plan

1. Reproduce on the delivery revision, inspect differing archive entries, fix the three producers together and repeat the relocation and real-edit checks.
