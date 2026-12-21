# TOOL-202 — Reduce startup cost before fingerprint comparison

**Work card protocol: 7**

## Goal

Get contributors to the monitored check sooner. Stage previous release digest took 37, 36 and 52 seconds in #1588, #1592 and #1593. It includes the first project configuration and a download. Determine whether a smaller Gradle configuration saves time across the whole job.

## Flow

[Build](../../.github/workflows/main.yml) primes the wrapper, asks [previousVersion](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/tagger/PreviousVersion.kt) for the baseline, downloads its digest and configures comparison at that version. The result informs snapshot selection and diagnostics.

## Constraints and acceptance evidence

Compare cold and restored Linux runs through Version and full check. Count build logic and daemon startup shifted into later steps. Keep Tagger semantics on multiple tags, no tags, unrelated tags and retrieval failure. Verify identical baseline, comparison reports, snapshot decision and stable release safeguards.

## Outcome

Closed with no change to [Build](../../.github/workflows/main.yml). Configuration on demand left the same projects and tasks in the lookup profiles. Fingerprint comparison also needs the daemon and build logic, so speeding up lookup could shift startup costs into comparison. The [measurements](#linux-measurements) did not establish repeatable whole-job savings.

## Linux measurements

Wall seconds on Docker Linux ARM64, Temurin 21, Gradle 9.9.4. Each row starts with a fresh clone, primed wrapper and no daemon. Only lookup uses `--profile`. Sum includes the four Gradle calls, including daemon and build logic costs. Excludes asset transfers, manifest diff, scan upload, stable preparation and check. Reused means a new checkout with that container's populated Gradle home, not an Actions cache transfer.

| Cache and order | Lookup | Aggregate | Inventories | Version | Sum |
|---|---:|---:|---:|---:|---:|
| Cold control | 135.85 | 76.80 | 8.24 | 8.28 | 229.17 |
| Cold candidate | 133.35 | 56.96 | 3.77 | 4.94 | 199.02 |
| Reused candidate | 14.62 | 30.26 | 3.77 | 4.60 | 53.24 |
| Reused control | 15.20 | 32.33 | 4.63 | 5.62 | 57.79 |
| Shared home control | 15.59 | 38.55 | 4.72 | 5.13 | 63.98 |
| Shared home candidate | 16.86 | 35.42 | 3.69 | 5.45 | 61.41 |

Control and candidate initially had independent homes. The last pair used the candidate's home for both, restarting the daemon between clones. Totals use unrounded times. All six profiles had identical sorted configuration paths (43 rows) and task paths (190 rows). Within each pair the aggregate digest and manifest, project fingerprints, publication comparison and inventory console output were byte-identical. All reported a mismatch against 5.16.0 and exported 5.17.0 with forced snapshot off.

The candidate reached Version sooner in all three pairs, but lookup itself was 1.27 seconds slower in the last pair. The largest difference came from aggregate comparison. The profiles show no reduction in configured projects, and the small sample cannot separate later variation from a flag effect. Whole-job savings remain unproven.

## Execution log

- 2026-12-21 — [TOOL-199](TOOL-199-build-duration.md) identified the opportunity. Savings remain unmeasured.
- 2026-12-21 — At faeadfcd, compared `./gradlew previousVersion -q` with `./gradlew :previousVersion --configure-on-demand -q`. Three independent host downloads of the 5.16.0 aggregate digest took 1.19, 1.22 and 1.69 seconds and returned identical bytes. These timings cannot split the earlier hosted steps.
- Both commands printed 5.16.0 with 634 tags. In a macOS no-tags clone both printed null, again null after adding a lightweight unrelated tag, then other after adding an annotated tag named other. Only the empty tag list passes the workflow's first-release guard. A missing digest failed aggregate input validation. With no release evidence, `previewPublication --candidate=5.17.0 --require-listing -Pversion=5.16.0` failed with “Uncertain previous release”.
- Stable `checkRelease` dry run rejected a missing publication preview. Probed the required Tagger native distribution separately with `-PnativeCli=linuxX64 -Pversion=5.17.0` and UTF-8 locale. Kotlin disabled linuxX64 on this host, skipped the release link and packaged only help files. Nine native distribution tests failed. Emulation would not establish representative check timings.
- 2026-12-21 — After reviewing the profiles and the risk of shifting startup costs, the maintainer closed the investigation without pursuing native Linux x64 full-check timings. Those timings would have been required to adopt the change.
