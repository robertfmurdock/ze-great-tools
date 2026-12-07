---
load_when: creating, executing, or reviewing work cards
cost: ~300 tokens
brief: versioned cards, delivery slices, evidence, and closeout
---

# Work Card Protocol

**Current version: 3**

Use a card for requested planning, multi-slice work, or handoffs. A small standalone change can declare its design in the conversation. New or substantively revised cards put `**Work card protocol: 3**` below the title.

## Card content

- **Goal**: intended outcome.
- **Flow**: for work that crosses boundaries, show the entry point, what crosses each boundary, and the observable result. Update it when the design changes.
- **Constraints and acceptance evidence**: state the observable outcome each check establishes. Prefer existing tests, task graphs, generated metadata, and CI or release records. Identify gaps and checks requiring maintainer access or external resources early. Keep optional investigations out of the completion criteria unless they resolve a concrete risk.
- **Plan**: for multi-slice work, list remaining slices in order with the next action first. Each slice should be useful and safe to merge and release on its own, with dependent changes together. Name a cross-card prerequisite only when an exact missing capability prevents safe delivery, and state what would unblock it.
- **Execution log**: record meaningful findings, delivered slices, and design or scope changes in order. For a change of direction, record what prompted it and update the affected flow and plan. Link to evidence where useful.

Keep flow, plan, and execution log in that order when present. Scale detail to the work, keep each requirement in one place, and use one card per deliverable outcome. Link shared guidance and omit routine command results, test counts, and details already available in linked evidence.

## Before committing behavior changes

1. Before writing tests, state the slice's intended behavior, owning boundary, and expected failure. Follow [TESTING.md](TESTING.md). After confirming the expected failure, state the smallest implementation and its data flow before editing production code. These updates communicate the plan within the agreed scope.
2. Review the test against Testmints guidance. Fix findings and repeat the review until no actionable test-quality issues remain.
3. Review production design separately, refine the implementation, and run the required validation in [CLAUDE.md](../../CLAUDE.md).
4. Commit tests and implementation together when authorized and once the slice passes validation and review. Follow the [Git workflow](GIT_WORKFLOW.md). If a finding cannot be resolved, record it and leave the production change uncommitted until its disposition is clear.

Passing tests alone does not establish commit readiness. Test-quality review is iterative and happens before commit, not at card closeout.

## Closeout

On resume, inspect existing changes, tests, and evidence and carry forward what remains valid. If paused or blocked, keep the card active with the next action and concrete blocker or relevant uncommitted work.

Review the whole outcome before archiving, including earlier slices and their integration. Reconcile older checklist items against valid delivery evidence, fix in-scope issues, and put distinct follow-up outcomes on separate cards. Replace the remaining plan with a brief outcome and links to any follow-ups. Preserve the execution log, move the card to `agents.d/work_completed/`, and update inbound links.

## Versions

- **3** — Adds boundary flows, ordered delivery slices, proportionate evidence, and whole-card review.
- **2** — Replaces routine checklists and command logs with concise decisions and acceptance evidence. Adds iterative test review and explicit closeout.
- **1** — Earlier checklist and command-log format. Completed cards remain unchanged; interpret them under their original guidance.
