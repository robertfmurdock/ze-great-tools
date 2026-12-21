# TOOL-203 — Measure reuse of Kotlin Native toolchain downloads

**Work card protocol: 7**

## Goal

Decide whether Linux builds benefit from restoring compiler dependencies. All three stable jobs downloaded GCC, LLDB, LLVM and libffi. The first download to last extraction start spanned about 8–9 seconds each. Parallel work may hide this cost.

## Flow

[Build](../../.github/workflows/main.yml) restores Gradle state → [CLI build](../../command-line-tools/build.gradle.kts) selects linuxX64 → Kotlin/Native populates ~/.konan/dependencies → native tests and distribution checks run.

## Constraints and acceptance evidence

Compare matched cold, warm and cache-miss Linux jobs including restore, save, bytes and eviction pressure. Preserve trusted writers, platform and compiler separation, clean fallback and invalidation on dependency changes. Verify native tests, extracted executable behavior, version and archive checks still run as appropriate.

## Outcome

Leave [Build](../../.github/workflows/main.yml) unchanged. Restoring the four dependencies eliminated downloads but did not demonstrate whole-job savings. The warm check-only job finished 45 seconds slower than the cold control. A single pair cannot attribute that difference to caching or estimate stable release time.

## Component map

The authorized [temporary workflow](https://github.com/robertfmurdock/ze-great-tools/blob/cad8b014205d657dcc88d1eda372e2f3fbb9d251/.github/workflows/main.yml) replaced Build on the probe branch only. A push ran a miss and save, then parallel cold and warm checks. All three restored the same read-only Gradle home from faeadfcd and ran `./gradlew checkRelease --continue -PnativeCli=linuxX64 -Pversion=0.0.203-SNAPSHOT --no-configuration-cache --console=plain` on ubuntu-latest. No release or distribution steps.

Only the successful seed wrote the branch cache. The exact key included Linux, X64, linuxX64, Kotlin 2.5.0 and the probe SHA so every revision invalidated it. The allowlist contained the four extracted tool directories and .extracted under ~/.konan/dependencies, excluding project outputs. No prefix fallback. The miss exercised normal compiler provisioning. No cross-revision reuse or corrupt-cache recovery was tested.

## Evidence walkthrough

[Actions run 50874541619](https://github.com/robertfmurdock/ze-great-tools/actions/runs/50874541619) on Dec 21 UTC. Seconds from job and step timestamps exclude queue time. Total includes setup and cleanup.

| Job | Lookup or restore | Check | Save | Total | Gradle tasks from cache |
|---|---:|---:|---:|---:|---:|
| [Miss](https://github.com/robertfmurdock/ze-great-tools/actions/runs/50874541619/job/157029856396) | 0 (rounded) | 344 | 4 | 395 | 227 |
| [Cold](https://github.com/robertfmurdock/ze-great-tools/actions/runs/50874541619/job/157034320420) | — | 364 | — | 413 | 248 |
| [Warm](https://github.com/robertfmurdock/ze-great-tools/actions/runs/50874541619/job/157034320265) | 5 | 405 | — | 458 | 248 |

- Miss and cold logged four downloads and extractions spanning 11.54 and 12.20 seconds through the last extraction start. Warm restored the exact key and logged neither. Parallel, buffered logs cannot isolate extraction or critical path time. Separately unpacking the 343,782,780 bytes of Linux tarballs on macOS arm64 took 1.10s GCC, 0.25s LLDB, 1.28s LLVM and under 0.01s libffi. Local tar/zstd packing and fresh restore took 4.26s and 4.31s. Local timings do not predict runner times.
- Actions stored 313,526,094 bytes, 2.7% of the pre-probe inventory. The repository cache list went from 57 Gradle entries totaling 11,720,289,677 bytes to 47 entries totaling 10,275,049,941 bytes including the probe. Entries turned over during the observation. The storage limit endpoint returned HTTP 402, so headroom and evictions caused by this write are unknown.
- All jobs passed with 721 actionable tasks. For Digger, Tagger and Work Cards each executed linuxX64Test, linkReleaseExecutableLinuxX64, nativeZip, extractNative, nativeZipChecksum and nativeDistributionTest. [NativeArchiveSpec](../../tools-tests/native-cli-test/src/main/kotlin/com/zegreatrob/tools/cli/NativeArchiveSpec.kt) checks the extracted command against JVM output and the expected version in relocatedCommandReportsReleaseVersion. checksumMatchesDownload recomputes SHA-256 from the versioned archive. [Tagger](../../command-line-tools/tagger-cli/src/jvmTest/kotlin/com/zegreatrob/tools/tagger/cli/NativeDistributionTest.kt) also checks relocated help in relocatedHelpListsCalculateVersion. Reviewed the workflow and these assertions. No permanent tooling or test changes.

## Execution log

- 2026-12-21 — TOOL-199 identified the opportunity. Savings remain unmeasured.
- 2026-12-21 — Maintainer authorized a temporary branch, cache and check-only runs. Local check passed after configuring the temporary branch upstream for Tagger. Compared cad8b014 on hosted Linux, removed the probe branch and cache and retained the existing workflow under the card's savings criterion.
