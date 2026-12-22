# TOOL-247 — Plan from a verified GitHub release baseline

**Work card protocol: 7**

## Goal

Let a release owner select GitHub releases as the baseline source without downloading per-build files or assuming every tagged version reached its destination.

Design for v6. Incubate as a compatible opt-in under [TOOL-156](TOOL-156-january-major-removals.md#compatible-additions). No change to ordinary publication defaults.

## Flow

1. Today [compareRelease](../../tools/fingerprint-plugin/README.md#compare-a-release) retrieves comparison assets. Reuse its transfer safeguards to retrieve the previous release record for the trusted tag supplied by the release policy.
2. Check retained coordinates against the configured destination evidence, including the original version when retained across tags. A paused or incomplete delivery cannot establish a new delivered version.
3. Give `planSelectivePublication` verified inputs or stop with the affected destination and coordinate. Keep first-release bootstrap explicit.

## Constraints and acceptance evidence

- Simulate authenticated gh locally with a complete release, a draft or paused successor and a failed transfer. Only verified inputs may drive retention. Never silently bootstrap on unavailable history.
- Withhold a retained JAR, substitute different bytes and omit a required destination separately. Reject each before staging. Check delivered bytes against delivery evidence at their actual versions.
- Reuse the [release gates](../selective-publication-ideas.md#keep-the-release-gates). No live account, registry writes or search across arbitrary older tags.

## Plan

1. Deliver destination verification for a locally supplied record and file-backed destination using existing evidence where available. Specify the proof a destination must supply.
2. Wire GitHub retrieval into the supported baseline choice. Use the [portable release record](../work_completed/TOOL-243-selective-release-record.md) as the downloaded asset. Document recovery when a tag lacks verified evidence.

## Execution log

- 2026-12-22 — RoB requested delivery cards for the [root release workflow](TOOL-249-selective-release-workflow.md). Use small permanent examples for known behavior before experiments. The full TestMints rehearsal belongs to TOOL-249.
