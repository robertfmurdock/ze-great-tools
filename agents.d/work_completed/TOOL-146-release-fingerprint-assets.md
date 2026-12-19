# TOOL-146 — Compare Tools publication fingerprints in CI

**Work card protocol: 6**

## Goal

Show maintainers which Tools publication files changed since the previous release while keeping the current full publication process. This repository owns the release comparison and asset lifecycle.

## Flow

1. The [root build](../../build.gradle.kts) consumes the public [Fingerprint publication report](../work_completed/TOOL-142-publication-fingerprints.md) for the [Tools build](../../tools/build.gradle.kts). Include the manifest in GitHub release asset validation and packaging alongside the existing aggregate and project fingerprints.
2. The [workflow](../../.github/workflows/main.yml) downloads the manifest for Tagger's previous version. Generate a candidate manifest at the baseline version and target selection. Pass both files to the [plugin comparison task](../work_completed/TOOL-147-compare-publication-fingerprints.md).
3. Display the file differences or explain why comparison is unavailable. Keep the aggregate match as the sole fingerprint input to Tagger. [TOOL-144](../work/TOOL-144-preview-selective-publication.md) owns interpretation for upload selection.

## Constraints and acceptance evidence

- Reconcile the manifest with the enabled stable Central task graph. Explain differences from [TOOL-137](../work_completed/TOOL-137-central-publication-savings.md)'s historical 50 publications, including publications outside the selected destination.
- Stage a release locally with CI inputs. Withhold its new manifest to demonstrate asset validation, then restore it and consume that exact file from another checkout. Show a focused edit in the comparison and verify that the stable and snapshot publication tasks remain unchanged.
- An older release without this asset leaves comparison unavailable and preserves the existing aggregate decision. No registry reconciliation, release writes during validation or changes to the public plugin contract.

## Outcome

Run `./gradlew validateGithubReleaseAssets -Pversion=5.11.1 --no-configuration-cache` with the matching Linux downloads staged. Keep `tools/build/publication-fingerprints.tsv` from that run. In another checkout use `./gradlew -q comparePublicationFingerprints --baseline=/tmp/146release.tsv -Pversion=5.11.1` with the saved file. Omit `-PnativeCli` for both, as Release does. Read the console or `build/publication-comparison.tsv`.

## Execution log

- 2026-12-19 — Separated this repository's use of Fingerprint from delivery of the reusable plugin feature at the maintainer's request.
- 2026-12-19 — The normal composite plugin and Tools bootstrap already expose both tasks. At 5.11.1 the existing Tools report covers 32 of 50 stable Sonatype publications. Use the real task graph and Tagger validation for integration checks. A second maintained composite fixture would duplicate the release build and could miss drift in its project selection.
- 2026-12-19 — Added the remaining project indexes only to the Tools publication report. The default manifest at 5.11.1 contains 228 files across exactly the 50 project/publication pairs selected by `:tools:release --dry-run` with the root quota pause bypassed. Five multiplatform triples (both guides, Git adapter, Tagger core and JSON) and three BOMs account for the missing 18. No extra Tools coordinates. The six Portal tasks are separate uploads. The other included builds and GitHub downloads are outside this inventory.
- Matching the second checkout’s directory layout mattered. Nine Javadoc JARs initially differed because the first checkout had empty source directories omitted by Git. Restoring those directories produced 50 unchanged coordinates. File comparisons can expose packaging differences without source edits.

## Closeout review

### Component map

1. [Tools](../../tools/build.gradle.kts) adds the plugin’s outgoing publication indexes for projects outside aggregate selection. The [root](../../build.gradle.kts) connects the generated file to Tagger’s asset collection and to the comparison candidate convention. A caller can still supply a saved candidate.
2. The [workflow](../../.github/workflows/main.yml) retrieves the previous version’s asset in a separate diagnostic step. The [comparator](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/ComparePublicationFingerprintsTask.kt) owns compatibility and reporting. Only the aggregate step exports the match flag.

### Test walkthrough

1. [Tagger validation](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/tagger/ValidateGithubReleaseAssets.kt) accepted 18 assets before wiring and 19 after. With the new file withheld and its producer disabled by a temporary init script, validation failed naming only that path. Restoring it and validating normally preserved identical bytes. The Linux CI check dry run selected generation and validation. The actual release rehearsal used staged Linux downloads on macOS and the default release targets.
2. In a second clone of cd87babf with the build edits, the saved file gave the unchanged control above. Shortening “Invalid work card prefix” in [NextWorkCard.kt](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/NextWorkCard.kt) changed just the three Work Cards core coordinates. All three showed source and Javadoc JAR and module changes, plus the JVM binary and JS KLIB. The other 47 stayed unchanged. A missing baseline printed “Publication comparison unavailable: missing baseline” and wrote unavailable status.
3. Reviewed Gradle producer wiring and Testmints scenario sensitivity against these observations. Stable and snapshot Tools dry runs selected identical publish task sets before and after. Workflow YAML parsed locally. No live workflow, registry access for reconciliation, signing or release writes.
