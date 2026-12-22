# TOOL-226 — Investigate partial replacement of release fingerprints

**Work card protocol: 7**

## Goal

Can a maintainer trust the next comparison after a best-effort upload fails partway through a retry? Add evidence to the [release cycle review](../selective-publication-ideas.md#release-cycle-review) so the maintainer can decide whether retry guidance or a stronger handoff is worthwhile.

## Flow

1. Start with the [Jsmints four-file upload](../selective-publication-ideas.md#candidate-attachment-rehearsal). Generate two distinct candidates at one tag and target selection. Record which candidate represents the released files.
2. Model complete, absent and mixed sets in separate local directories. Include a surviving old digest, a new digest with old reports and missing diagnostics. Run [compareRelease](../../tools/fingerprint-plugin/README.md#compare-a-release) against both checkouts with fresh export files.
3. Trace the override and diagnostic accuracy against the intended release. Compare the current policy with one caller-side alternative preserving best-effort delivery.

## Constraints and acceptance evidence

- Separate observed reader behavior from assumptions about which remote states are reachable. Distinguish a repeat of identical bytes from a replacement with different bytes. A stale explanation and a wrong version override have different consequences.
- Reuse the existing sample and provider evidence. No live uploads, credentials, client edits, publishing or permanent prototypes. Show the added caller work and compatibility impact. Adoption remains open.

## Plan

1. Reuse the [candidate readback](../selective-publication-ideas.md#candidate-handoff-evidence) at fixed version with a POM-only change. Compare digest and report provenance in each state.
2. Record the smallest mitigation justified by the evidence, including keeping the existing interface and policy.

## Execution log

- 2026-12-21 — The attachment trial simulated upload exit status. It did not establish what a subsequent reader could infer about a partially replaced release.
