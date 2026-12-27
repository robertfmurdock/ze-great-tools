# TOOL-301 — Compare local npm archives before a release

**Work card protocol: 8**

## Goal

Give Gradle builds using Kotlin/JS or npm a reusable local comparison and manifest for [issue 431](https://github.com/robertfmurdock/ze-great-tools/issues/431). Preserve caller ownership of packing and verification. The first milestone has no registry, credentials, upload or delivery inference.

## Flow

Apply com.zegreatrob.tools.npm-package. Configure compareNpmPackages with a candidate tarball and optional baseline. Feed its manifest to Fingerprint sources. With a baseline, read the sorted changed paths. Keep top-level version out of the decision, count devDependencies unless explicitly excluded.

## Constraints and acceptance evidence

Use real compressed archives in a Gradle consumer. Show equivalent packages, changed content, paths and executable status, explicit metadata exclusions, malformed inputs, manifest-only operation and cache reuse. Check plugin publication metadata, BOM, snapshot and stable task selection without publishing.

## Outcome

[Local npm comparison](../../tools/npm-package-plugin/README.md) is implemented for included builds. Registry lookup, first publication and retry decisions remain outside this milestone. No publication or change to Tools release selection for CLI assets. The plugin itself joins the Tools inventory and BOM.

**Independent review** — A fresh reviewer inspected archive types, padding, manifest sensitivity and publication metadata in about one minute. Token usage unavailable. Added failing special-entry and trailing-data cases and a downstream manifest check, then corrected archive validation. The coordinator reviewed the revised code and consumer results. No second external pass.

## Execution log

- Selected the comparison milestone from the open issues at RoB’s request. Issue 428 already has [TOOL-296](../work_completed/TOOL-296-tagger-skip-status.md) and an outstanding major-version policy decision. No change to Tagger defaults.
- The first [TestKit consumer](../../tools/npm-package-plugin/src/test/kotlin/com/zegreatrob/tools/npm/NpmPackagePluginTest.kt) failed on the absent plugin. [CompareNpmPackages](../../tools/npm-package-plugin/src/main/kotlin/com/zegreatrob/tools/npm/NpmPackagePlugin.kt) now accepts a candidate and optional baseline, producing a sorted manifest plus changes. No baseline writes null, distinct from an empty comparison. Only the comparison task runs.
- [PackageManifest](../../tools/npm-package-plugin/src/main/kotlin/com/zegreatrob/tools/npm/PackageManifest.kt) streams regular files, records executable status and hashes sorted package metadata with version and caller exclusions removed. Commons Compress reads tar paths and modes. Jackson handles strict duplicate-key detection, nested ordering and JSON output. Tests reject duplicate files, directory conflicts, special entries and unexpected post-archive data.
- TestMints review traced version and nested object reordering, devDependencies by default and opt-out, renamed files, changed mode, and README-only edits through the downstream output. Nine tests passed. The initial TestKit startup accounted for about 4.3 s of 5.5 s. A separate local Kotlin DSL consumer wired the real Work Cards archive into Fingerprint. Repacking with version 9.8.8 instead of 9.8.7 kept digest ce3afcac and generateFingerprint was up-to-date. README-only and launcher-mode edits relative to that repack yielded 7b79d36b and c5640a26 and reported only README.md and kotlin/bin/work-cards respectively. All three runs reused configuration cache.
- [Plugin declaration](../../tools/npm-package-plugin/build.gradle.kts) and [BOM](../../tools/tools-bom/build.gradle.kts) produced the intended marker → implementation and POM/module constraints at 9.8.7. Snapshot release dry run selected Maven tasks and omitted Portal. Stable module dry run selected Portal and Maven. No hosted release plan, live registry or external project was exercised. Root check passed with in-process Kotlin compilation. IDEA formatting and grammar tools unavailable, so the guide was reviewed manually and its Kotlin DSL exercised locally.
