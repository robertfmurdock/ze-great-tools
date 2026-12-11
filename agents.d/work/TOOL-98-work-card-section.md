# TOOL-98 — Read a work card section

**Work card protocol: 5**

## Goal

Let a caller read a named section of a work card with enough location context for a walkthrough or handoff, without requiring a full-card report.

## Flow

1. A caller selects a card and section through the core, CLI, or Gradle plugin. Today `explain` prints the whole numbered card and its outgoing local links.
2. Shared behavior selects and reports the requested section, including useful source location; both adapters expose the result. Existing full-card explain remains available.

## Constraints and acceptance evidence

- Define heading matching, nested content, missing and repeated headings, and the relationship to numbered lines and links. Exercise representative and failure cases. The [dogfooding log](../work-cards-dogfooding.md#reading-a-card) records the motivation.
- Demonstrate equivalent caller behavior and consequential failures through shared tests and both adapters. Document the interfaces and run the repository check. Apply [tool design](../context/TOOL_DESIGN.md).
- This card can proceed independently of the [cross-feature design review](../work_completed/TOOL-94-work-card-design-review.md) and other feature cards. Use decisions or code already landed when playing it.

Design review: Build on existing card lookup and preserve original 1-based line numbers and workspace-relative path. Specify heading levels, nesting, case, repeated names and whether outgoing references are limited to selected lines; report missing or ambiguous selections clearly. Field extraction currently uses a literal `## ` heading and stops at the next one; a general section reader need not silently inherit those narrower rules.

## Plan

1. Current owner: the agent picking up this card. Define selection and output, then implement and verify independently useful section reads through core and both adapters.

## Execution log

- 2026-12-11: Split from TOOL-94 to make section reads independently deliverable.
