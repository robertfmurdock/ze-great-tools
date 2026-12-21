# TOOL-190 — Assess Digger tag verification for the January register

**Work card protocol: 7**

## Goal

Give RoB a complete record for deciding the default and separately whether callers need an opt-out. [TOOL-182](../work_completed/TOOL-182-digger-tag-freshness.md) implemented opt-in verification. Preserve current-major omission and explicit false.

Deliver a self-contained tag verification entry in the [January register](../work/TOOL-156-january-major-removals.md#digger-release-tag-verification).

## Flow

A CLI or Gradle caller requests current or all credits with a missing local release tag. Local mode can silently move credit. Verification compares the publisher inventory before reporting. Carry evidence for both paths into [TOOL-156](../work/TOOL-156-january-major-removals.md#digger-release-tag-verification), which owns any release change.

## Constraints and acceptance evidence

Identify the earliest verified distributions for each adapter. Compare omitted, explicit false and required verification with a missing tag, restored tag and unavailable publisher. Record migration flags, observed attribution and connectivity costs, and outstanding evidence. A local consumer can establish behavior while public availability remains unknown. Keep default timing and permanent opt-out as separate owner decisions.

## Outcome and evidence walkthrough

The [January register](../work/TOOL-156-january-major-removals.md#digger-release-tag-verification) now gives release maintainers the migration commands, observed credits, connectivity tradeoff and remaining decisions. The [implementation](TOOL-182-digger-tag-freshness.md#outcome) links back. No release change.

- **Question and sources.** Can callers detect silently shifted credit, and when will verification prevent a report? The first release tag containing ecf7968b was 5.16.0. Installed that npm package and checked both downloaded ZIPs against release checksums. Used the local Gradle plugin implementation classpath in a separate build because the Portal still lists 5.11.1.
- **Measurement.** In an isolated full-history clone, the bare publisher tagged e88b3e09, b6769c59 and 5a8c7d53 as v0, v1 and v2. Started the consumer with v0 and v2 only. Compared current and all JSON, exit status and task failures for every register cell. Fetched only v1, then pointed origin at a nonexistent path. A separate tagless clone traced Git with GIT_TRACE2_EVENT against the public HTTPS origin.
- **Finding and limits.** Required verification caught the merged v2 window and blocked reports during publisher failure. Both local modes returned credits in either case. These adjacent commits shared authors, so story IDs and counts distinguished the releases. The trial establishes neither sustained network costs nor demand for offline use. Public Gradle and major candidate verification remain with TOOL-156.

## Execution log

2026-12-21 — At 08b2cb03 the register calls for implementation links in both directions. It lists Digger’s storyId migration but omits tag freshness. The [rollout correction](../failure-log.md#tool-182) and [attribution assessment](../failure-log.md#tool-181) explain why neither a mandatory check today nor a permanent bypass follows from the staged proposal.

2026-12-21 — Reviewed the register against the consumer results, guide and RoB’s recorded rollout direction. Kept default timing separate from continued false support. Checked incoming and outgoing links at archive. No production, build or test changes.
