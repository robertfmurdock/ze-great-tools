# TOOL-106 — Prototype a native Tagger CLI

**Work card protocol: 5**

## Goal

Build and evaluate a Kotlin/Native Tagger executable as an opt-in proof of concept, initially on macOS ARM64. Its code can live on main without triggering a release or making native compilation, assembly, or verification part of ordinary builds and checks. Official platform support and publication require a separate decision.

## Flow

1. A contributor explicitly opts into the prototype and invokes its documented Gradle build and verification entry points. Ordinary development, CI, and release invocations do not opt in.
2. The native build reuses Tagger's shared CLI and core behavior, supplies the platform operations needed to read and write files, load help, and run Git, and produces a local executable.
3. The contributor runs that executable against a Git repository and compares its behavior and practical costs with existing Tagger distributions. Today Tagger supports JVM and Node.js; its shared modules do not declare native targets.

## Constraints and acceptance evidence

- Keep the prototype and its dependencies out of default root and included-build `assemble`, `check`, release and publication task graphs, including their module-level counterparts. A normal invocation must not require a native toolchain or build native artifacts. Opt-in must be explicit and off by default; adding a native target alone may automatically attach tasks to lifecycle aggregates.
- Inspect the existing commit-triggered release and fingerprint rules before choosing placement. Demonstrate that a commit containing the prototype does not itself trigger a release or alter published artifacts or coordinates, using the real release selection inputs and representative task graphs or existing verification. If that cannot be guaranteed, resolve the mechanism before landing rather than relying only on task exclusion.
- Explicitly build and test the prototype on macOS ARM64. Exercise a real Git fixture, version calculation, help and guide, settings and output files, error reporting and exit statuses, and relevant shared tests. Compare observable results with an existing distribution. Record missing parity or unsupported behavior; the prototype does not imply official support.
- Compare native, JVM, and Node distributions on the same machine and representative Git fixtures. Measure executable or installed distribution size, clean and incremental build times, startup latency (such as `--version`), and end-to-end version calculation on both small and larger histories. Include repeated runs, a stated warm/cold-cache method, commands, environment, and limitations; separate Git subprocess time where practical. Record the results and whether they justify native support, without assuming a speedup. Git remains an external runtime requirement.
- Document the opt-in entry points and requirements for contributors. Keep normal JVM and Node behavior unchanged. No native artifacts are published and no platform support or release automation is added by this card. Apply tooling-lifetime guidance to any retained experimental automation.

## Plan

1. Current owner: the agent picking up this card. Trace release triggers, fingerprints, and lifecycle aggregation; choose an opt-in design that satisfies the isolation constraints and identify the shared native dependency and platform boundaries.
2. Implement the explicitly invoked prototype and its verification together, then collect isolation, behavior, and measurement evidence. Record findings and recommend whether to pursue official support or remove the experiment.

## Execution log

- 2026-12-11: Created to investigate native Tagger without turning the experiment into a default build, check, or release commitment. Root and included builds aggregate lifecycle tasks, so isolation must be demonstrated rather than assumed.
