# TOOL-96 — Find incoming work card references

**Work card protocol: 5**

## Goal

Let a caller find references to a work card, with source locations that support investigation and updating links when the card moves. Report references without assigning dependency semantics to them.

## Flow

1. A caller selects a card and workspace through the core, CLI, or Gradle plugin. Current `explain` reports outgoing local links from the selected card.
2. Shared behavior searches the defined scope for incoming links and reports each source and location; both adapters expose the result. Include active and archived cards in the search.

## Constraints and acceptance evidence

- Decide and document the search scope beyond cards, handling of relative links and anchors, missing or ambiguous cards, and how a caller finds links to update around an archive or reopen move. Exercise representative cases and empty results; make scope limits visible.
- Demonstrate equivalent caller behavior and consequential failures through shared tests and both adapters. Document the interfaces and run the repository check. Apply [tool design](../context/TOOL_DESIGN.md); preserve existing explain behavior.
- This card can proceed independently of the [cross-feature design review](TOOL-94-work-card-design-review.md) and other feature cards. Use decisions or code already landed when playing it.

## Plan

1. Current owner: the agent picking up this card. Define the search scope and move workflow, then implement and verify the independently useful report through core and both adapters.

## Execution log

- 2026-12-11: Split from TOOL-94 to make incoming-reference discovery independently deliverable.
