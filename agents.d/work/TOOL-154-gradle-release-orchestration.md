# TOOL-154 — Let Gradle schedule independent release work

**Work card protocol: 6**

## Goal

Reduce sequential Gradle invocations in the [commit workflow](../../.github/workflows/main.yml). Give Gradle enough of the dependency graph to start independent work as soon as its inputs and workers are available. Keep the same entry points usable locally for diagnosis and individual retries.

## Flow

1. Today Actions sequences previous-release lookup, comparisons, version calculation, verification, planning, release and distribution. Identify which results must exist at Gradle configuration time and which can flow between tasks at execution time.
2. The [root build](../../build.gradle.kts) and included builds declare producers and consumers for shared inputs. Let independent comparisons and checks overlap where possible. Keep Actions responsible for runner setup, credentials, GitHub reporting and any necessary boundaries between builds.
3. Finish verification, sign the selected files and publish one verified GitHub release before any stable registry delivery. Preserve the [release and distribution contract](../context/GITHUB_ACTIONS_PLAYBOOK.md#stable-distribution).
4. Let each destination start when its own prerequisites succeed. A slow npm download should not hold up Central. A failed download must block its own upload while unrelated destinations can finish. Report each outcome, fail the run on required failures and still collect results.

## Constraints and acceptance evidence

- Compare before and after counts for snapshots, full and selective releases on the same inputs. Explain each remaining invocation boundary and check for repeated configuration or duplicate work. A wrapper that launches the same sequence internally does not count as consolidation.
- Rehearse with isolated destinations and Gradle parallel execution enabled. Hold one destination during staging and observe another complete before releasing it. Verify ordering within each destination and the shared GitHub publication gate. A dry run shows task selection only. Check the same outcomes with one worker.
- Inject a failed prerequisite and a failed upload separately. Verify skipped dependents, independent successes, accurate channel history, overall failure and result collection. Retry one destination without retagging, rebuilding archived Maven files or repeating successful deliveries.
- Preserve snapshot behavior, the active publication policy, selective version assignments and the block on unconfirmed retention. Keep credentials scoped to their destinations. Preserve [GitHub Checks visibility](TOOL-125-github-checks-isolation.md). No live publication, status writes or quota-consuming rehearsals.

## Plan

1. Map current invocations to their inputs, outputs, build versions and credentials. Start with the eight distribution calls. Inspect [Portal version assignment](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/Distribution.kt) and [Tools task selection](../../tools/build.gradle.kts) before deciding which configuration boundaries must remain.
2. Move staging and delivery ordering into Gradle. Exercise failure isolation, concurrent progress and standalone retries before simplifying the workflow.
3. Consolidate comparisons, planning and verification where the inputs allow it. Compare task graphs, invocation counts and elapsed time under comparable conditions. Document remaining boundaries and local commands.

## Execution log

- 2026-12-20 — After [TOOL-141](../work_completed/TOOL-141-retry-maven-publication.md), the maintainer prioritized Gradle scheduling over a fixed sequence of pipeline steps. At 2eda7650, counting workflow Gradle calls with an existing previous release, including result collection and excluding the version banner, gives 8 for snapshots, 18 for full releases and 20 for selective releases. Both stable paths use two calls per destination. These are static counts, not timing measurements. No fixed invocation target was chosen.
