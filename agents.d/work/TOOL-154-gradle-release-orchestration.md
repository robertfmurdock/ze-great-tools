# TOOL-154 — Let Gradle schedule independent release work

**Work card protocol: 6**

## Goal

Reduce sequential Gradle invocations in the [commit workflow](../../.github/workflows/main.yml). Give Gradle enough of the dependency graph to start independent work as soon as its inputs and workers are available. Keep the same entry points usable locally for diagnosis and individual retries.

## Flow

1. [Actions](../../.github/workflows/main.yml) looks up the previous version, stages its assets and requests all three comparisons at the previous version with `--continue`. Only a successful aggregate comparison signals Tagger to force a snapshot.
2. Tagger calculates the candidate. [Root tasks](../../build.gradle.kts) refresh history for a listing-backed preview. The monitored candidate check still owns native verification and dashboard reporting. Selective publication saves uniform fingerprints, previews at the previous version and verifies assigned versions before release configuration.
3. Release signs selected files and verifies the draft before publication. Successful stable publication enables distribution steps in the same Build job. Contributions follow successful delivery and result collection always runs.
4. Today Actions sequences destination steps with scoped credentials. Move scheduling into Gradle within this job. Central and npm consume fresh stage outputs. Portal reads staged versions before configuring publishers. Dashboard checks its binary against the staged JAR. Central keeps its pending/success protocol. Actions records the other step outcomes.

## Constraints and acceptance evidence

- Compare before and after counts for snapshots, full and selective releases on the same inputs. Explain each remaining invocation boundary and check for repeated configuration or duplicate work. A wrapper that launches the same sequence internally does not count as consolidation.
- Rehearse with isolated destinations and Gradle parallel execution enabled. Hold one destination during staging and observe another complete before releasing it. Verify ordering within each destination and the shared GitHub publication gate. A dry run shows task selection only. Check the same outcomes with one worker.
- Inject a failed prerequisite and a failed upload separately. Verify skipped dependents, independent successes, accurate channel history, overall failure and result collection. Retry one destination without retagging, rebuilding archived Maven files or repeating successful deliveries.
- Preserve snapshot behavior, the active publication policy, selective version assignments and the block on unconfirmed retention. Keep credentials scoped to their destinations. Preserve [GitHub Checks visibility](../work/TOOL-125-github-checks-isolation.md). No live publication, status writes or quota-consuming rehearsals.

## Plan

1. Keep one Build job. Give Gradle independent destination branches while preserving credential scope and channel history. Resolve how to provide credentials to each publisher without exposing them to other publishers.
2. Hold npm staging and verify Central can complete in the same Gradle execution. Repeat the failure, retry and single-worker checks against that graph before closing.

With an existing baseline, excluding the banner and counting result collection, workflow Gradle calls fell from 8 to 6 for snapshots, 18 to 13 for full releases and 20 to 15 for selective releases. These are workflow counts. No end-to-end time saving is assumed.

## Execution log

- 2026-12-20 — After [TOOL-141](../work_completed/TOOL-141-retry-maven-publication.md), the maintainer prioritized Gradle scheduling over a fixed sequence of pipeline steps. At 2eda7650, counting workflow Gradle calls with an existing previous release, including result collection and excluding the version banner, gives 8 for snapshots, 18 for full releases and 20 for selective releases. Both stable paths use two calls per destination. These are static counts, not timing measurements. No fixed invocation target was chosen.
- 2026-12-20 — Compared the same offline 9.8.7 inputs with a warm configuration cache. Three calls took 0.773 + 0.717 + 0.590 seconds versus 0.915 combined. Sorted output matched across all 52 lines despite the expected aggregate mismatch. A matching aggregate still exported true with an injected project diagnostic failure. The previous version must precede configuration, Tagger consumes the match after comparison, and verification uses the calculated candidate with Linux targets. Preview uses previous-version metadata. Selective preparation needs default-target candidate assets, then preview assignments, then generated metadata for release preflight. Release keeps separate signing credentials. Collection runs even after failure.
- 2026-12-20 — [Distribution](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/Distribution.kt) registers always-refreshed stage outputs. [Tools](../../tools/build.gradle.kts) wires Central to [preflight](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/RecoverMaven.kt), and root wires npm directly. A single all-channel Gradle process would share signing, registry and provenance credentials. Portal needs inventory before configuration and [Dashboard](../../tools-plugins/dashboard-test-summary/build.gradle.kts) cannot use its own build's staging implementation during bootstrap. Keep those two stage calls separate. See [local commands](../context/GITHUB_ACTIONS_PLAYBOOK.md#stable-distribution).
- 2026-12-20 — Read-only review prompted a separate npm job for OIDC and restoring the success gate on stable contributions. Review took about half a minute, token usage unavailable. Workflow concurrency now spans distribution. Reviewed task inputs and outputs, tests with Testmints and the whole diff. Rehearsal hooks stayed outside the repository.

- 2026-12-20 — Reopened at the maintainer’s direction. Removed the separate Actions jobs from 951f61a4. The two-checkout rehearsal demonstrated independent processes only. Gradle scheduling across destinations remains unverified.

## Verification walkthrough

- [Workflow](../../.github/workflows/main.yml) restores one Build job with release-gated steps, per-channel reporting and always-run collection. Stable and snapshot release dry runs selected verification and the snapshot graph additionally selected Tools and CLI release. Neither selected stable distribution. The pause remains in force. Listing-backed preview selected history before planning. [PublicationPreviewTest](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/PublicationPreviewTest.kt) `unconfirmedRetentionBlocksPlanningWithoutRepublishingUnchangedModules` checks the blocked coordinate and absent plan. `runtimeChangeAdvancesPluginAndMarkerButRetainsUnrelatedVersion` checks both assignment directions.
- [MavenRecoveryTest](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/MavenRecoveryTest.kt) `onlyPublishedMatchingTagCanSupplyCentralAmongOtherAssets` rejects draft and wrong-tag listings. `freshDeliveryUsesArchiveWithoutRegistryReadsAndPendingAttemptBlocksReplay` checks selected paths and pending refusal. [DistributionTest](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/DistributionTest.kt) `selectedLibraryAndRetainedPluginDoNotRequireEachOthersArchives` checks all four payloads. `missingPublisherCannotConfirmSelectedPortalVersion` checks failure on a missing selected ID.
- Disposable Gradle init hooks replaced network actions with local markers. Before wiring, standalone consumers failed on missing staging. With parallel execution in two checkouts, held npm staging until Central finished stage, preflight, initialize, upload, close and release. With one worker each completed in order. Injected npm staging failure stopped before delivery. Central upload failure stopped before close and success. Both returned nonzero. An npm-only retry staged and delivered alone. Central dry run selected no rebuild or tag. `collectResults` ran successfully. These probes exercise Gradle edges. Hosted scheduling, status writes and live registry behavior remain untested. No live release or quota use.
