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

1. **Owner: current agent.** Validate the freshness-test change with the full check, then compare a representative full rerun under matching conditions.
2. Resolve the release review's unified-regex token overlap finding and review the whole release and this card independently before closeout.

## Execution log

- Origin (2026-12-08): the maintainer asked for this card after repeated ~15-minute checks during the TOOL-78/TOOL-80 major release.
- Baseline (2026-12-09, `91fac474`, warm dependencies and outputs): `./gradlew check -q --console=plain --profile` passed in 15.524 s with both plugin functional suites up-to-date. A `--rerun-tasks` full profile was interrupted after 10m31s with the Digger functional suite still running; it is not a completed baseline. Previous XML reports identified Tagger's calculate-version classes (168 s and 159 s), Digger's current contribution (159 s), freshness (136 s), and all contribution (121 s) as major costs; these are historical, not controlled comparative measurements.
- Freshness experiment: two runs of `./gradlew :tools-tests:digger-plugin-test:functionalTest --tests '*ContributionFreshnessFunctionalTest' --no-build-cache -q --console=plain --profile`, with warm dependencies and fresh TestKit fixtures, passed all five cases. Suite XML time fell from 83.574 s to 55.032 s. The fresh comparison now uses per-task `--rerun` on the contribution tasks instead of `--rerun-tasks` on the entire included build. `gitHead` is untracked and still executes on every build; the full JSON and HEAD comparisons remain. Single-run timings include startup and machine variation; a full-check comparison remains outstanding.
- Release review (requested for TOOL-78/80): a padded unified version regex with no participating semver group swallowed story, ease, and co-author tokens. A core regression test reproduced the loss and passes on JVM and JS after ignoring nonparticipating matches. **Remaining:** when a named group does participate, a padded whole match can still swallow surrounding metadata. Arbitrary groups can contain padding themselves, and common Kotlin/JS does not expose group ranges; define and validate a cross-platform precedence policy before calling this resolved. The preliminary independent review has not completed the full final checklist.
- Validation: `./gradlew check -q --console=plain` passed with the current changes. Independent Testmints review confirmed the targeted reruns preserve the freshness comparison; the remaining unified-regex case still needs a test and resolution.
