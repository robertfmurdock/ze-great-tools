# TOOL-137 — Measure avoidable Maven Central uploads

**Work card protocol: 5**

## Goal

Estimate how much stable Maven Central upload volume comes from repeated payloads. Identify the largest sources of avoidable bytes and any simpler way to reduce them. Leave releases unchanged.

## Flow

1. Start with the [Tools release](../../tools/build.gradle.kts) at a known stable version. Inventory the Sonatype publications selected when publishing is enabled. Separate Maven coordinates and their files from Gradle projects and other registries.
2. Compare two revisions at the same version and publication targets using [Fingerprint](../../tools/fingerprint-plugin/README.md) and the actual Maven outputs. Then generate the next version's metadata to expose changes caused by the version bump itself.
3. Report file sizes and reasons by coordinate. Separate changed binaries, metadata changes, unchanged payloads and unknowns. Show the full upload total and an upper bound on avoidable bytes, grouping files by publication. State the assumptions behind that bound. Consumer compatibility and registry availability are outside this estimate.

## Constraints and acceptance evidence

- Reproduce the [TOOL-135](TOOL-135-project-fingerprint-report.md) Work Cards case or an equivalent local pair. An identical plugin JAR with a changed runtime dependency must appear as a metadata change. Account for sources, documentation, multiplatform variants, Gradle module metadata, the BOM and plugin markers where present. Identify publications absent from Fingerprint.
- Reconcile the inventory with the stable task graph. [TOOL-136](TOOL-136-pause-maven-publishing.md) recorded 50 Sonatype uploads before the pause. Explain differences. Exclude snapshots, Portal uploads and GitHub downloads from the Central estimate.
- Compare a focused edit with a change to a widely used library. Give reproducible revisions or fixture changes, versions, totals and assumptions. Label local bytes as estimates of quota impact. A count of matching artifacts cannot establish savings.
- Use existing Gradle outputs or temporary local Maven repositories. No registry writes or permanent reporting task required for this decision.

## Outcome

Keep the current release policy. Investigate smaller multiplatform documentation archives first. Selective publication merits a local Work Cards trial if [consumer compatibility](../work/TOOL-138-selective-release-consumers.md) and [published history](../work/TOOL-139-confirmed-publication-history.md) support reuse. A shared-library edit leaves much less to save. Neither fixture estimates how often each pattern occurs.

| New release, bytes | Work Cards | Git adapter |
| --- | ---: | ---: |
| Full unsigned version payload | 2,025,765 | 2,025,759 |
| Full local repository including checksums and Maven indexes | 2,116,647 | 2,116,641 |
| Payload files identical to baseline across versions | 1,161,487 | 1,145,604 |
| Upper bound if every unchanged publication can stay back | 1,594,258 (47) | 1,382,968 (42) |
| Bound keeping root, JVM and JS together | 1,594,258 (47) | 726,113 (32) |
| Bound also advancing downstream publications | 1,548,663 (45, 76.4%) | 512,250 (23, 25.3%) |

Counts in parentheses are skipped coordinates. Sum whole 5.11.3 payloads outside the selected set. Start with any same-version file difference. Then couple each multiplatform family, then repeatedly include consumers naming a selected artifact in the local POM or module metadata, including marker dependencies and BOM constraints. The last row advances Work Cards core, plugin and marker in both cases. Git also advances git-adapter, Digger and Tagger core, JSON, Gradle bridges, plugins and markers, and tools-bom. The two dependency BOMs stay back. This models new consumers pinning retained dependencies to available older versions. It ignores rewrite size, version alignment requirements and availability. With every coordinate required at the new version, whole-publication savings are zero.

These are local quota estimates. Identical files inside changed publications still ship. Skipping a whole publication also avoids regenerating its version metadata. The bounds exclude signatures, checksums, repository indexes, transport and retries. Actual Central accounting is unknown.

### Evidence walkthrough

