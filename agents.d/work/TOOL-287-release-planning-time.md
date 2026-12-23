# TOOL-287 — Shorten CI preparation before release verification

**Work card protocol: 7**

## Goal

Maintainers get to checkRelease sooner on a push while retaining the same version, fingerprint comparison, CLI origins and publication plan.

## Flow

The [Build workflow](../../.github/workflows/main.yml) resolves the previous version, compares release evidence, calculates the candidate and prepares CLI inputs before [planPublication](../../build.gradle.kts) consumes them. Trace what each invocation requires at configuration time and what can flow between Gradle tasks during execution. End at the handoff to checkRelease.

## Constraints and acceptance evidence

- Compare equivalent CI paths from Gradle setup through the start of verification. Distinguish runner startup, build logic compilation, dependency downloads, remote evidence retrieval and repeated configuration. Record elapsed time and invocation count. Moving work into checkRelease does not count as a saving.
- Preserve first-release detection, missing evidence handling, snapshot selection, candidate and target consistency, credentials and failure reporting. Verify that stale inputs cannot satisfy a new plan. Keep Gradle responsible for task ordering.
- Use existing logs and tests. Compare hosted timings on normal builds with similar cache state. A warm local run alone cannot establish runner savings.

## Plan

1. Attribute the first previousVersion invocation using hosted logs and available profiles. For later planning, compare the current two invocations against [TOOL-207's four-command baseline](../context/GITHUB_ACTIONS_PLAYBOOK.md#cost-of-stable-preparation). Linux added 56 file rows and an incompatible header. Revisit that boundary only if a change addresses the inventory mismatch.
2. Remove the largest demonstrated repeat cost at its owner. If configuration inputs require separate invocations, preserve those boundaries and target the measured startup or resolution cost instead. Verify the candidate handoff and compare elapsed time.

## Execution log

- 2026-12-23 — [Planning correction](../failure-log.md#tool-286-and-tool-287). The earlier study began after version calculation. The first hosted Gradle build remains a distinct question.

- 2026-12-23 — Across the five main builds sampled in [TOOL-284](TOOL-284-select-native-cli-verification.md), median step times were 85 seconds for previous release lookup, 51 seconds for comparison and 57 seconds for planning. These are whole steps, including startup. [TOOL-277](TOOL-277-fingerprint-github-delivery-adapter.md) concerns the broader GitHub integration design.
