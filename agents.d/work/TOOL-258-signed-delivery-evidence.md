# TOOL-258 — Verify signed selective delivery against trusted keys

**Work card protocol: 7**

## Goal

Proposed opt-in for release owners under [TOOL-156](TOOL-156-january-major-removals.md#compatible-additions). Detect missing or invalid publication signatures without a separate manual audit. Preserve unsigned callers and ordinary publication. Pending RoB's [workflow decision](TOOL-255-signed-selective-release.md).

## Flow

1. The owner identifies trusted public keys independently of the repositories. Derive required detached signatures from selected payload roles, including descriptors and markers. Keep signing time out of selection.
2. Verify actual staging and destination pairs at uniform capture, previous delivery validation and approved delivery, including retained files and skipped uploads. Bind the verified evidence to the release and signer policy. Never promote unsigned evidence implicitly.
3. Report the destination, coordinate and file on failure. Withhold successful proof and draft publication. Document onboarding, historical keys, and how to resume after restoring trusted material.

## Constraints and acceptance evidence

[Signed rehearsal](../selective-publication-ideas.md#signed-selective-release) exposed a gap because the delivery inventory omitted signatures. Extend the local root scenario with a signed marker and implementation. Remove a retained destination JAR signature, then substitute its POM signature and separately a signature from an untrusted key over the correct JAR. Each must prevent acceptance even when every payload hash matches. Valid signatures must permit unchanged replay with no uploads. Verify unsigned compatibility.

## Plan

1. Confirm policy with RoB before implementation. Extend existing delivery verification and show the owner how to use it with ordinary Gradle signing.

## Execution log

- 2026-12-22 — Proposed from TOOL-255. Hosted visibility remains separate.
