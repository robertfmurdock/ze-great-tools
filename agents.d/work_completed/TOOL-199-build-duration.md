# TOOL-199 — Measure GitHub Build duration and identify safe opportunities

**Work card protocol: 7**

## Goal

Help maintainers decide where to spend effort reducing push feedback time. Which parts of Build take time, and where could we save it while preserving verification, diagnostics and delivery? Adoption stays with maintainers.

## Flow

Push → [Build](../../.github/workflows/main.yml) → Actions job and step timestamps → compare release paths and inspect logs → actionable cards for supported opportunities.

## Constraints and acceptance evidence

Separate job duration from queue time and the monitored check. Identify sample, spread, release mix and limits. Match each opportunity to observed work and a way to prove equivalent results. No CI changes or publication.

## Outcome

Three successful main pushes with the current step layout took **14m29s median** (12m44s–15m29s). The monitored step took **7m56s median** (4m06s–8m31s). The strongest direct evidence of redundant work is repeated CLI execution and repeated GitHub reads. No savings are established.

- [TOOL-200 — CLI verification reuse](TOOL-200-cli-release-reuse.md)
- [TOOL-201 — draft asset inventory](TOOL-201-tagger-asset-list.md)
- [TOOL-202 — previous version startup](TOOL-202-previous-version-startup.md)
- [TOOL-203 — native toolchain downloads](TOOL-203-native-dependency-cache.md)

## Component map

GitHub Actions main.yml → job named Build → step timestamps and job logs. Seconds below exclude waiting before job start. Digest and aggregate are separate pre-check steps. Prepare is stable publication planning. Release is the applicable snapshot or stable step. Setup, reporting, smoke test and cleanup are included in total only.

| Push on Dec 21 UTC | Path | Digest | Aggregate | Build 🔨 | Prepare | Release | Total |
|---|---|---:|---:|---:|---:|---:|---:|
| [1588](https://github.com/robertfmurdock/ze-great-tools/actions/runs/50738407390) | stable | 37 | 27 | 511 | 34 | 190 | 929 |
| [1592](https://github.com/robertfmurdock/ze-great-tools/actions/runs/50827150734) | stable | 36 | 25 | 246 | 38 | 307 | 764 |
| [1593](https://github.com/robertfmurdock/ze-great-tools/actions/runs/50839390691) | stable | 52 | 44 | 476 | 26 | 187 | 869 |
| [1589](https://github.com/robertfmurdock/ze-great-tools/actions/runs/50740488476) | update branch snapshot | 30 | 23 | 462 | — | 262 | 846 |

## Evidence walkthrough

- Listed 25 main.yml runs ending at #1593. Compared successful jobs from #1588 onward because earlier layouts differ. Subtract started_at from completed_at in the Actions run jobs response for Build and each named step. Failed main jobs #1590 and #1591 stopped short of release at 587 and 609 seconds total. One branch snapshot is illustrative only.
- Inspect job logs across the check and release boundaries. #1592 restored 279 tasks including all three Linux release links versus 131 and no such links in #1593. Both checks reported 1,137 actionable tasks. Different revisions, runners, cache state and release plans prevent attributing the 230-second difference to a single cause. Parallel log timestamps are not task durations.
- #1593 repeated JVM and Node tests for all three commands while plugin functional tests were up-to-date during release. [CLI configuration](../../command-line-tools/build.gradle.kts) varies with target. Establish equivalence before reusing results. [Tagger upload](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/tagger/GithubReleaseUploadArguments.kt) reads the inventory inside the file loop. The interval to publication includes real uploads and integrity checks.
- Reviewed the four cards against the workflow and logs. Each identifies its own measurement and preservation checks. Kept startup and native cache probes conditional on net savings. No test or workflow edits.

## Execution log

- 2026-12-21 — Maintainer requested a duration review and individual opportunity cards. Separated release paths and excluded older layouts from the baseline. No implementation or adoption decision.
