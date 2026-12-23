---
load_when: considering a subagent, briefing or checking one, or integrating its work
cost: ~900 tokens
brief: when delegation pays, the brief, two stops, independent review, integration
---

# Working with Subagents

## Should this be delegated?

Your call. Weigh what it buys against what it costs. A subagent starts without the conversation, reads the code again, and hands back a summary you still have to check.

It tends to pay off when:

- **Fresh eyes matter.** The author can't review their own assumptions.
- **The work is separate and well defined.** It has its own outcome and won't collide with what you're editing.
- **Finding the answer means reading far more than the answer.**

It tends not to when the work takes a few steps, when you'd read the result line by line anyway, or while the design is still moving.

Settle shared decisions before running several at once. Four agents given [TOOL-291](../work_completed/TOOL-291-warnings-as-errors.md) without a common design each solved it differently, and the work had to be redone to match.

## The brief

Write it for a capable colleague who missed the conversation.

- The outcome and who needs it. Point to the card for detail.
- What RoB has already decided, so it isn't reopened, and what the agent may decide.
- The few principles most at risk in this task, and the documents that own them.
- Traps already found. Today's surprise is tomorrow's repeat.
- Where to work, the commit to start from, and what it must not touch.
- Skills to invoke by name. Loading a guide that mentions a skill doesn't invoke it.

If you can't write this clearly, the work isn't ready to hand over.

## Two stops for implementation work

1. **Before production code.** The agent shows its design, the simplest alternative it rejected, one test failing for the right reason with the actual message, and anything it disagrees with. Coach here, while changing direction is cheap.
2. **Before committing.** It shows the diff, which test caught each deliberate fault, the check results, and what it didn't verify.

Research and mechanical edits rarely need them. [TOOL-293](../work_completed/TOOL-293-quiet-gradle-warnings.md) used both and passed CI the first time. That is one smaller card, so keep watching whether the stops earn their cost.

At each stop, answer the questions, explain any pushback, and say what was good and why.

## Independent review

Before telling RoB that work is done, decide whether it needs a fresh read-only review. The case is strongest when the change spans several tools or modules, changes what callers see, or was mostly written by subagents. You choose, and the card [records the choice](WORK_CHECKLIST.md#who-checked-this-besides-the-author).

- Give the reviewer the diff, the requirements and the owning guidance. Leave out your conclusions and worries, which would steer it.
- Ask for ranked findings with a file, a concrete failure and how sure it is, plus what it didn't look at.
- Require the `testmints` skill for test review.
- Confirm each finding before changing code. You own the fix and its validation.
- Record whether the review changed the patch, how long it took and its token use, so we can tell when it's worth it.

## Bringing the work back

- A subagent's report is a claim. Read the production diff and the decisive tests before accepting it.
- Check that the commits carry the agent's identity and signature. Cherry-picks and rebases write new commits, so [pass the signing settings there too](../failure-log.md#tool-291).
- Rerun the checks on the combined result. Confirm that the tests you rely on ran, since Gradle may reuse earlier results.
- Tell RoB what matters in your own words. Say what was delegated, and own the result.
- Remove the worktree and branch once its work is on `main`.
