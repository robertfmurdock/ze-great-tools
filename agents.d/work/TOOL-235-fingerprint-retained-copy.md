# TOOL-235 — Rehearse a retained Fingerprint baseline on the current major

**Work card protocol: 7**

## Goal

Give best-effort release owners a worked, verified way to reuse the winning candidate through the existing 5.x directory reader. Measure whether [independent retention](../selective-publication-ideas.md#best-effort-after-release) is practical before the maintainer considers workflow adoption. [Same-tag replacements](../selective-publication-ideas.md#partial-replacement) can otherwise force a snapshot for the wrong checkout.

## Flow

Generate the four selected files with assemble/check. Preserve them outside build, associate only the winning attempt with a published release, retry attachment from its copy and restore that copy for compareRelease at the previous tag. Leave calculation required and upload tolerant.

## Constraints and acceptance evidence

- Use disposable consumers, a released current-major plugin and a local stand-in for protected storage and publication results. No credentials, client edits, live uploads or permanent helper. Separate caller-supplied trust from observed behavior.
- Show generation failure still blocks release, capture failure cannot feed a partial set or block release, later builds cannot overwrite the copy and a failed upload leaves release success intact. Preserve snapshot attempt behavior.
- Replay A and B at one tag including a successful no-op rerun, missing or corrupted archive and wrong release identity. Only verified B may enable export. Check changed POM attribution, retry bytes and public completeness separately.
- Count actual customer lines, invocations, retained bytes and manual steps including storage and lookup. Identify which real release evidence could select the winner. If unavailable, demonstrate the false fallback and document the gap.

## Plan

1. Start with the [two Java candidates](../selective-publication-ideas.md#partial-replacement) and capture diff. Exercise restoration in a fresh workspace and document the smallest reproducible current-major example and limits in the design notes. No default switch or cleanup requested for [TOOL-156](TOOL-156-january-major-removals.md).

## Execution log

- 2026-12-21 — [TOOL-230](../work_completed/TOOL-230-fingerprint-safe-handoff.md) identified a storage and release identity cost outside the attachment trial.
