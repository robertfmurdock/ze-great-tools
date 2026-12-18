# TOOL-129 — Compare Kotlin/Wasm with native, JVM and Node Tagger

**Work card protocol: 5**

## Goal

Decide whether either Kotlin/Wasm target earns a place in CLI distribution. Use Tagger as the first workload because [TOOL-106](../work_completed/TOOL-106-tagger-native-proof-of-concept.md) measured the same command across three runtimes. Test two distinct propositions: wasmJs could improve the existing Node path, and wasmWasi could deliver a portable command with low startup cost. Neither result gates native delivery.

## Flow

1. A contributor builds Tagger from one revision with the same version label. Today the [CLI](../../command-line-tools/tagger-cli/build.gradle.kts) produces JVM and Node distributions. Use the available native build for comparison.
2. Try wasmJs under Node with host file and child-process APIs, then wasmWasi under a compatible standalone runtime. Trace the shared CLI, Clikt and Markdown help, serialization, time, regex and Git dependencies through compilation and execution. Verify the actual compiler, library variants and runtime features available at investigation time.
3. Invoke each viable command from a repository. The host supplies arguments, environment, current directory, file access, stdout, stderr and exit status. Tagger runs external Git and calculates a version through its shared implementation. Include any launcher, host imports, permissions and precompilation in the installation and timing account.
4. Compare what a user must install and how long the whole command takes. Recommend adoption, a specific follow-up, or stopping for each target. Explain which findings carry over to Digger and Work Cards.

## Constraints and acceptance evidence

- Keep probes in a disposable Gradle build outside normal build, publication and fingerprint graphs. Publish nothing. Follow [tooling lifetime](../context/TOOLING_LIFETIME.md). Keep reproducible commands, versions and findings on this card.
- Establish feasibility separately. Verify Git invocation with literal arguments, working directory, environment, output and failure status early. Check WASI process support before designing a host. If missing, evaluate the smallest credible host bridge and identify any per-platform binaries it requires. Do not turn the investigation into a new runtime or a port of missing upstream libraries.
- For a blocked path, record the smallest reproducer, exact failing boundary, error, alternatives tried and what would unblock it. A core-only measurement can isolate computation but cannot stand in for CLI performance. A concrete blocker on one path does not end the other.
- Compare each working executable with JVM on a real tagged fixture. Check version, help, guide, settings reads and writes, JSON, --show-commands, malformed input and Git failure, including both output streams and exit codes. Exercise applicable shared tests. Record differences.
- Rerun baselines on the same machine and revision. Recreate TOOL-106's annotated 1.0.0 histories with 3 and 2,000 subsequent commits. Time --version and calculate-version separately with fresh processes, one warm-up and at least five measured runs per case. Report medians, spread, cache policy, machine, tool versions and exact commands. Measure Git separately where practical. Distinguish first run, cached compilation and any ahead-of-time preparation. Include a bare host startup control to understand runtime overhead.
- Report clean, version-change and unchanged build times, artifact and installed sizes, runtime prerequisites and portability limits. Distinguish measured portability from inference. Compare wasmJs with Kotlin/JS under the same Node version and wasmWasi with native including host costs. Explain whether any gains warrant the packaging and maintenance effort.

## Plan

1. Resolve dependencies and exercise the host boundary for both targets. Capture blockers before investing in CLI wiring.
2. Run parity and cost comparisons for viable targets. Record a decision per target and create a delivery card only for a distinct outcome worth pursuing.

## Execution log

- 2026-12-18: Opened after the native trial. A process wait alone changed small-history latency by roughly 200 ms there, so host integration is part of the measurement.