1. At `726f60439f1ee65427a7537d0116ffbe22d066c9`, `./gradlew :tools:release --dry-run -Pversion=5.11.2` selects the enabled Tools path directly during the root pause. The 50 Sonatype tasks match TOOL-136 exactly. 22 projects yield 11 multiplatform triples, six plugin and marker pairs, two Gradle bridges and three platforms. No native opt-in, snapshots, Portal, npm or GitHub assets.
2. Use a fresh archive of that commit. In a temporary Gradle init script add a file Maven repository named Probe to Tools Maven Publish projects and disable Sign tasks. Replace each dry-run task suffix `ToSonatypeRepository` with `ToProbeRepository`, run those 50 tasks together with `aggregateFingerprints` and save the baseline TSV. Use separate empty destinations and `--no-configuration-cache`. For each independent edit run the same publications at 5.11.2 with `compareProjectFingerprints --baseline=<saved TSV>`, then at 5.11.3 with aggregation. Compare raw bytes by group, artifact and version-stripped suffix. All five sets have 228 payloads with no unclassified files.
3. In [NextWorkCard.kt](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/NextWorkCard.kt) replace “Invalid work card prefix” with “Invalid card prefix”. Fingerprint marks core directly changed and the plugin dependency-affected. At fixed version only core changes. JVM JAR and JS KLIB total 239,408 changed bytes. All three sources, docs and module descriptors change (62,497, 90,594 and 14,170 bytes respectively). Root metadata JAR stays identical. At the bump the [plugin](../../tools/work-cards-plugin/build.gradle.kts) JAR still matches at 29,885 bytes but its POM runtime dependency work-cards-core-jvm advances to 5.11.3. Module metadata and the marker POM advance too.
4. Restore the baseline and replace “Command failed:” with “Git command failed:” in [GitException.kt](../../tools/git-adapter/src/commonMain/kotlin/com/zegreatrob/tools/adapter/git/GitException.kt). Git adapter JVM and JS change, plus JS KLIBs of digger-core, digger-json, tagger-core, tagger-json and work-cards-core (IR strings and manifest). Changed binaries total 350,785 bytes. Git adapter's three sources and docs change (24,744 and 82,209 bytes). Eight module descriptors change (38,231 bytes). Fingerprint sees the JVM classpath impact and changed Digger and Work Cards JS artifacts. Its Tools project rows omit git-adapter, both guides, tagger-core, tagger-json and the three BOMs. Markers have no separate artifact rows. Of 27 Tools artifact rows, convention-schema has no Central publication. Classpath changes alone cannot select uploads.
5. Neither fixed-version edit changes POMs. Isolating the bump on each edit changes all 50 POMs and 44 module files (316,613 bytes). Archive entry comparison also finds [Implementation-Version](../../tools/fingerprint-plugin/build.gradle.kts) in all three Fingerprint JAR manifests and package.json in tagger-core-js. Kotlin tooling JSON stays identical. These four archives would be missed by assuming only Maven descriptors change.

### Largest repeated payloads

The Work Cards core triple alone repeats 431,543 bytes on the Git edit before the version bump. On the focused edit the two largest untouched families are digger-core (223,862) and git-adapter (216,775). The [library convention](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/library.gradle.kts) packages Kotlin and Markdown from all source sets as Javadoc. Each triple carries three byte-identical copies, 369,120 bytes overall. Two extra copies account for 246,080 bytes (12.1%), led by Work Cards core (60,400), Git adapter (54,810) and Digger core (34,242). That is a duplication measure, not a proposal to omit required classifiers. Try narrower per-target contents. Test entries alone account for 24,234 compressed data bytes across the copies before ZIP overhead. Do not add these potential reductions to skipped-publication savings.

### Baseline inventory in bytes

5.11.2 totals 2,025,800 bytes (2,116,682 with local repository overhead). Group is com.zegreatrob.tools except marker groups, which are the artifact ID without .gradle.plugin. Binary includes root metadata and JVM JARs (708,389) and JS KLIBs (370,568). Sources total 246,218, Javadoc 371,230, POMs 112,759, Gradle modules 203,854 and Kotlin tooling JSON 12,782. Dashes mean absent. The walkthrough identifies changed files by coordinate, including changes of equal length.

