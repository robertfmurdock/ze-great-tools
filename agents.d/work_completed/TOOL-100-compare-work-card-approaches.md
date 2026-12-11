# TOOL-100 — Compare approaches to agent work and clarify work cards

**Work card protocol: 5**

## Goal

Record the maintainer and agent's retrospective investigation into related approaches to agent-assisted work, clarify this repository's process and reusable tooling, and capture independently deliverable follow-ups. This card was created after the conversation and documentation changes.

## Flow

1. **Question:** How do Todd Hurley's and Kevin Smith's approaches to agent work compare with this repository's work cards, and could a team use them together?
2. **Evidence:** Compare Todd's [flow-toolkit description](https://thurley.dev/blog/spec-driven-development-tooling-flow-toolkit/) with this repository's [work card process](../context/WORK_CHECKLIST.md), [tool design guidance](../context/TOOL_DESIGN.md), and [plugin README](../../tools/work-cards-plugin/README.md). The linked flow-toolkit GitHub repository returned 404 during the investigation, so the comparison is based on Todd's description, not source inspection. The maintainer confirmed the LiminalArc Kevin Smith; no attributable public AI work-tracking system was found.
3. **Finding:** Todd describes an agent workflow with specification checks and explicit scope decisions; this repository's process emphasizes evolving plans, delivery evidence, and a record of consequential reasoning. These are interpretations of documented systems, not claims that their creators hold fixed or opposing beliefs. Separate overlapping specifications and cards could duplicate intent and status; actual integration compatibility was not tested.
4. **Decision:** Clarify the reusable tooling's configurable, process-neutral role separately from this repository's process, and prefer independently playable work cards. Capture an integration review and five potential capabilities as separate follow-ups, without imposing dependencies between them.

## Constraints and acceptance evidence

- The work card process describes the repository's own lifecycle and guidance; tool design and the plugin README explain that other repositories own their practices. These documentation changes do not change tooling behavior.
- [TOOL-94](../work/TOOL-94-work-card-design-review.md) reviews coherence across [TOOL-95](../work/TOOL-95-work-card-next-id.md), [TOOL-96](../work/TOOL-96-work-card-incoming-references.md), [TOOL-97](../work/TOOL-97-work-card-field-filter.md), [TOOL-98](../work/TOOL-98-work-card-section.md), and [TOOL-99](../work/TOOL-99-work-card-example.md). Each feature card can proceed independently; the review is not a blanket prerequisite.
- `listWorkCards` found the follow-up cards. `explainWorkCard` was used on the original TOOL-94 before it was split; the [dogfooding log](../work-cards-dogfooding.md) records use and friction. Link checking verifies local paths and anchors, not claims about the unavailable systems.

## Outcome and closeout review

- **Evidence walkthrough:** The external description supports the comparison of stated workflow features; the repository protocol and tool documentation establish this repository's current intent and exposed capabilities. Inspection of current field, listing, and link behavior corrected early suggestions that included already-implemented features. The external source does not establish flow-toolkit's current implementation or Kevin's approach.
- **Component map:** [Work card protocol](../context/WORK_CHECKLIST.md) owns the repository process and independence preference; [tool design](../context/TOOL_DESIGN.md) guides portable tooling; the [plugin README](../../tools/work-cards-plugin/README.md) explains that distinction to users. The six active follow-up cards own future investigation and implementation, not this retrospective.
- **Review and validation:** Reviewed the whole documentation and card change for scope, consistency, links, and the independence of follow-ups. IDEA formatting and inspection were run for the plugin README; its remaining inspection warnings concern an existing fenced example path. Markdown link checking covers tracked and staged files. The Gradle behavior check was not required for this documentation-only change; no software behavior was modified.

## Execution log

- 2026-12-11: Compared the approaches and corrected the initial framing: work is a search, and a change in position should retain enough reasoning to reconstruct why. The maintainer distinguished a creator's views from the behavior of a system and emphasized that yielding is acceptable when the rationale remains recoverable.
- 2026-12-11: Clarified repository process versus configurable tooling. The first feature proposal included existing capabilities; inspecting current documentation and core narrowed the proposals to actual gaps.
- 2026-12-11: Initially captured five capabilities together. The maintainer requested independent cards and a coherence review, with a bias against dependencies; updated process guidance and split the follow-ups accordingly. This retrospective was created at the maintainer's request after the analysis.
