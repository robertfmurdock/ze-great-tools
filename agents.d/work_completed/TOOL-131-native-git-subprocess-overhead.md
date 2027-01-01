# TOOL-131 — Reduce Git subprocess overhead in native CLIs

**Work card protocol: 5**

## Goal

Determine how much of Digger's full-history slowdown on macOS ARM64 comes from launching and collecting Git processes. Reduce that cost in the shared native adapter if a measured improvement carries through to CLI users. Preserve the behavior of Tagger, Digger and Work Cards. Keep changes to Digger's history algorithm and release wiring separate.

## Flow

1. A user runs `digger all-contribution-data . --format=json`. [Digger](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/AllContributionCommits.kt) requests a Git log for each contribution range.
2. [GitAdapter](../../tools/git-adapter/src/commonMain/kotlin/com/zegreatrob/tools/adapter/git/GitAdapter.kt) passes arguments, working directory and environment to [runProcess](../../tools/git-adapter/src/commonMain/kotlin/com/zegreatrob/tools/adapter/git/RunProcess.kt).
3. The [macOS adapter](../../tools/git-adapter/src/macosArm64Main/kotlin/com/zegreatrob/tools/adapter/git/Process.kt) looks up git in the absolute prefix of the merged PATH and launches it directly with `NSTask`. For relative or empty entries before a match, lookup misses, failed launches and other programs it uses `/usr/bin/env`. It drains stdout, spools stderr to a temporary file and waits for completion. It returns stdout or raises a process error. Digger parses the results and emits contribution JSON.

## Constraints and acceptance evidence

