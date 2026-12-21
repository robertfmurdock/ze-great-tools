# TOOL-197 — Invalidate standalone fingerprints on source root moves

**Work card protocol: 7**

## Goal

Let standalone [FingerprintTask](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/FingerprintTask.kt) callers trust incremental and restored outputs when unchanged files move between source trees. Preserve digest encoding and relocation. RoB owns any public API decision.

## Flow

A caller registers two file trees under one base. Gradle must distinguish the paths used by processSources before deciding to skip or restore the task. Execution writes the digest, manifest and project report for the current layout.

## Defect escape and acceptance

[TOOL-193](TOOL-193-fingerprint-source-roots.md) reproduced stale reuse. Earlier named-input checks varied archives and values while the [CLI](../../command-line-tools/build.gradle.kts) independently supplied sourcePaths. Exercise the [plain consumer](../fingerprint-dogfooding.md#moving-a-source-between-roots) at the Gradle task boundary. Seed a/config.txt, move to b/config.txt with identical bytes, and compare incremental and clean cached results against forced uncached B. Require the new digest and both B paths. Restore B in another checkout to guard relocation.

## Execution log

2026-12-21 — Opened from TOOL-193. The observed mismatch concerns standalone tasks without another input distinguishing the paths.

2026-12-21 — TestKit reproduced A's digest and both A paths after the move. The standalone task now declares base-relative paths independently of the CLI's sourcePaths and the plugin's ownership index. Those inputs remain compatible and unchanged.

## Outcome and closeout review

- Component map — A standalone caller supplies file trees and baseDir. [FingerprintTask.sourceEntries](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/FingerprintTask.kt) filters regular files and sorts by invariant base-relative path. Gradle snapshots those paths through internal baseRelativeSourcePaths alongside the existing file inputs. On execution processSources passes the same paths and files to processSourceFile for the existing digest, manifest and project report encoding.
- Test walkthrough — [movingUnchangedSourceBetweenTreesInvalidatesFingerprintButRelocatingCheckoutReusesIt](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/FingerprintSourcePathFunctionalTest.kt) seeds A and moves the single byte unchanged. The incremental outputs must equal forced uncached B, whose hash differs from A and whose reports both name b/config.txt. Clean and relocated builds must also return all three B outputs FROM_CACHE. An absolute path input would fail the relocated restore.
- Testmints, Gradle and design review — Real Gradle snapshots and cache restores require TestKit. The five builds share an isolated cache. The task adds no caller configuration and reads paths at input snapshot time. Relocation evidence covers the standalone task only. Plugin ownership URIs remain checkout-specific.
