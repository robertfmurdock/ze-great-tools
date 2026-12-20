# TOOL-179 — Unblock stable releases waiting on the Tools publication manifest

**Work card protocol: 6**

## Goal

Let the stable [Build workflow](../../.github/workflows/main.yml) reach tagging once verification and assembly succeed. Preserve the combined Gradle graph and independent delivery branches from [TOOL-154](../work_completed/TOOL-154-gradle-release-orchestration.md). Keep standalone consumers and retries working.

## Flow

[Root](../../build.gradle.kts) requests releaseAndDistribute. The Tools build generates publication-fingerprints.tsv. Root uses it for version assignments and aggregate fingerprints before validating assets. Tagging gates GitHub publication. [Tools](../../tools/build.gradle.kts) and [Dashboard](../../tools-plugins/build.gradle.kts) consume the published record before distribution. Each root consumer schedules the Tools producer through the file collection’s build dependencies. Its file provider reads only the path, avoiding a second task lookup while Tools waits for root publication.

## Constraints and acceptance evidence

- Use a disposable checkout without a remote. Replace tagging, publishing, staging and delivery with local guards before exercising the combined command. Delay command-line-tools:generateFingerprint so Tools finishes first. Check root task start and finish events and capture thread stacks on a bounded stall. Preserve producer ordering with missing and changed inputs. Verify both combined and standalone paths, including preview and comparison.
- Check the normal and simulated post-pause graphs, with and without selective publication. Keep the existing failure gates. Never publish, cancel a live run or retry a channel as a rehearsal.
- Escape: earlier rehearsals replaced side effects and varied destination ordering. A dry run never finalizes execution inputs. Exercise the real manifest bindings with included builds still waiting on the root.

## Outcome

[Build 50690650057](https://github.com/robertfmurdock/ze-great-tools/actions/runs/50690650057) completed the combined graph at 2d42499e and published [5.14.0](https://github.com/robertfmurdock/ze-great-tools/releases/tag/5.14.0). The annotated tag resolves to the fix. The release step took 161 seconds. The existing pause still applies to Tools Maven and plugin publication.

## Execution log

- 2026-12-20 — [Build 50652293467](https://github.com/robertfmurdock/ze-great-tools/actions/runs/50652293467) passed the Linux check, entered releaseAndDistribute for 5.13.1 and printed no further tasks for over five hours after :command-line-tools:check. No root aggregate, asset validation or tag appeared before cancellation. [5.13.0](https://github.com/robertfmurdock/ze-great-tools/actions/runs/50584218146) used standalone release. Its log includes all three. No hosted thread dump.
- 2026-12-20 — Reproduced at 2dacdf1a in a disposable clone on Gradle 9.9.4. Ran releaseAndDistribute with the workflow init script, --parallel --continue --no-configuration-cache --offline --max-workers=4 -PplannedPublication=false -Pversion=5.14.0 and a temporary init script. It guarded external actions, skipped test execution and asset validation, and delayed CLI fingerprinting by 12 seconds. The Tools producer finished. Root :generatePublicationVersions began without ending, even after CLI check finished. Interrupting the local run was necessary. Omitting the later aggregate manifest binding as in 4ce48fff also stalled. Both thread dumps show DefaultSynchronizer.takeOwnership via ensureProjectsConfigured, BuildScopedTaskResolver.resolveTask, BuildableBackedProvider and TransformBackedProvider during input finalization. This supports a cross-build wait locally. Hosted cause remains inferential.
- In the clone, replacing publicationManifest.elements.map with layout.file(providers.provider { toolsManifest.singleFile }) and declaring dependsOn(toolsManifest.buildDependencies) on consumers let the combined graph reach the deliberate tag guard with two and four workers. toolsManifest is the existing includedPublicationManifest("tools") collection renamed to avoid shadowing. With the inventory removed, standalone generatePublicationVersions restored a byte-identical file from cache. Reverting the experiment stalled again. Reapplying it completed version generation and aggregation and hit the guard in 15 seconds. This checks scheduling only. No change to release code, no real tagging, and no destination exercised.
- Control: unchanged 2dacdf1a with the same guard, delay and four workers reached the tag guard in 14 seconds when requesting standalone release. The candidate also stored and reused a configuration cache entry for generatePublicationVersions aggregateFingerprints in the clone.

- 2026-12-20 — [Build 50685494791](https://github.com/robertfmurdock/ze-great-tools/actions/runs/50685494791) passed Linux checks for 5.14.0. Release printed :generatePublicationVersions, then stopped reporting tasks after :command-line-tools:check at 22:24:04 UTC. RoB authorized cancellation and a fix push if the stall recurred. Cancelled at 22:29:57 UTC. No 5.14 tag, draft or recorded delivery was found.
- Applied the tested split in the root build. The version task keeps its separate planned input. Aggregate, comparison and preview tasks schedule the Tools producer directly. With the same delay, the guarded combined graph reached the deliberate tag stop in 20 seconds. Standalone comparison regenerated a stale inventory before reading it and matched the saved candidate byte for byte. The active pause rejected planned version generation. In the disposable clone only, simulating an expired pause allowed first-release preview preparation and planned version generation. Both full and planned combined dry runs selected the archive, publication and destination tasks. These dry runs check selection only.

- Hosted verification — Release started at 23:02:08 UTC. Root version generation appeared at 23:02:21, aggregation and asset validation at 23:03:10, check and tag at 23:03:40–41, GitHub publication at 23:04:33 and distribution completion at 23:04:49. No manual channel retry.

## Review

- Component map — [Release and distribute](../../.github/workflows/main.yml) requests the same combined graph. [Root bindings](../../build.gradle.kts) use the producer already attached by [includedPublicationManifest](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationFingerprintsTask.kt). Version generation, comparison, preview comparison, preview and aggregation receive the file path separately. Planned version generation still requires preview verification. Downstream publication gates are unchanged.
- Test walkthrough — The guarded rehearsal distinguished task start from completion with Tools waiting on root publication. Reverting the split stalled version generation again. Reading the path alone would miss a stale inventory on standalone invocation, which the comparison probe checked by replacing the input and verifying regeneration. The full Gradle check and live run passed. Keeping the combined graph preserves the scheduling required by TOOL-154. The one-off delay and thread probes stayed outside the repository.
