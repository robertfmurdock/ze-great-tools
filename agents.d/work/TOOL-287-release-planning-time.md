# TOOL-287 — Shorten CI preparation before release verification

**Work card protocol: 8**

## Goal

Maintainers get to checkRelease sooner on a push while retaining the same version, fingerprint comparison, CLI origins and publication plan.

## Flow

The [Build workflow](../../.github/workflows/main.yml) resolves the previous version, compares release evidence, calculates the candidate and prepares CLI inputs before [planPublication](../../build.gradle.kts) consumes them. Trace what each invocation requires at configuration time and what can flow between Gradle tasks during execution. End at the handoff to checkRelease.

## Constraints and acceptance evidence

- Compare equivalent CI paths from Gradle setup through the start of verification. Distinguish runner startup, build logic compilation, dependency downloads, remote evidence retrieval and repeated configuration. Record elapsed time and invocation count. Moving work into checkRelease does not count as a saving.
- Preserve first-release detection, missing evidence handling, snapshot selection, candidate and target consistency, credentials and failure reporting. Verify that stale inputs cannot satisfy a new plan. Keep Gradle responsible for task ordering.
- Use existing logs and tests. Compare hosted timings on normal builds with similar cache state. A warm local run alone cannot establish runner savings.

## Plan

1. Recheck current lookup costs with [TOOL-340](TOOL-340-rank-remaining-ci-costs.md) before optimizing. If still material, obtain a phase breakdown of previousVersion from an accessible Build profile. The three older scans require activation. Compare later planning against [TOOL-207](../context/GITHUB_ACTIONS_PLAYBOOK.md#cost-of-stable-preparation). Linux added 56 file rows and an incompatible header. Revisit that boundary only if a change addresses the mismatch.
2. Remove the largest demonstrated repeat cost at its owner. If configuration inputs require separate invocations, preserve those boundaries and target the measured startup or resolution cost instead. Verify the candidate handoff and compare elapsed time.
3. Record who checked that the timing comparison covers the same work and the resulting release plans agree.

## Execution log

- 2026-12-23 — [Planning correction](../failure-log.md#tool-286-and-tool-287). The earlier study began after version calculation. The first hosted Gradle build remains a distinct question.

- 2026-12-23 — Across the five main builds sampled in [TOOL-284](TOOL-284-select-native-cli-verification.md), median step times were 85 seconds for previous release lookup, 51 seconds for comparison and 57 seconds for planning. These are whole steps, including startup. [TOOL-277](../work_completed/TOOL-277-fingerprint-github-delivery-adapter.md) concerns the broader GitHub integration design.
- 2026-12-25 — Read the five Build job logs from the start of `previous=$(./gradlew previousVersion -q)` to the start of `:compareRelease`. In sample order the intervals were [25.2 s](https://github.com/robertfmurdock/ze-great-tools/actions/runs/51181782707/job/158092671272), [85.1 s](https://github.com/robertfmurdock/ze-great-tools/actions/runs/51214749075/job/158189884901), [89.6 s](https://github.com/robertfmurdock/ze-great-tools/actions/runs/51222852692/job/158216891197), [129.7 s](https://github.com/robertfmurdock/ze-great-tools/actions/runs/51244359064/job/158288205727) and [67.4 s](https://github.com/robertfmurdock/ze-great-tools/actions/runs/51250002872/job/158306799584). All restored caches and ran `./gradlew --version` beforehand. The first two restored identical wrapper, generated JAR, transforms, dependency and build cache keys. Matching keys still left a 60 s spread. They do not guarantee matching task hits or identical revisions.
- The [workflow](../../.github/workflows/main.yml) includes validation and environment handoff in this interval. Each quiet invocation left no timestamped output between the step header and comparison. The first pair's scan IDs are `lxk2l4fornor6` and `hvmbpre6d2u7u`. I could not access their profiles. No evidence yet identifies a repeat cost worth removing. Preserve the separate candidate and Linux inventory boundaries pending attribution.
- 2026-12-26 — [5.26.0](https://github.com/robertfmurdock/ze-great-tools/actions/runs/51897961887/job/160454465782) took 34.6 s from previousVersion to compareRelease, 26.8 s from comparison to calculateVersion and 32.9 s from the planning step to checkRelease. The previousVersion scan `rqnqsl3dwmqxq` and both earlier comparison scans open on an activation page. Without access to a phase breakdown those intervals cannot distinguish configuration from task execution. No scan was activated.

- 2027-01-01 — Lookup took 21 s on [#1668](https://github.com/robertfmurdock/ze-great-tools/actions/runs/53209797878) and 24 s on [#1669](https://github.com/robertfmurdock/ze-great-tools/actions/runs/53211281060). Two observations cannot establish a new median or attribute the difference.
