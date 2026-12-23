# TOOL-295 — Explore how Work Cards could tell a repository that a card is missing something it requires

**Work card protocol: 8**

## Goal

Repositories ask people and agents to record certain things on their cards. Nothing notices when one is left out, so a maintainer has to. RoB wants less of that. The example at hand is this repository's new question, [who checked this besides the author?](../context/WORK_CHECKLIST.md#who-checked-this-besides-the-author), which an agent can still skip without anyone hearing about it.

**Question:** what would a Work Cards feature look like that lets a repository say what its cards must contain, and reminds someone when it's missing?

**How strong should it be?** A small push. RoB wants something that reminds or gently guilts an agent into doing the right thing (2026-12-23). It isn't there to stop one that refuses, which would be a bigger problem than a card tool can solve. Prefer the lightest design that gets noticed at the right moment, and don't spend effort making it hard to evade.

RoB decides whether to build it. This card recommends a design, or explains why the existing tool is enough, and then writes the delivery card or cards.

**Preserve:**

- The tool [supports good practices without prescribing a process](../context/TOOL_DESIGN.md#work-card-tooling). Each repository chooses its own requirements. With none configured, nothing changes.
- No major change. Any feature lands in both the CLI and Gradle, on JVM and JS.
- Archived cards are snapshots. Adopting a requirement must not mean rewriting them.

## Flow

1. **Start from callers.** Use this repository's review question and at least one real need from another repository. [TOOL-93](../work_completed/TOOL-93-work-card-metadata-for-downstream-repos.md) names Coupling, which records estimates. If nobody else would use it, say so.
2. **See how far today's tool goes.** [Configured fields](../../tools/work-cards-plugin/README.md#section-patterns) already read a value from a section, show text when it is missing, and can be filtered. Set one up for the review answer in a scratch consumer and list the archived cards without it. Record what that setup leaves for the caller to do.
3. **Compare designs from the caller's side.** Write the configuration, command and output each design would give, before any production code. Include using the existing fields unchanged. Show each to RoB as something he could run.
4. **Recommend one**, then write the delivery card or cards.

## Questions to answer

- **Existing cards.** This repository has 281 archived cards from before the rule, 58 of them with no protocol version. How does a team start requiring something without failing its history? Consider a starting ID, a date, or a condition on another field.
- **When does it apply?** The review answer matters at archive time. An estimate matters while a card is active. Does a requirement belong to a status, to the move between them, or to something else?
- **Where would an omission be noticed?** Compare a separate check, a warning on commands people already run, and a report. A missing entry is something the caller can fix and that repeats, so a warning fits the [guideline](../context/TOOL_DESIGN.md#warnings), and a repository that wants more can turn on `warningsAsErrors`. The reminder has to arrive while the agent can still act on it. Which command does it run just before archiving?
- **What counts as present?** Forgetting is the case to catch, so a simple test may be enough. The tool can't judge whether an answer is thoughtful. Say so plainly in any design.
- **What does the message say?** The wording does most of the work. An agent reading it should know which card, what is missing and why the repository asks. Consider letting the repository write that reason itself.
- **How much is new?** Prefer extending fields over adding a second way to describe card content.

## Constraints and acceptance evidence

- The current-tool trial runs against the real archive and reports what it catches, misses and flags wrongly.
- Each design is shown with the same three cards: one complete, one missing the answer, and one that predates the rule.
- The recommendation says what this repository and the second consumer would configure, what they could stop doing by hand, and what would change the recommendation.
- Keep probes [outside tracked source](../context/TESTING.md#tests-and-temporary-experiments).

## Plan

1. Run the current-tool trial, and find the second consumer's need.
2. Draft the caller's view of two or three designs, and bring RoB the recommendation with the tradeoff that matters most.
3. After RoB decides, write the delivery card or cards. Each needs an outcome a repository can use by itself. If the answer is not to build it, document the field setup that works today where a consumer would look.
4. Answer who checked this besides the author. The likeliest mistake is designing for this repository alone, so ask the reviewer to try the proposed configuration for the second consumer.
