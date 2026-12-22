# TOOL-231 — Show how to verify a composite Fingerprint setup

**Work card protocol: 7**

## Goal

Help a release maintainer verify both the digest input and the intended Maven graph with the existing public API. [TOOL-229 evidence](../selective-publication-ideas.md#declarative-adoption) shows each check can pass while the other misses a publication change.

## Flow

Extend the [Java release](../../tools/fingerprint-plugin/README.md#work-through-a-java-release) with an included Java build. Follow the root provider through previous-version comparison, check the inventory independently against the included publish entry point and regenerate at the candidate version. Keep handoff in [TOOL-230](TOOL-230-fingerprint-safe-handoff.md).

## Constraints and acceptance evidence

- Show the current provider as a way to try Maven inclusion before the January 2027 major. Check [TOOL-232](../work_completed/TOOL-232-fingerprint-major-default.md) and the [release register](TOOL-156-january-major-removals.md) when writing. Label examples by supported version and use only available settings. Reuse the [migration examples](../work_completed/TOOL-233-fingerprint-maven-convention.md) if available. The composite walkthrough can ship independently. TOOL-156 owns the final upgrade diff.
- Show permanent edits separately from local resolution. Explain when production selection suffices, how to override it, where to filter names and how target labels relate to actual targets.
- Replay the documented steps in a disposable build. Unchanged inputs match. A selected POM edit changes the digest despite unchanged project diagnostics. Omitting an enabled publication from both inventories still matches but fails the dry-run audit. Restore coverage, verify counts and check both candidate headers.
- Explain when to re-audit or replace a baseline and why custom producers need an inventory identity check. Preserve aggregate-only behavior. No publication, client edits or API changes.

## Plan

1. Adapt the [minimal composite diff](../selective-publication-ideas.md#minimum-customer-edits) to the existing Java example and verify the commands.

## Execution log

- 2026-12-21 — Proposed after [TOOL-229](../work_completed/TOOL-229-fingerprint-declarative-adoption.md). Documentation approval remains open.
- 2026-12-21 — RoB confirmed current-major incubation. Proceed with the existing provider.
