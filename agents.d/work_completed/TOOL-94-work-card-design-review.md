# TOOL-94 — Review the work card tooling's next capabilities

**Work card protocol: 5**

## Goal

Review the combined caller experience of five proposed work card capabilities: [next ID](../work/TOOL-95-work-card-next-id.md), [incoming references](../work/TOOL-96-work-card-incoming-references.md), [field filtering](../work/TOOL-97-work-card-field-filter.md), [section reads](../work/TOOL-98-work-card-section.md), and [repository example](../work/TOOL-99-work-card-example.md). Produce coherent design guidance and concrete findings without making this review a prerequisite for those cards or requiring them to ship together.

## Flow

1. Review the existing CLI, Gradle plugin, shared core, configuration, and the five cards alongside any features already delivered.
2. Walk representative caller journeys across workspace and card selection, field and section selection, reference scope, output, errors, and repository-owned configuration. Examine whether naming, behavior, and abstractions fit together across both adapters.
3. Record actionable decisions and tradeoffs in the owning guidance or affected cards, including how an example represents a repository's process without imposing it on others. Identify a dependency only if a specific missing capability blocks safe delivery and state what unblocks it.

## Constraints and acceptance evidence

- Assess each feature against current behavior and the [tool design guidance](../context/TOOL_DESIGN.md), including configurable practices, minimal structure, and parity across adapters. Use concrete caller examples and identify unresolved choices rather than assuming an implementation.
- Show how the five cards can be played in any order and reuse already landed work. Any exception must name the actual blocker and observable unblocking condition; the design review itself is not a blanket prerequisite.
- Link the evidence and decisions that support the review. This is an investigation; follow the investigation closeout stages in the [work card protocol](../context/WORK_CHECKLIST.md#closeout-review).

## Outcome and closeout review

- **Question → evidence:** How can the five capabilities compose without prescribing a repository process? [Core lookup and references](../../tools/work-cards-core/src/main/kotlin/com/zegreatrob/tools/workcards/FindWorkCard.kt), [listing and field extraction](../../tools/work-cards-core/src/main/kotlin/com/zegreatrob/tools/workcards/ListWorkCards.kt), [CLI settings](../../command-line-tools/work-cards-cli/src/main/kotlin/com/zegreatrob/tools/workcards/cli/SettingsFileSource.kt), and [plugin wiring](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/WorkCardsPlugin.kt) establish the current boundaries. The [plugin README](../../tools/work-cards-plugin/README.md) documents the supported syntax and configuration. The review inspected current source and cards, not unpublished future behavior.
- **Measurement → finding:** Walked a caller selecting a workspace, requesting a card or listing, narrowing the result, and using paths to update references. CLI workspace is flag-only and selects `.work-cards`; Gradle uses the applying project's directory and extension. Lookup searches both locations case-insensitively and reports ambiguity; listing defaults to active, requires selected directories, and extracts configured fields before rendering Markdown. Explain numbers the complete card and reports a limited class of outgoing links. These are different operations, so their outputs and failure cases should remain explicit rather than forcing one abstraction.
- **Decisions → follow-ups:** [TOOL-95](../work/TOOL-95-work-card-next-id.md) handles prefix and complete-scan semantics; [TOOL-96](../work/TOOL-96-work-card-incoming-references.md) owns scope and move safety; [TOOL-97](../work/TOOL-97-work-card-field-filter.md) owns missing versus displayed values; [TOOL-98](../work/TOOL-98-work-card-section.md) owns section boundaries and source locations; [TOOL-99](../work/TOOL-99-work-card-example.md) compares repository-owned examples and configuration. Each card records concrete options and remaining choices. For example, a caller can list `all` with an `estimate` filter, read a selected card's `Flow`, then find incoming references before moving it; none of those operations requires another to exist. A next-ID suggestion and a repository example likewise stand alone. Use shared code already delivered, but no missing feature blocks safe delivery of another.
- **Component map and evidence limits:** Core owns selection, extraction and validation; CLI maps flags and workspace settings, while Gradle maps task options and project extension to core. Output is currently rendered by core for both adapters. Each future card owns its own shared and adapter-level acceptance evidence; this investigation did not execute hypothetical interfaces or establish a universal Markdown parser. Existing outgoing-link parsing cannot certify a complete move audit. No production or test files changed.
- **Whole-change review:** Re-read the affected cards and their cross-feature choices against the current implementation and tool design guidance. The findings belong to their feature cards rather than a new universal convention; no additional dependency or follow-up was warranted. Documentation-only work does not require the full Gradle behavior check. Local links were checked separately.

## Execution log

- 2026-12-11: Split the original five-feature card into independent feature cards and this design review at the maintainer's request. The objective is to surface coherence issues while allowing work to proceed in any order; a dependency needs a concrete reason.
- 2026-12-11: Reviewed caller journeys and current core, CLI, and plugin boundaries. Recorded feature-specific tradeoffs and unresolved choices on the five cards; none requires another card first.
