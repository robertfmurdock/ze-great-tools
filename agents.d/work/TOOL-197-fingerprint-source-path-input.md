# TOOL-197 — Invalidate standalone fingerprints on source root moves

**Work card protocol: 7**

## Goal

Let standalone [FingerprintTask](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/FingerprintTask.kt) callers trust incremental and restored outputs when unchanged files move between source trees. Preserve digest encoding and relocation. RoB owns any public API decision.

## Flow

A caller registers two file trees under one base. Gradle must distinguish the paths used by processSources before deciding to skip or restore the task. Execution writes the digest, manifest and project report for the current layout.

## Defect escape and acceptance

[TOOL-193](../work_completed/TOOL-193-fingerprint-source-roots.md) reproduced stale reuse. Earlier named-input checks varied archives and values while the [CLI](../../command-line-tools/build.gradle.kts) independently supplied sourcePaths. Exercise the [plain consumer](../fingerprint-dogfooding.md#moving-a-source-between-roots) at the Gradle task boundary. Seed a/config.txt, move to b/config.txt with identical bytes, and compare incremental and clean cached results against forced uncached B. Require the new digest and both B paths. Restore B in another checkout to guard relocation.

## Plan

1. Reproduce the failure in a focused Gradle regression test without caller-supplied path inputs.
2. Align task inputs with the base-relative paths used by the digest. Check CLI and plugin-owned inputs for compatibility and avoid requiring caller changes.

## Execution log

2026-12-21 — Opened from TOOL-193. The observed mismatch concerns standalone tasks without another input distinguishing the paths.
