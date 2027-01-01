# TOOL-338 — Choose a Maven producer layout for TestMints archive releases

**Work card protocol: 8**

## Goal

Give RoB a costed choice for publishing a coherent TestMints inventory. Preserve consumer coordinates, generated requests and recovery. Compare consolidation and coordinated builds first for a new caller, then for migration. Prefer a design that prevents inconsistent releases even when it requires changing the current layout.

## Flow

Trace the original cc80370e case through the [deployed plan](https://github.com/robertfmurdock/testmints/blob/2b0539e2/build.gradle.kts#L94-L119). From that same deployed revision, sketch both caller diffs through settings, catalogs, compiler requirements, reporting, copyTemplates, plugin metadata, BOM and archive approval. Show a clean consumer obtaining an advanced processor after a library-only successor.

## Constraints and acceptance evidence

Use [the common migration model](../work_completed/TOOL-277-fingerprint-github-delivery-adapter.md) and the [retained processor case](../work_completed/TOOL-336-retained-processor.md). Include the first trusted archive, existing protected attempts, npm promotion dependency and quota policy. Show caller diffs and ongoing responsibilities, including any public contracts required. A GitHub reader alone cannot assign two producers.

### Tools dogfooding

Use [Tools’ root build](../../build.gradle.kts) as a second caller. Trace archivePublication through planPublication with existing local evidence. For each proposed layout, show the equivalent public call, which custom wiring disappears and which decisions remain. Label hypothetical calls and identify what Tools cannot exercise, especially cross-build generated requests. Use TestMints evidence for those gaps. Show where an ordinary edit could silently split a plan and how the design prevents it. Record the comparison before recommending adoption. This investigation authorizes no migration.

## Plan

1. Reconstruct the [mixed release](https://github.com/robertfmurdock/ze-great-tools/issues/439) and all-retained successor. Compare the shortest correct setup for each layout. Try omitting a producer, splitting the graph and using a stale generated version. Show which mistakes are impossible, which stop before tagging with actionable guidance and which can escape. Count recurring caller decisions separately from migration edits.
2. Recommend a layout and explain whether the answer changes once migration is complete. Identify the invariant behind each proposed restriction. Separate [archive recovery](TOOL-342-release-archives.md) from [GitHub evidence](TOOL-343-github-evidence.md).
3. Obtain an independent check of template and BOM consistency. Ask RoB which migration to pursue before changing either project’s supported behavior.

## Execution log

- 2027-01-01 — Proposed after TOOL-277 identified one producer per archive and separate assignment mechanisms. No adoption, rehearsal or hosted work approved.

- 2027-01-01 — RoB emphasized ease of correct use and preventing costly mistakes. The deployed plan proves feasibility. Neither its topology nor the single-producer API sets the preferred design.
