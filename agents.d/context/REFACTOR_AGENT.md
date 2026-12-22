---
load_when: repetitive edits or final work-card review
brief: whole-change review of delivery evidence, design, and tests
---

# Whole-Change Refactor Review

Before repeating a mechanical edit, pause. Could an existing module, compiler, framework or build rule handle it once?

Before archiving, review the diff from the card's first commit to `HEAD`, including uncommitted work, in the main session.

Start the test review from the final suite's test names. Repeat the [test review procedure](TESTING.md#test-review) across slices with TestMints, including scenarios affected by shared fixture changes. Check whether the tests still explain their purpose without the card or the author's explanation. A passing suite or earlier slice review cannot establish readability.

- Read each affected file and trace integration points across slices.
- For substantial changes, name the simplest credible alternative. Verify what it would lose before rejecting it. When adopting a simplification, ask what the broader implementation protected incidentally. That makes a useful independent review question. In [TestMints](../fingerprint-dogfooding.md#release-a-mixed-composite), waiting for a whole build had also protected against a failed transitive upload.
- Trace [decisions](PLAYBOOK_CODE_STYLE.md#decisions-and-types) from raw input to effect. Who owns each rule? Can the result express a rejected combination? Check [adapter responsibilities](TOOL_DESIGN.md#feature-parity-across-adapters).
- Rerun applicable reviews on the whole diff: `gradle-best-practices` for build logic, [code style](PLAYBOOK_CODE_STYLE.md) and the harness's simplification and correctness reviews for production code, [documentation checks](DOCUMENTATION.md) for user-facing docs.
- Scan across slices for repeated decisions, inconsistent names, overlapping or misplaced tests, and obsolete abstractions, scaffolding, wiring or tooling.
- Fix in-scope findings through normal slice validation; give distinct outcomes their own cards. Record which reviews ran, what they changed (finding nothing is valid), justified exceptions, and gaps.

Keep it proportionate. Don't manufacture refactors.

## After a review fix

When a finding changes the patch, reopen the affected reviews before committing or archiving. Read the final diff in context, including changes made after an independent review.

- Trace the revised path through its callers. Check whether the fix duplicated a decision or changed who owns it.
- Ask what can now fail because of the fix itself. For each credible regression, identify the input that exposes it and the assertion that would fail. For example, a paging fix needs a case that crosses a page boundary.
- Repeat the [test review](TESTING.md#test-review) for affected scenarios, including unchanged tests relied on as evidence. Read each test before its helpers to check that the decisive setup, action and expected outcome are visible.

Repeat after further fixes until the final patch has passed the affected reviews and validation.

## Delegation

Use one read-only subagent when independent judgment would help resolve a specific consequential question, such as test sensitivity or downstream compatibility. Provide the relevant diff, contract, and existing evidence. Ask for actionable findings with file references and a verification step. Require Testmints for test review. The implementing agent verifies findings and owns validation.

For the next few delegated reviews, record whether a finding changed the patch, elapsed time, and token usage when available.
