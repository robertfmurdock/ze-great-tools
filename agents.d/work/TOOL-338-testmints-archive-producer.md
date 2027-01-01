# TOOL-338 — Choose a Maven producer layout for TestMints archive releases

**Work card protocol: 8**

## Goal

Give RoB a costed migration choice for publishing the TestMints umbrella, libraries and plugins from one approved archive. Compare consolidating the two Maven builds with supporting coordinated assignments across builds. Preserve the consumer coordinates and generated requests. The current topology is open to change.

## Flow

Start at TestMints cc80370e. Trace the Action processor constraint through copyTemplates, plugin metadata and the umbrella. Compare the settings, catalogs, compiler requirements, reporting, generated versions and archive handoff under each layout. Show how a clean consumer would obtain an advanced processor after a library-only successor.

## Constraints and acceptance evidence

Use [the common migration model](../work_completed/TOOL-277-fingerprint-github-delivery-adapter.md) and the [retained processor case](../work_completed/TOOL-336-retained-processor.md). Include the first trusted archive, existing protected attempts, npm promotion dependency and quota policy. Show caller diffs and ongoing responsibilities, including any public contracts required. A GitHub reader alone cannot assign two producers.

## Plan

1. Compare concrete edits against the same TestMints revision and existing evidence. Identify which checks can run through ordinary verification and which require future owner action.
2. Obtain an independent check of template and BOM consistency. Ask RoB which migration to pursue before changing either project's supported behavior.

## Execution log

- 2027-01-01 — Proposed after TOOL-277 identified one producer per archive and separate assignment mechanisms. No adoption, rehearsal or hosted work approved.
