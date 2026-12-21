# TOOL-193 — Assess cached fingerprints across source roots

**Work card protocol: 7**

## Goal

Can a standalone caller of the [TOOL-188](../work_completed/TOOL-188-named-fingerprint-inputs.md) API trust a cached match after a source moves between roots? Establish whether the shared task needs to own additional path inputs. Leave API changes with RoB.

Add the source move and relocation comparison to the [Fingerprint dogfooding log](../fingerprint-dogfooding.md) so build authors can assess their own cache keys.

## Flow

A consumer supplies two file trees with a common base directory. [FingerprintTask](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/FingerprintTask.kt) declares relative source inputs and an internal base directory. Its digest and manifest use paths relative to that base. The [CLI build](../../command-line-tools/build.gradle.kts) separately declares sourcePaths. Compare the standalone result with this control.

## Constraints and acceptance evidence

In an isolated consumer move unchanged bytes from a/config.txt to b/config.txt with a and b as separate tree roots. Hold named inputs constant. Compare incremental execution and a clean cache restore with a forced uncached run for each state. Record task outcomes, digest and manifest paths. Relocating the whole checkout should preserve identity. Check whether ownership inputs already distinguish the cases in plugin-managed tasks.

## Plan

1. Extend the standalone consumer exercise with the move and relocation control.
2. Identify affected callers if results diverge, or document which input prevents stale reuse.
3. Check that a build author can recreate both layouts, compare each cached result with its uncached counterpart and identify which findings apply to their wiring. If stale reuse is confirmed, open a correction card with the failing case.

## Execution log

2026-12-21 — The archive and scalar probes in TOOL-188 did not establish source-root sensitivity. The CLI’s extra path declaration is evidence of a difference in wiring. A false match like [TOOL-160](../failure-log.md#tool-160) remains a hypothesis here.
