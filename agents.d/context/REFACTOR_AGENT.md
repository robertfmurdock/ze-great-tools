---
load_when: final work-card review
brief: whole-change review of delivery evidence, design, and tests
---

# Whole-Change Refactor Review

Slice reviews see only their slice. Before archiving, the implementing agent reviews the diff from the card's first commit to `HEAD`, including uncommitted work, in the main session.

- Read each affected file and trace integration points across slices.
- For [decisions](PLAYBOOK_CODE_STYLE.md#decisions-and-types) that cross boundaries, trace a caller from raw input to effect. Where is the rule named? Can the result still express a rejected combination? Do downstream callers repeat the decision? Check [adapter responsibilities](TOOL_DESIGN.md#feature-parity-across-adapters) along that path.
- Rerun applicable reviews on the whole diff: Testmints for tests, `gradle-best-practices` for build logic, [code style](PLAYBOOK_CODE_STYLE.md) and the harness's simplification and correctness reviews for production code, [documentation checks](DOCUMENTATION.md) for user-facing docs.
- Look for what only the whole change shows: abstractions a later slice made unnecessary, names that drifted between slices, overlapping tests or tests at the wrong boundary, leftover scaffolding or wiring, and tooling whose last use was removed.
- Fix in-scope findings through normal slice validation; give distinct outcomes their own cards. Record which reviews ran, what they changed (finding nothing is valid), justified exceptions, and gaps.

Keep it proportionate; don't manufacture refactors.

## Delegation

Use one read-only subagent when independent judgment would help resolve a specific consequential question, such as test sensitivity or downstream compatibility. Provide the relevant diff, contract, and existing evidence. Ask for actionable findings with file references and a verification step. Require Testmints for test review. The implementing agent verifies findings and owns validation.

For the next few delegated reviews, record whether a finding changed the patch, elapsed time, and token usage when available.
