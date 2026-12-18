---
load_when: repetitive edits or final work-card review
brief: whole-change review of delivery evidence, design, and tests
---

# Whole-Change Refactor Review

Before repeating a mechanical edit, pause. Could an existing module, compiler, framework or build rule handle it once?

Before archiving, review the diff from the card's first commit to `HEAD`, including uncommitted work, in the main session.

- Read each affected file and trace integration points across slices.
- For substantial changes, name the simplest credible alternative. Verify what it would lose before rejecting it.
- Trace [decisions](PLAYBOOK_CODE_STYLE.md#decisions-and-types) from raw input to effect. Who owns each rule? Can the result express a rejected combination? Check [adapter responsibilities](TOOL_DESIGN.md#feature-parity-across-adapters).
- Rerun applicable reviews on the whole diff: Testmints for tests, `gradle-best-practices` for build logic, [code style](PLAYBOOK_CODE_STYLE.md) and the harness's simplification and correctness reviews for production code, [documentation checks](DOCUMENTATION.md) for user-facing docs.
- Scan across slices for repeated decisions, inconsistent names, overlapping or misplaced tests, and obsolete abstractions, scaffolding, wiring or tooling.
- Fix in-scope findings through normal slice validation; give distinct outcomes their own cards. Record which reviews ran, what they changed (finding nothing is valid), justified exceptions, and gaps.

Keep it proportionate; don't manufacture refactors.

## Delegation

Use one read-only subagent when independent judgment would help resolve a specific consequential question, such as test sensitivity or downstream compatibility. Provide the relevant diff, contract, and existing evidence. Ask for actionable findings with file references and a verification step. Require Testmints for test review. The implementing agent verifies findings and owns validation.

For the next few delegated reviews, record whether a finding changed the patch, elapsed time, and token usage when available.