- Hold the repository, refs, Git executable, build version and command sequence fixed. Count calls with `--show-commands` in a separate untimed run. Compare repeated `git --version` calls and representative log ranges inside one process per runtime. Report wall time per call and spread across batches. Compare with [Node](../../tools/git-adapter/src/jsMain/kotlin/com/zegreatrob/tools/adapter/git/RunProcess.js.kt) and [JVM](../../tools/git-adapter/src/jvmMain/kotlin/com/zegreatrob/tools/adapter/git/RunProcess.jvm.kt). Include Git's own work in the reported measurement.
- Vary one choice at a time, starting with executable lookup, stderr capture and completion signaling. Preserve PATH lookup, argument boundaries, inherited and overridden environment, working directory, Unicode and spaces. Verify missing directories and executables, nonzero exits, separate output streams, literal `%n` and simultaneous large stdout and stderr without deadlock or truncation. Check repeated launches for leaked descriptors and temporary files.
- Repeat the [installed CLI checks](TOOL-130-native-cli-distributions.md#local-validation). Time fresh processes in rotating order with warm-ups, comparing original and candidate native builds alongside Node and JVM. Include Digger current and all contributions, Tagger version calculation and Work Cards listing with Git history. Compare exit codes, stdout and stderr against each runtime's baseline.
- Keep a change only if the isolated gain repeats and improves full-history time beyond run-to-run variation without material regressions elsewhere. If the adapter explains little or no safe change helps, record the evidence and stop. Keep one-off probes outside tracked source per [tooling lifetime](../context/TOOLING_LIFETIME.md).

## Outcome

Keep direct launch and explicit pipe cleanup. Median full-history time fell 852 ms (17%) with the same Git trace and JSON. The native median finished 75 ms behind Node.

## Execution log

- 2026-12-18 — During [TOOL-130](TOOL-130-native-cli-distributions.md), local builds at `f14d0a78276e3b9123ecaa0e2e9a13618b780eef` used fixture version 5.8.1 on macOS ARM64. With 1,537 commits and 623 tags, median full-history times were 4,753 ms native, 3,950 ms Node and 5,207 ms JVM. Current contribution took 38, 142 and 320 ms respectively. Each median used six timed fresh processes after one warm-up, rotating runtime order. Outputs matched. A separate native trace counted 620 Git invocations including 618 log calls. The 803 ms gap would take about 1.3 ms extra per call to explain in full. The adapter’s share was then unknown.

- 2026-12-18 — Changed one choice at a time in a temporary probe. Median range call went from 8.80 ms to 7.28 with fixed-path Git versus 7.18 on Node. A stderr pipe drained after exit took 8.06 but risks deadlock. Foundation waitUntilExit exceeded the 22 s probe limit. Kept file spooling and semaphore completion. Replaced the fixed path with per-call lookup so overrides work.
- 2026-12-18 — A stress run retained 300 descriptors across 300 launches. Close both pipe handles in finally, including launch failure. Repeated the native distribution and shared suites with the fix.

## Measurement

Local macOS ARM64, fixture 5.8.1, `fbb52fb03f581acbd6d988b3028de6f9863b85fb` plus the adapter change, 1,539 commits, 623 tags, Git 2.56.1 at `/opt/homebrew/bin/git`. The untimed native trace had 619 commands (one tag list, full log, 617 range logs). Refs stayed fixed. These are wall times including Git, not a measurement of process creation alone.

**Adapter.** Temporary release launchers called each runtime's `runProcess` repeatedly in one process. Each process ran six batches of 62 `git --version` calls followed by six batches of 62 ranges sampled every tenth range starting with HEAD. We discarded the first batch of each kind and checked total output length (1,178 and 65,781 characters). Median ms/call [min–max of batch means].

| Runtime | Version | Range |
| --- | --- | --- |
| Original native | 5.72 [5.54–6.08] | 7.29 [7.12–7.88] |
| Candidate | 4.38 [4.34–4.51] | 6.22 [5.96–6.87] |
| Node | 4.36 [4.19–4.61] | 6.47 [5.80–6.52] |
| JVM | 5.78 [5.76–6.06] | 7.77 [7.34–7.87] |

Reversing the native order gave 5.58 → 4.33 for version and 7.25 → 6.16 for ranges. The sampled original–Node difference projects to about 510 ms across 618 logs, roughly 55% of the installed 926 ms gap. The native improvement projects to about 660–675 ms. Sampling excludes the unbounded log and tag enumeration, and system load varied. The projection cannot attribute the remaining ~180 ms of observed improvement.

**Installed commands.** Fresh processes in rotating order, one warm-up and eight timed runs per command and runtime. Median ms. Every exit was zero. Both streams matched each runtime's warm-up byte for byte, and results agreed across runtimes.

| Command | Original native | Candidate | Node | JVM |
| --- | ---: | ---: | ---: | ---: |
| Digger all | 4896 | 4044 | 3970 | 5216 |
| Digger current | 40.6 | 34.5 | 150.7 | 336.3 |
| Tagger calculate-version | 59.2 | 55.7 | 161.8 | 349.7 |
| Work Cards list --status=archived --sort=entered | 109.5 | 103.3 | 213.6 | 426.3 |

All eight full-history pairs improved (722–2250 ms, median 853). The slowest round affected every runtime. A separate trace confirmed identical commands and output. An extra references TOOL-130 comparison swung from 91 to 153 ms. Alternating just the native builds for 16 more pairs gave 77.4 vs 76.6 ms, so the slowdown did not reproduce.

## Closeout review

- **Digger and other callers.** Existing installed tests [allContributionsIncludeTag, taggedContributionIncludesCustomStoryAndCoAuthor and gitFailureNamesFailedCommand](../../command-line-tools/digger-cli/src/jvmTest/kotlin/com/zegreatrob/tools/digger/cli/NativeDistributionTest.kt) check the tag, story, co-author and failed command. [annotatedHistoryWithLargeBodyAndLiteralTrace](../../command-line-tools/tagger-cli/src/jvmTest/kotlin/com/zegreatrob/tools/tagger/cli/NativeDistributionTest.kt) checks 1.1.0 and literal %n. [listAll](../../command-line-tools/work-cards-cli/src/jvmTest/kotlin/com/zegreatrob/tools/workcards/cli/NativeDistributionTest.kt) checks both card IDs. The timed archived list exercises [Git history](https://github.com/robertfmurdock/ze-great-tools/blob/5.31.0/tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ArchiveHistory.kt).
- **GitAdapter and runProcess.** The existing range algorithm and error mapping stay in place. Work Cards also calls runProcess directly. The linked macOS implementation owns Git lookup, launch and cleanup. A started process returning nonzero never triggers a retry.
- **macOS adapter.** [runsGitFromOverriddenPathWithLiteralArguments and repeatedGitLaunchesReleaseTheirDescriptors](../../tools/git-adapter/src/nativeTest/kotlin/com/zegreatrob/tools/adapter/git/RunProcessNativeTest.kt) caught the hardcoded prototype ignoring a Git wrapper and the original adapter growing from 5 to 21 open descriptors after 16 additional launches. The previous installed checks compared output only, so delayed descriptor reclamation escaped.
- **Stress probe.** Temporary native checks covered a Unicode directory with spaces, inherited and overridden variables, relative and empty PATH components, missing executable (127), missing directory, and concurrent 1 MiB stdout and stderr with distinct exact content and exit 17. After 300 successful and 30 failed launches only descriptors 0–2 remained. No adapter files appeared in the temp directory. Both original and direct NSTask launches decomposed é in arguments. No normalization change.
- **Review.** Testmints and production review checked wrapper sensitivity, cleanup and retry boundaries. Independent PATH review (elapsed time and tokens unavailable) found no change needed. No build logic, probe, algorithm or release changes retained.
