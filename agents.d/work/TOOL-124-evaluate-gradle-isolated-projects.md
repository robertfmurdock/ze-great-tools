# TOOL-124 — Evaluate Gradle Isolated Projects for this build and plugin consumers

**Work card protocol: 5**

## Goal

Decide whether to enable [Isolated Projects](https://docs.gradle.org/9.9.4/userguide/isolated_projects.html) in ze-great-tools and identify which public plugins consumers can use with isolation enabled. Base the recommendation on observed behavior, configuration time and IntelliJ IDEA sync time. Leave repository defaults, plugin contracts and release wiring unchanged.

## Flow

1. **Repository** — A contributor runs `./gradlew help` and `./gradlew check` in the [composite build](../../settings.gradle.kts), then syncs the same checkout in IntelliJ IDEA. Compare the [current settings](../../gradle.properties) with a local opt-in to isolation. CLI and IDE workflows may expose different violations.
2. **Consumers** — A separate TestKit build applies each public plugin by ID and exercises an ordinary operation with isolation off and on. Start with GitHub Checks, where one root plugin observes tasks across build boundaries.
3. **Decision** — Use the violation inventory, consumer results and paired timings to recommend adoption, targeted migration or deferral. Give each plugin a separate compatibility assessment even if this repository cannot enable isolation yet.

## Constraints and acceptance evidence

- **Repository** — Start with `./gradlew help --isolated-projects -Dorg.gradle.isolated-projects.diagnostics=true`, then exercise `check`. For IDEA sync use temporary local properties in a disposable checkout. Record each distinct violation with the triggering workflow, owning build or plugin, source location or version, and smallest reproduction. Separate first-party issues, upstream blockers and unrelated baseline failures. Repeat without diagnostics to establish actual compatibility. Record configuration cache storage and reuse separately.
- **Consumers** — Cover GitHub Checks, Work Cards, Digger, Tagger, Fingerprint, Certifier and Dashboard Test Summary. Reuse existing functional scenarios where possible. Enable isolation in the consumer itself. For each plugin record the operation, expected and actual observable result, violations and cache reuse. Include a multi-project or composite consumer wherever the operation crosses project or build boundaries. Mark blocked or untested cases explicitly.
- **GitHub Checks** — Exercise [TOOL-123](../work_completed/TOOL-123-included-build-task-visibility.md)'s [overlapping task scenario](../../tools/github-checks-plugin/src/test/kotlin/com/zegreatrob/tools/checks/ChecksTest.kt) on fresh and reused graphs. Verify one check, distinct active paths and matching completions through the local HTTP fixture. Review [graph traversal and predicate registration](../../tools/github-checks-plugin/src/main/kotlin/com/zegreatrob/tools/checks/GitHubChecksPlugin.kt) against Gradle's cross-build constraints. Enforcement is incomplete in 9.9.4, so record any remaining uncertainty even on a clean run.
- **Performance** — Compare isolation off and on at the same revision with the same machine, wrapper, JDK, IDEA version, worker limits and warm dependency caches. After warm-up, alternate at least three measured runs per mode for a configuration cache miss on `check` and for an IDEA Gradle reload. Record how misses were induced and verified, configuration and total build times separately, sync duration, raw samples, medians and spread. Keep cache hits separate. Exclude diagnostics runs from adoption timings. If a workflow cannot complete reliably, record the blocker and leave its benefit unknown.
- **Decision** — Weigh repeatable gains against variance, compatibility gaps and migration cost. Record the evidence and revisit condition for each recommendation. Use existing reports and disposable probes. Keep fixes, permanent verification, publication and enabling isolation by default outside this investigation. Open focused follow-up cards for distinct work justified by the results.

## Plan

1. Establish the baseline and collect CLI and IDEA diagnostics. IDEA sync needs a working IntelliJ Gradle import. If unavailable, record the missing evidence for a maintainer with the checkout and continue the CLI and consumer work.
2. Run the consumer comparisons independently of repository adoption, starting with the GitHub Checks composite.
3. Measure comparable workflows, reconcile findings and record the adoption and consumer decisions.

## Execution log

- 2026-12-18 — TOOL-123 verified configuration cache reuse with parallel included tasks. That evidence leaves isolation untested. The repository already enables parallel execution and configuration caching, making cache misses and IDE sync the relevant performance questions.
