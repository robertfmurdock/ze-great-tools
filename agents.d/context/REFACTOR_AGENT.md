---
load_when: final work-card review
brief: review delivery evidence, design, and tests
---

# Final Refactor Review

The implementing agent reviews the full delivery in the main session.

- Identify the commit range and changed files, including uncommitted work. Read each affected file and trace the integration points across slices.
- Check for oversized functions (aim for at most 10 lines), comments that code could express, duplication, unused code, avoidable mutation, and unclear names. Revisit functions changed across multiple slices for accumulated complexity. Apply [documentation checks](DOCUMENTATION.md) where relevant.
- Invoke Testmints for added or changed tests. Check that each scenario has clear phases, exercises the owning boundary, and would fail for a plausible regression.
- Fix actionable findings and run the required Gradle validation. Record the scope, findings, justified exceptions, and validation results in the closeout.

## Delegation

Use one read-only subagent when independent judgment would help resolve a specific consequential question, such as test sensitivity or downstream compatibility. Provide the relevant diff, contract, and existing evidence. Ask for actionable findings with file references and a verification step. Require Testmints for test review. The implementing agent verifies findings and owns validation.

For the next few delegated reviews, record whether a finding changed the patch, elapsed time, and token usage when available.
