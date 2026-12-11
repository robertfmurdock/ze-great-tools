# TOOL-94 — Review the work card tooling's next capabilities

**Work card protocol: 5**

## Goal

Review the combined caller experience of five proposed work card capabilities: [next ID](TOOL-95-work-card-next-id.md), [incoming references](TOOL-96-work-card-incoming-references.md), [field filtering](TOOL-97-work-card-field-filter.md), [section reads](TOOL-98-work-card-section.md), and [repository example](TOOL-99-work-card-example.md). Produce coherent design guidance and concrete findings without making this review a prerequisite for those cards or requiring them to ship together.

## Flow

1. Review the existing CLI, Gradle plugin, shared core, configuration, and the five cards alongside any features already delivered.
2. Walk representative caller journeys across workspace and card selection, field and section selection, reference scope, output, errors, and repository-owned configuration. Examine whether naming, behavior, and abstractions fit together across both adapters.
3. Record actionable decisions and tradeoffs in the owning guidance or affected cards, including how an example represents a repository's process without imposing it on others. Identify a dependency only if a specific missing capability blocks safe delivery and state what unblocks it.

## Constraints and acceptance evidence

- Assess each feature against current behavior and the [tool design guidance](../context/TOOL_DESIGN.md), including configurable practices, minimal structure, and parity across adapters. Use concrete caller examples and identify unresolved choices rather than assuming an implementation.
- Show how the five cards can be played in any order and reuse already landed work. Any exception must name the actual blocker and observable unblocking condition; the design review itself is not a blanket prerequisite.
- Link the evidence and decisions that support the review. This is an investigation; follow the investigation closeout stages in the [work card protocol](../context/WORK_CHECKLIST.md#closeout-review).

## Plan

1. Current owner: the agent picking up this card. Survey the current tooling and feature cards, including changes since this card was written.
2. Walk the caller journeys, record findings and necessary decisions in their owning locations, and close out the review with any remaining gaps.

## Execution log

- 2026-12-11: Split the original five-feature card into independent feature cards and this design review at the maintainer's request. The objective is to surface coherence issues while allowing work to proceed in any order; a dependency needs a concrete reason.
