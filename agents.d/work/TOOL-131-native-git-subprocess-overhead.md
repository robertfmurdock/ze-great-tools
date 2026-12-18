# TOOL-131 — Reduce Git subprocess overhead in native CLIs

**Work card protocol: 5**

## Goal

Determine how much of Digger's full-history slowdown on macOS ARM64 comes from launching and collecting Git processes. Reduce that cost in the shared native adapter if a measured improvement carries through to CLI users. Preserve the behavior of Tagger, Digger and Work Cards. Keep changes to Digger's history algorithm and release wiring separate.

## Flow

1. A user runs `digger all-contribution-data . --format=json`. [Digger](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/AllContributionCommits.kt) requests a Git log for each contribution range.
2. [GitAdapter](../../tools/git-adapter/src/commonMain/kotlin/com/zegreatrob/tools/adapter/git/GitAdapter.kt) passes arguments, working directory and environment to [runProcess](../../tools/git-adapter/src/commonMain/kotlin/com/zegreatrob/tools/adapter/git/RunProcess.kt).
3. The [macOS adapter](../../tools/git-adapter/src/macosArm64Main/kotlin/com/zegreatrob/tools/adapter/git/Process.kt) launches through `/usr/bin/env` with `NSTask`, drains stdout, spools stderr to a temporary file and waits for completion. It returns stdout or raises a process error. Digger parses the results and emits contribution JSON.

## Constraints and acceptance evidence

- Hold the repository, refs, Git executable, build version and command sequence fixed. Count calls with `--show-commands` in a separate untimed run. Compare repeated `git --version` calls and representative log ranges inside one process per runtime. Report wall time per call and spread across batches. Compare with [Node](../../tools/git-adapter/src/jsMain/kotlin/com/zegreatrob/tools/adapter/git/RunProcess.js.kt) and [JVM](../../tools/git-adapter/src/jvmMain/kotlin/com/zegreatrob/tools/adapter/git/RunProcess.jvm.kt). Include Git's own work in the reported measurement.
- Vary one choice at a time, starting with executable lookup, stderr capture and completion signaling. Preserve PATH lookup, argument boundaries, inherited and overridden environment, working directory, Unicode and spaces. Verify missing directories and executables, nonzero exits, separate output streams, literal `%n` and simultaneous large stdout and stderr without deadlock or truncation. Check repeated launches for leaked descriptors and temporary files.
- Repeat the [installed CLI checks](TOOL-130-native-cli-distributions.md#local-validation). Time fresh processes in rotating order with warm-ups, comparing original and candidate native builds alongside Node and JVM. Include Digger current and all contributions, Tagger version calculation and Work Cards listing with Git history. Compare exit codes, stdout and stderr against each runtime's baseline.
- Keep a change only if the isolated gain repeats and improves full-history time beyond run-to-run variation without material regressions elsewhere. If the adapter explains little or no safe change helps, record the evidence and stop. Keep one-off probes outside tracked source per [tooling lifetime](../context/TOOLING_LIFETIME.md).

## Plan

1. Reproduce the full-history gap and estimate how much the measured per-call difference can explain across the traced Git commands.
2. Evaluate the most promising adapter change, verify its process contract and repeat the end-to-end comparison. Record the decision and remaining unexplained cost.

## Execution log

- 2026-12-18 — During [TOOL-130](TOOL-130-native-cli-distributions.md), local builds at `f14d0a78276e3b9123ecaa0e2e9a13618b780eef` used fixture version 5.8.1 on macOS ARM64. With 1,537 commits and 623 tags, median full-history times were 4,753 ms native, 3,950 ms Node and 5,207 ms JVM. Current contribution took 38, 142 and 320 ms respectively. Each median used six timed fresh processes after one warm-up, rotating runtime order. Outputs matched. A separate native trace counted 620 Git invocations including 618 log calls. The 803 ms gap would take about 1.3 ms extra per call to explain in full. The adapter’s actual share remains unmeasured.
