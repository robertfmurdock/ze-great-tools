# TOOL-153 — Make Tools publication files reproducible across checkouts

**Work card protocol: 6**

## Goal

Build the same Tools revision in different directories without triggering publication solely because the checkout path or empty source directories differ. Keep [TOOL-144](../work_completed/TOOL-144-preview-selective-publication.md)'s preview, Fingerprint's byte comparisons and deployment behavior unchanged.

## Flow

1. A maintainer runs `./gradlew :tools:generatePublicationFingerprints -Pversion=5.11.1 --no-build-cache` in each checkout with the default publication targets.
2. The [library convention](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/library.gradle.kts) builds the shared Javadoc JAR with `includeEmptyDirs = false`, preserving the selected Kotlin and Markdown files.
3. The [multiplatform convention](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/mp.gradle.kts) supplies `-Xklib-relative-path-base` to Kotlin/JS compilation so KLIB source paths are relative to a consistent source root. Leave JVM and Native compilation unchanged.
4. Fingerprint records the generated archives and metadata. Comparing the second checkout with the first should show every publication unchanged.

## Constraints and acceptance evidence

- Use fresh checkouts at distinct absolute paths with the same revision, stable version, toolchain and targets. Disable build-cache reuse for both producers. Save the first manifest outside either checkout. In the second run `./gradlew comparePublicationFingerprints --baseline=<saved-manifest> -Pversion=5.11.1 --no-build-cache`. Require a complete comparison with the full inventory (currently 50 coordinates), zero differences and identical manifests.
- Isolate the empty-directory case by adding an empty `src/macosArm64Test/kotlin/com/zegreatrob/tools/adapter/git/` only in one build of Git adapter. Verify identical Javadoc bytes with and without it and preserve every selected file's path and content.
- With matching source trees, inspect the generated JS KLIBs (currently 11), including IR and inlinable-function string tables. Require no embedded checkout roots and identical bytes across roots. Check associated module metadata too. Investigate any remaining differences before attributing them to paths.
- Repeat a [focused Work Cards source edit](../work_completed/TOOL-137-central-publication-savings.md) in one checkout. The comparison must still identify the changed core publications. Run the repository check. No uploads.

## Defect escape

A rebuild in one workspace holds the absolute path and empty directories constant. The two-checkout comparison above varies both at the publication boundary and catches unwanted changes even when downstream metadata also changes.

## Outcome

All 50 default publications reproduced across checkouts. Fingerprint, preview and deployment are unchanged.

## Component map and verification

1. The existing [manifest task](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationFingerprintsTask.kt) collected 228 files from fresh clones of b815ee83 with the same convention changes, version 5.11.1 and build cache disabled.
2. The library convention's shared Javadoc JAR now omits empty directories. Before the fix, the extra macosArm64Test path added seven directory entries and 1,100 bytes. Afterward the two Git adapter JARs matched byte for byte and all 20 non-directory entries matched the original paths and contents, including the manifest.
3. The multiplatform convention configures Kotlin2JsCompile lazily using each module directory. Before the fix, substituting one checkout name for the other explained every difference in Git adapter's two string tables (10 IR paths and one inlinable path). The KLIB manifest also differed. Afterward all 11 KLIBs matched along with their JS module descriptors. Scanning every decompressed entry found no checkout roots. Git adapter paths start at src/.
4. The [comparison task](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/ComparePublicationFingerprintsTask.kt) reported complete with 50 unchanged against the saved first manifest. The manifests were byte-identical. Shortening the invalid-prefix message in [NextWorkCard.kt](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/NextWorkCard.kt) changed only work-cards-core, work-cards-core-js and work-cards-core-jvm, including both target binaries.

## Execution log

- 2026-12-19 — TOOL-144 trials saw nine Javadoc differences across checkouts. Local inspection found absolute source paths in all 11 JS KLIBs. Their contribution to cross-checkout differences still needs isolation. The maintainer requested both producer fixes as a separate follow-up.
- 2026-12-19 — Reproduced both failures and verified the producer fixes above. Gradle and Testmints review retained the existing publication tasks as the regression exercise. The two controls expose archive noise and missed source changes without adding a second build harness. No uploads.
