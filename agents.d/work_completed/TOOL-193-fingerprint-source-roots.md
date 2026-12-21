# TOOL-193 — Assess cached fingerprints across source roots

**Work card protocol: 7**

## Goal

Can a standalone caller of the [TOOL-188](../work_completed/TOOL-188-named-fingerprint-inputs.md) API trust a cached match after a source moves between roots? Establish whether the shared task needs to own additional path inputs. Leave API changes with RoB.

Add the source move and relocation comparison to the [Fingerprint dogfooding log](../fingerprint-dogfooding.md) so build authors can assess their own cache keys.

## Flow

A consumer supplies two file trees with a common base directory. [FingerprintTask](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/FingerprintTask.kt) declares relative source inputs and an internal base directory. Its digest and manifest use paths relative to that base. The [CLI build](../../command-line-tools/build.gradle.kts) separately declares sourcePaths. Compare the standalone result with this control.

## Constraints and acceptance evidence

In an isolated consumer move unchanged bytes from a/config.txt to b/config.txt with a and b as separate tree roots. Hold named inputs constant. Compare incremental execution and a clean cache restore with a forced uncached run for each state. Record task outcomes, digest and manifest paths. Relocating the whole checkout should preserve identity. Check whether ownership inputs already distinguish the cases in plugin-managed tasks.

## Outcome and closeout review

The [reproduction and results](../fingerprint-dogfooding.md#moving-a-source-between-roots) show that standalone callers need the base-relative paths represented in the task key. [TOOL-197](../work/TOOL-197-fingerprint-source-path-input.md) tracks correction. RoB retains API decisions.

- **Component map.** To assess cached matches, traced the two tree roots through FingerprintTask.sources to processSources. Gradle sees the same relative name while the digest reads a different path. Compared the CLI declaration with [plugin ownership](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/FingerprintPlugin.kt). Local indexEntries and selected project indexes include source URIs. This last check was source inspection.
- **Evidence walkthrough.** Reviewed the recorded consumer against the scratch build at `124f228f`. Both tasks matched forced A. After the move, plain skipped and restored A while paths and forced runs produced B. Independently seeded A and B each restored correctly after relocation. The log includes both build files, run order and output identities. No production or suite changes.

## Execution log

2026-12-21 — The archive and scalar probes in TOOL-188 did not establish source-root sensitivity. The CLI’s extra path declaration is evidence of a difference in wiring. A false match like [TOOL-160](../failure-log.md#tool-160) remains a hypothesis here.

2026-12-21 — Confirmed stale incremental and cached outputs in Gradle 9.9.4. Isolated the CLI path input in the same consumer and recorded the relocation control separately.
