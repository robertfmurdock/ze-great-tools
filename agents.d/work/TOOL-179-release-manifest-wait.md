# TOOL-179 — Unblock stable releases waiting on the Tools publication manifest

**Work card protocol: 6**

## Goal

Let the stable [Build workflow](../../.github/workflows/main.yml) reach tagging once verification and assembly succeed. Preserve the combined Gradle graph and independent delivery branches from [TOOL-154](../work_completed/TOOL-154-gradle-release-orchestration.md). Keep standalone consumers and retries working.

## Flow

[Root](../../build.gradle.kts) requests releaseAndDistribute. The Tools build generates publication-fingerprints.tsv. Root uses it for version assignments and aggregate fingerprints before validating assets. Tagging gates GitHub publication. [Tools](../../tools/build.gradle.kts) and [Dashboard](../../tools-plugins/build.gradle.kts) consume the published record before distribution. During combined execution, included builds can still be waiting for that root publication when a root input provider asks Gradle to resolve the Tools task again.

## Constraints and acceptance evidence

- Use a disposable checkout without a remote. Replace tagging, publishing, staging and delivery with local guards before exercising the combined command. Delay command-line-tools:generateFingerprint so Tools finishes first. Check root task start and finish events and capture thread stacks on a bounded stall. Preserve producer ordering with missing and changed inputs. Verify both combined and standalone paths, including preview and comparison.
- Check the normal and simulated post-pause graphs, with and without selective publication. Keep the existing failure gates. Never publish, cancel a live run or retry a channel as a rehearsal.
- Escape: earlier rehearsals replaced side effects and varied destination ordering. A dry run never finalizes execution inputs. Exercise the real manifest bindings with included builds still waiting on the root.

## Plan

1. Evaluate separating producer scheduling from file lookup in every consumer of publicationManifestFile. Keep the Tools producer attached when a consumer runs alone. Check configuration cache reuse and bound the combined rehearsal. Review the first hosted release afterwards.

## Execution log

- 2026-12-20 — [Build 50652293467](https://github.com/robertfmurdock/ze-great-tools/actions/runs/50652293467) passed the Linux check, entered releaseAndDistribute for 5.13.1 and printed no further tasks for over five hours after :command-line-tools:check. No root aggregate, asset validation or tag appeared before cancellation. [5.13.0](https://github.com/robertfmurdock/ze-great-tools/actions/runs/50584218146) used standalone release. Its log includes all three. No hosted thread dump.
- 2026-12-20 — Reproduced at 2dacdf1a in a disposable clone on Gradle 9.9.4. Ran releaseAndDistribute with the workflow init script, --parallel --continue --no-configuration-cache --offline --max-workers=4 -PplannedPublication=false -Pversion=5.14.0 and a temporary init script. It guarded external actions, skipped test execution and asset validation, and delayed CLI fingerprinting by 12 seconds. The Tools producer finished. Root :generatePublicationVersions began without ending, even after CLI check finished. Interrupting the local run was necessary. Omitting the later aggregate manifest binding as in 4ce48fff also stalled. Both thread dumps show DefaultSynchronizer.takeOwnership via ensureProjectsConfigured, BuildScopedTaskResolver.resolveTask, BuildableBackedProvider and TransformBackedProvider during input finalization. This supports a cross-build wait locally. Hosted cause remains inferential.
- In the clone, replacing publicationManifest.elements.map with layout.file(providers.provider { toolsManifest.singleFile }) and declaring dependsOn(toolsManifest.buildDependencies) on consumers let the combined graph reach the deliberate tag guard with two and four workers. toolsManifest is the existing includedPublicationManifest("tools") collection renamed to avoid shadowing. With the inventory removed, standalone generatePublicationVersions restored a byte-identical file from cache. Reverting the experiment stalled again. Reapplying it completed version generation and aggregation and hit the guard in 15 seconds. This checks scheduling only. No change to release code, no real tagging, and no destination exercised.
- Control: unchanged 2dacdf1a with the same guard, delay and four workers reached the tag guard in 14 seconds when requesting standalone release. The candidate also stored and reused a configuration cache entry for generatePublicationVersions aggregateFingerprints in the clone.