| Artifact | Total | Binary | Sources | Javadoc | POM | Module | Tooling |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| certifier-plugin | 17606 | 9374 | 2061 | 261 | 1766 | 4144 | – |
| com.zegreatrob.tools.certifier.gradle.plugin | 1450 | – | – | – | 1450 | – | – |
| com.zegreatrob.tools.digger.gradle.plugin | 1435 | – | – | – | 1435 | – | – |
| com.zegreatrob.tools.fingerprint.gradle.plugin | 1460 | – | – | – | 1460 | – | – |
| com.zegreatrob.tools.github-checks.gradle.plugin | 1470 | – | – | – | 1470 | – | – |
| com.zegreatrob.tools.tagger.gradle.plugin | 1435 | – | – | – | 1435 | – | – |
| com.zegreatrob.tools.work-cards.gradle.plugin | 1455 | – | – | – | 1455 | – | – |
| convention-config | 26505 | 4668 | 3883 | 7586 | 2733 | 6473 | 1162 |
| convention-config-js | 40765 | 21111 | 3883 | 7586 | 2963 | 5222 | – |
| convention-config-jvm | 34001 | 14925 | 3883 | 7586 | 2737 | 4870 | – |
| dependency-bom | 5149 | – | – | – | 2508 | 2641 | – |
| digger-core | 47005 | 10576 | 9888 | 17121 | 2291 | 5967 | 1162 |
| digger-core-js | 89341 | 53943 | 11322 | 17121 | 2524 | 4431 | – |
| digger-core-jvm | 87516 | 52926 | 11091 | 17121 | 2299 | 4079 | – |
| digger-gradle | 7007 | 261 | 261 | 261 | 2235 | 3989 | – |
| digger-guide | 21933 | 2255 | 1366 | 9283 | 2040 | 5827 | 1162 |
| digger-guide-js | 27972 | 9691 | 2615 | 9283 | 2270 | 4113 | – |
| digger-guide-jvm | 23960 | 6330 | 2542 | 9283 | 2044 | 3761 | – |
| digger-json | 21695 | 5299 | 3312 | 3682 | 2268 | 5972 | 1162 |
| digger-json-js | 49196 | 33997 | 3312 | 3682 | 3179 | 5026 | – |
| digger-json-jvm | 47256 | 32633 | 3312 | 3682 | 2955 | 4674 | – |
| digger-model | 15770 | 2887 | 1626 | 1974 | 2164 | 5957 | 1162 |
| digger-model-js | 20992 | 10626 | 1626 | 1974 | 2391 | 4375 | – |
| digger-model-jvm | 14593 | 4808 | 1626 | 1974 | 2164 | 4021 | – |
| digger-plugin | 45651 | 33064 | 5736 | 261 | 2134 | 4456 | – |
| fingerprint-plugin | 111740 | 94401 | 11119 | 283 | 1772 | 4165 | – |
| git-adapter | 51147 | 7040 | 7036 | 27405 | 2397 | 6107 | 1162 |
| git-adapter-js | 88460 | 44474 | 9242 | 27405 | 2627 | 4712 | – |
| git-adapter-jvm | 77168 | 34530 | 8472 | 27405 | 2401 | 4360 | – |
| github-checks-plugin | 41448 | 28657 | 5694 | 261 | 2273 | 4563 | – |
| plugin-dependency-bom | 5177 | – | – | – | 2529 | 2648 | – |
| tagger-core | 40358 | 10503 | 9142 | 11638 | 2114 | 5799 | 1162 |
| tagger-core-js | 77300 | 49362 | 9142 | 11638 | 2725 | 4433 | – |
| tagger-core-jvm | 89239 | 61877 | 9142 | 11638 | 2501 | 4081 | – |
| tagger-gradle | 7007 | 261 | 261 | 261 | 2235 | 3989 | – |
| tagger-guide | 19846 | 2255 | 1365 | 7197 | 2040 | 5827 | 1162 |
| tagger-guide-js | 23800 | 7607 | 2613 | 7197 | 2270 | 4113 | – |
| tagger-guide-jvm | 19789 | 4247 | 2540 | 7197 | 2044 | 3761 | – |
| tagger-json | 23393 | 4934 | 3555 | 5528 | 2243 | 5971 | 1162 |
| tagger-json-js | 41997 | 25105 | 3555 | 5528 | 2959 | 4850 | – |
| tagger-json-jvm | 37073 | 20758 | 3555 | 5528 | 2734 | 4498 | – |
| tagger-plugin | 99328 | 78362 | 12865 | 261 | 2806 | 5034 | – |
| tools-annotations | 13677 | 2340 | 1122 | 1426 | 1858 | 5769 | 1162 |
| tools-annotations-js | 13693 | 5248 | 1122 | 1426 | 2085 | 3812 | – |
| tools-annotations-jvm | 9454 | 1588 | 1122 | 1426 | 1858 | 3460 | – |
| tools-bom | 6405 | – | – | – | 2997 | 3408 | – |
| work-cards-core | 75599 | 16717 | 19506 | 30200 | 2116 | 5898 | 1162 |
| work-cards-core-js | 168223 | 109404 | 21773 | 30200 | 2534 | 4312 | – |
| work-cards-core-jvm | 187721 | 130028 | 21224 | 30200 | 2309 | 3960 | – |
| work-cards-plugin | 44140 | 29885 | 7706 | 261 | 1962 | 4326 | – |

## Execution log

- 2026-12-19 — TOOL-135 found 28 matching artifact hashes out of 39 across 5.10.0 and 5.11.0. The quota concerns bytes and the unit of publication includes more than those artifacts.
- 2026-12-19 — Reconciled dry-run tasks, local repositories and Fingerprint. Whole-change review separated version-only archive changes and downstream metadata from repeated files. No release, test or tooling changes. Remote quota and consumer behavior remain unverified.
