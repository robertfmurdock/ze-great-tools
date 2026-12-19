# Fingerprint dogfooding log

Follow the [agent tool dogfooding guidance](context/WORK_CHECKLIST.md#agent-tool-dogfooding). Record what a fingerprint helped you decide and what still needed inspection. For comparisons, include the baseline, build version and target selection when they matter. Distinguish a changed file from a conclusion about its cause or whether to publish it.

## Covering the release graph

- **2026-12-19** — During [TOOL-146](work_completed/TOOL-146-release-fingerprint-assets.md), `./gradlew :tools:generatePublicationFingerprints -Pversion=5.11.1` on cd87babf covered 32 of the 50 project/publication pairs in the default-target `:tools:release --dry-run` Sonatype graph. The inventory inherited the aggregate project selection. Adding the remaining indexes in Tools covered all 50 without changing aggregate inputs. The build now names a plugin variant directly. See [TOOL-149](work/TOOL-149-publication-project-selection.md).

## Explaining differences across checkouts

- **2026-12-19** — With the [TOOL-146 wiring](work_completed/TOOL-146-release-fingerprint-assets.md) at 5.11.1 and default targets, `comparePublicationFingerprints --baseline=/tmp/146release.tsv` narrowed an unexpected difference to nine Javadoc JARs. Inspecting archive entries revealed empty source directories absent from the clone. Matching the directory layout gave 50 unchanged publications. Shortening the invalid-prefix message in Work Cards core then changed only its three publications. The report identified the file roles, while archive inspection explained the initial difference. [TOOL-150](work/TOOL-150-current-publication-candidate.md) covers making the baseline-only command available outside this build.
