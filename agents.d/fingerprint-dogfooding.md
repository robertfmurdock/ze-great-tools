# Fingerprint dogfooding log

Follow the [agent tool dogfooding guidance](context/WORK_CHECKLIST.md#agent-tool-dogfooding). Record what a fingerprint helped you decide and what still needed inspection. For comparisons, include the baseline, build version and target selection when they matter. Distinguish a changed file from a conclusion about its cause or whether to publish it.

## Covering the release graph

- **2026-12-21** — In the [TOOL-188](work_completed/TOOL-188-named-fingerprint-inputs.md) 9.9.6 linuxX64 rehearsal, changing the Java runtime input changed all three command hashes. Digger’s direct manifest diff showed just the Java value changing from `22+36-FR` to `changed`. The staged manifest required opening the generated properties file to identify the setting.

- **2026-12-20** — For [TOOL-187](work_completed/TOOL-187-reuse-fingerprint-for-cli-inputs.md), the default project report put Digger’s native Launcher.kt under `@build`. Registering one FingerprintTask per consumer in a separate two-consumer build kept the same fallback but identified the consumer in the build column. Its manifests isolated private.txt to east and shared.jar to east and west. This avoided a new plugin API.

- **2026-12-20** — For [TOOL-180](work_completed/TOOL-180-defer-release-fingerprint-reports.md), replaying the 5.15.1 default-target comparisons with a missing project TSV still identified both changed POMs in the Maven report. The separate CLI help edit left all 50 coordinates unchanged. The project report pinpointed the source file and changed artifacts without reading the entire manifest diff.

- **2026-12-19** — During [TOOL-146](work_completed/TOOL-146-release-fingerprint-assets.md), `./gradlew :tools:generatePublicationFingerprints -Pversion=5.11.1` on cd87babf covered 32 of the 50 project/publication pairs in the default-target `:tools:release --dry-run` Sonatype graph. The inventory inherited the aggregate project selection. Adding the remaining indexes in Tools covered all 50 without changing aggregate inputs. The build now names a plugin variant directly. See [TOOL-149](work_completed/TOOL-149-publication-project-selection.md).

- **2026-12-19** — For TOOL-149, holding the 5.11.1 plugin constant while switching Tools wiring yielded identical inventories. The original comparison against b11238db also picked up the plugin’s own two changed JARs and module metadata.

## Explaining differences across checkouts

- **2026-12-19** — For [TOOL-153](work_completed/TOOL-153-reproducible-publication-files.md), comparing fresh 5.11.1 default-target builds with the build cache disabled confirmed all 50 coordinates unchanged after the producer fixes. The same baseline isolated the Work Cards edit to three core coordinates. Inspecting decompressed KLIB entries separately established that the checkout paths were gone.

- **2026-12-19** — With the [TOOL-146 wiring](work_completed/TOOL-146-release-fingerprint-assets.md) at 5.11.1 and default targets, `comparePublicationFingerprints --baseline=/tmp/146release.tsv` narrowed an unexpected difference to nine Javadoc JARs. Inspecting archive entries revealed empty source directories absent from the clone. Matching the directory layout gave 50 unchanged publications. Shortening the invalid-prefix message in Work Cards core then changed only its three publications. The report identified the file roles, while archive inspection explained the initial difference. [TOOL-150](work_completed/TOOL-150-current-publication-candidate.md) covers making the baseline-only command available outside this build.

- **2026-12-19** — For TOOL-150, repeating the root comparison against `/tmp/146release.tsv` at 5.11.1 with default targets isolated the Fingerprint binary, sources and module metadata. Comparing the first eight manifest columns separately confirmed the same owners and roles across all 228 files. The comparison itself ignores owner changes.

- **2026-12-20** — [TOOL-160](work_completed/TOOL-160-assess-fingerprint.md), default targets at 5.11.1. Comparing cd87babf to a4e7d9e7 reported `changed classpath main` for Work Cards CLI. Its local index had three JS directories named main. In an isolated a4e7d9e7 copy, changing only Fingerprint’s POM description left aggregate and project evidence identical. Comparing the saved publication inventory isolated two POMs among 228 files. [TOOL-171](work_completed/TOOL-171-fingerprint-maven-publications.md) fixed the false aggregate match.

- **2026-12-20** — Rechecking TOOL-160 at a4e7d9e7, 5.11.1, default targets and no build cache, identical Maven inventories across two fresh source trees ruled out the Tools publications. Diffing project manifests narrowed the aggregate mismatch to three CLI JS KLIBs. Inspecting their IR strings exposed checkout paths. See [TOOL-172](work_completed/TOOL-172-reproducible-cli-klibs.md).

- **2026-12-20** — For [TOOL-171](work_completed/TOOL-171-fingerprint-maven-publications.md), the three CI comparisons at 5.11.1 distinguished two causes of aggregate mismatch. Only the publication report named the two changed POMs after editing Fingerprint’s description. Only the project report located the Work Cards CLI help edit. Restoring the POM matched even with the prior inventory withheld.
