# TOOL-81 — Shorten `./gradlew check` without losing test confidence

**Work card protocol: 4**

## Goal

A full local `./gradlew check -q --console=plain` took about 15 minutes per run during TOOL-78/TOOL-80 (2026-12-08), with no output while the Tagger plugin functional suite ran. Every slice waits on that check before committing, so the cost compounds. Reduce wall-clock time for the full check while keeping each contract's evidence at the boundary that owns it. Follows [TOOL-68](../work_completed/TOOL-68-reduce-tagger-functional-test-runtime.md), which trimmed one functional class.

## Flow

A contributor runs `./gradlew check` from the root composite. Gradle runs JVM and JS test tasks across `tools`, `command-line-tools`, and `tools-tests`; the plugin functional suites launch a nested TestKit build per shared-spec scenario (`CalculateVersionFunctionalTest`, `CurrentContributionFunctionalTest`, `AllContributionFunctionalTest`, and others). `tools-tests/tagger-plugin-test/build.gradle.kts` serializes its suites because TestKit builds share `tools` and `tools-plugins` outputs.

## Constraints and acceptance evidence

- Measure first: record a baseline (task durations from a build scan or `--profile`, per-class suite times from test XML) under stated cache conditions, and identify where time goes before choosing changes. Record before and after with the same invocation.
- Preserve evidence: each shared-spec scenario keeps running against every form factor unless a narrower interface proves the same contract; record any moved coverage and why it still fails for a plausible regression (Testmints review required).
- Candidate directions to evaluate, not commitments: sharing one TestKit project or daemon setup across scenarios, running the shared plugin specs with fewer nested builds (for example ProjectBuilder for configuration-only scenarios), removing the shared-output hazard so suites can run in parallel, and skipping repeated work through task inputs or the build cache.
- A faster check must still be the single gate before committing; do not replace it with a partial check.

## Plan

1. **Owner: unassigned.** Record a baseline profile of the full check and the slowest suites.
2. Choose changes from the evidence with the maintainer.

## Execution log

- Origin (2026-12-08): the maintainer asked for this card after repeated ~15-minute checks during the TOOL-78/TOOL-80 major release.
