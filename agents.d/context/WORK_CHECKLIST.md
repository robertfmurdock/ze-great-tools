---
load_when: creating, executing, or reviewing work cards
cost: ~3200 tokens
brief: versioned cards, investigations, delivery slices, acceptance evidence, and closeout review
---

# Work Card Protocol

This is the ze-great-tools work card process: it defines when this repository captures work,
what to record before, during, and after delivery, how work moves through states, and how
cards relate to the repository's guidance. Other repositories can use their own processes.
The [work card tooling](../../tools/work-cards-plugin/README.md) helps people and agents engage
with tracked work in Git; it does not define this process.

**Current version: 8**

Review the project's [worked example](WORK_CARD_EXAMPLE.md) when updating this protocol.

Use a card for requested planning, multi-slice work, or handoffs. A small standalone change can declare its design in the conversation. New or substantively revised cards put `**Work card protocol: 8**` below the title. Apply the current closeout rules to active and reopened cards. Preserve the recorded version on archived snapshots.

## Card numbering

- Assign each work card a permanent ID in the form `TOOL-1`, `TOOL-2`, and so on. Use it in both the filename (`TOOL-1-short-slug.md`) and the title (`# TOOL-1 — Short title`).
- For a new card, check numbered filenames in both `agents.d/work/` and `agents.d/work_completed/`. Use one more than the highest number, starting at 1. If concurrent branches assign the same number, keep the ID already on the target branch and renumber the incoming card, including its title and references, before merging.
- Use the work-cards skill's next ID suggestion with prefix `TOOL` for this check. A suggestion does not reserve an ID.
- Keep the same ID and filename when archiving or reopening a card. Update inbound links when the card changes directories.

## Card content

- **Goal** — Name the primary outcome someone can use outside the card itself, who will use it and what it lets them do. State the scope and compatibility requirements. For supported API or default changes, write the card for [current-major incubation](TOOL_DESIGN.md#designing-for-a-major-release) and link the major transition card for cleanup. For an [investigation](#investigations), identify the decision the findings will support and what the intended user should be able to do next.
- **Flow** — Trace a caller's intent from the ordinary entry point to the observable result. Name the command, task, or API when applicable, show what each boundary passes, and identify where the card ends and what can be exercised today. Update the flow when the design changes.
- **Constraints and acceptance evidence** — State what observable outcome each check establishes and any essential behavior it leaves unverified. Prefer existing tests, task graphs, generated metadata, CI, and release records. For any required check that needs maintainer action, external access, or an observation window, surface it during planning or as soon as it becomes apparent. Name the decision it supports, why existing evidence is insufficient, and who can run it. Keep optional investigations separate from acceptance.
- **Defect escape** — For a defect, state how it escaped and name the one check, preferably an existing one extended, that now catches it at the owning boundary, or say why normal delivery already would. Guard only the failure that happened. Before naming what exposed it, find the last passing run that went through the same path and explain the difference. See [TOOL-289](../failure-log.md#tool-289).
- **Plan** — List remaining slices in order, with the next action and any concrete blocker first. Name each slice's independently useful outcome using the same terms as the flow. Consider [feedback time](GIT_WORKFLOW.md#feedback-time) when choosing the next slice and its acceptance checks. Keep required cross-module changes together so each slice is safe to merge and release if work stops there. End the plan with [who will check the work besides its author](#who-checked-this-besides-the-author).
- **Execution log** — Record landed slices, consequential findings, and decisions that change scope, design, or validation in the order they happen. When direction changes, update the flow and plan as affected and record what prompted the change and what it means for delivery. Link evidence where useful.

Keep Flow, Plan, and Execution Log in that order when present. Write for the next contributor deciding what to build, why, and how to verify it. Keep each requirement in one place. Omit routine commands, test-pass counts, editing commentary, and details already in linked evidence. Record exact revisions when they help reproduce evidence or explain a decision.

Keep conventions in their [owning guidance](index.md#maintaining-guidance).

### Investigations

- **Writing** — In Goal, summarize the larger intent, link any shared direction, and state the question and the decision it will inform. Keep the question open to contrary evidence. Identify which outcomes must be preserved and which cases are probes. If a recommendation or decision is requested, specify its scope, criteria and who owns the decision.
- **Execution** — Check the stated intent and constraints before interpreting results, including on older cards. Label assumptions. If a missing criterion changes the answer, report the results under each interpretation or ask the maintainer when needed to proceed. When weighing an [observed failure against an assumed cost](../failure-log.md#tool-181), state which priority drives the recommendation. A control describes current behavior. A failed probe needs an explanation. Neither creates a requirement.
- **Reporting** — In the card and user handoff, answer the question with observations, supported inferences and limits. Give a recommendation only when requested, label it as advice and tie it to the stated criteria. For design recommendations, distinguish the [preferred design and its rollout](TOOL_DESIGN.md#designing-for-a-major-release). Would the recommendation change if callers had already migrated? A request to assess feasibility or recommend an option leaves adoption with the decision owner. [Ask for the decision](#resume-and-closeout) when the evidence is ready.
- **Follow new questions through** — Investigate questions that arise while answering the original question on the same card. Resolve ordinary implementation uncertainties during delivery. Only propose a separate investigation when a consequential, contested choice requires RoB’s review before delivery can proceed. Bring RoB the alternatives, evidence, tradeoff and exact decision needed. Keep working on anything independent of that choice.
- **Closeout and reuse** — Check what the intended user can do next and which steps still depend on the investigator’s manual work or disposable code. When the evidence supports action, write delivery cards with a usable outcome and acceptance evidence for each distinct gap. Use demonstrations as evidence. Trace any manual steps needed to reproduce the result through to the proposed delivery. If no further work is warranted, explain why the existing path suffices. See [TOOL-241](../failure-log.md#tool-241). Prefer updating the existing document that owns the subject. Review the whole diff, including plans, guidance and follow-up cards. Trace each claimed decision to an explicit owner choice or delegated authority within scope. Record the source and scope. Label proposed work separately from approved decisions. Apply the same check when reading earlier cards, even if an archived outcome uses directive language.

## Delivery and evidence

### Keep cards independently deliverable

- Give each card one independently deliverable outcome. One contributor owns its current slice through completion across any necessary module boundaries. Link related work without duplicating status. An umbrella card needs its own integration or acceptance outcome.
- Prefer cards that can be played in any order. When two cards need the same change, either contributor may deliver it first. The other reuses the landed change and applicable evidence. Coordinate concurrent edits as needed. Overlap alone does not justify a shared prerequisite card or making each contributor wait for the other.
- Before requiring another card to land first, consider a smaller useful outcome, an existing contract, or keeping tightly dependent slices together under one owner. Avoid speculative abstractions and duplicate implementations merely to achieve independence.
- When ordering is unavoidable, name the missing capability, why delivery is unsafe without it, and the observable condition that unblocks the work. Limit the dependency to the affected slices. A preferred sequence or shared topic is insufficient. Remove satisfied prerequisites on resume.

### Acceptance evidence

- Apply [tests and temporary experiments](TESTING.md#tests-and-temporary-experiments) when writing or resuming a card. Specify the outcome to establish. Reconcile older rehearsal steps with current guidance and flag any remaining evidence gap.
- Record a release version only when it provides evidence required for the card’s own outcome. Don’t keep a card open or update it later just to track availability. When a compatibility decision depends on which versions shipped a feature, consult release records at that point.
- Use the delivery evidence relevant to the change. Passing CI can establish what it actually checks, and published artifacts can establish specific release outcomes. Add bounded checks with explicit pass conditions for consequential gaps. Require stronger proof for closeout only when a concrete requirement or risk justifies it. Label inference and historical gaps accurately.
- A local check standing in for release evidence must be representative: CI's inputs (such as `-Pversion`), CI's task graph, and the artifact used as its consumer would (run it, apply the plugin, install the package).
- Prefer existing verification capabilities. Evidence needs alone do not authorize publishing, provisioning external resources, or adding maintained tooling. New or retained tooling follows [tooling lifetime](TOOLING_LIFETIME.md). Agree with the maintainer on the decision, observation window, and expected signal before adding telemetry that requires waiting for real traffic.

### Agent tool dogfooding

When [Deliverer](../deliverer-dogfooding.md), [Digger](../digger-dogfooding.md), [Fingerprint](../fingerprint-dogfooding.md), [Tagger](../tagger-dogfooding.md) or [Work Cards](../work-cards-dogfooding.md) makes a noticeable difference to an agent's task, record what happened in the relevant log. A report that answered the question in one read is as useful to know about as one that sent the agent searching elsewhere. If the tool fit but you chose another approach, explain why.

For skill feedback, say how you found the skill or where discovery failed. Identify the guidance you followed or needed and what changed as a result. A shortcut that saved a lookup, a misleading example or a missing step are all useful. Separate the skill's contribution from the command's behavior. A successful command alone doesn't show that the skill helped.

One concrete observation is enough. Skip the entry when nothing stands out. Don't look for a counterexample, run extra probes to fill the log, or invent a fix.

When the work already gives you a credible comparison, note what the tool saved or added for the same task. Name the alternative and prefer measured differences such as fewer tool calls or lines returned. Label estimates and state their assumptions. Fewer lines alone don't establish tokens, time, or money saved. A qualitative observation is enough when a number would be guesswork.

Group entries by the outcome the agent needed. Include the date, task, command or alternative, and version or build if known. Describe what the result let you do or what work remained. Link any resulting card.

## Before committing behavior changes

1. Before writing tests, state the slice's intended behavior, owning boundary, proposed design, independent release value, scenarios, and expected failure. Follow [Testing](TESTING.md). After confirming the expected failure, state the smallest implementation, its ownership, and its data flow before editing production code. These updates communicate the plan within the agreed scope.
2. Follow the [test review procedure](TESTING.md#test-review) and invoke the `testmints` skill when installed (Claude Code: Skill tool; Codex: `$testmints`). A delegated review must be instructed to invoke it. Fix findings and repeat the review until no actionable test-quality issues remain.
3. Review production design separately, refine the implementation, and run the validation required by [AGENTS.md](../../AGENTS.md). Apply relevant skills, including `$gradle-best-practices` for affected Gradle build logic. For visible UI changes, capture relevant baseline states and inspect the rendered result in context before handoff. Record decisions, tradeoffs, or delivery gaps.
4. [Recheck the final patch after a review fix](REFACTOR_AGENT.md#after-a-review-fix). Once the slice passes validation and review, commit passing tests and implementation together under the [Git workflow](GIT_WORKFLOW.md). If a finding cannot be resolved, record it and leave the production change uncommitted until its disposition is clear.

## Resume and closeout

Before archiving, check whether the next contributor could act without RoB reconstructing the conversation. See [TOOL-237](../failure-log.md#tool-237).

- Make decisions within delegated authority. When a choice belongs to RoB and the evidence is ready, ask him directly while the context is fresh. Lead with what was delivered, the relevant finding and the tradeoff. Keep the decision visible in the active plan until answered.
- Record the decision and its source, rationale, implementation and verification in the owning card. A future release date alone is no reason to defer a choice. If a decision genuinely depends on future evidence, name the missing evidence, who will collect it, when and how the result will determine the choice.

On resume, inspect Git state, delivery commits, tests, and prior evidence. Carry forward valid results. If paused or blocked, keep the card active with the next action, concrete blocker, and enough context to resume uncommitted work.

Once acceptance evidence is complete, perform the [whole-change refactor review](REFACTOR_AGENT.md) in the main session and use its delegation criteria for focused independent checks. Fix warranted in-scope findings through normal slice validation and [refresh the closeout review after fixes](REFACTOR_AGENT.md#after-a-review-fix). Reconcile old checklist items against valid delivery evidence or an explicit owner decision. If a tool helped or got in the way enough to warrant a [dogfooding observation](#agent-tool-dogfooding), make sure it's recorded. Give distinct follow-up outcomes their own cards.

### Who checked this besides the author?

Every card answers this in its outcome, under `**Independent review**`, before it is archived or reported to RoB as done. Whether to get a [fresh review](SUBAGENTS.md#independent-review) is the agent's decision. Leaving the question unanswered isn't.

- **Reviewed:** who or what reviewed the final change, what it found, what changed, and what has changed since without a second look.
- **Not reviewed:** the mistake most likely to have slipped past the author, and the evidence that would have caught it. "Small change" or "tests pass" doesn't answer that. If you can't name the evidence, get the review.

An author's own review, a self-review by the subagent that wrote the code, and a passing check don't count as independent. Give RoB the same answer in the handoff, so he doesn't have to ask. See [TOOL-291](../failure-log.md#tool-291).

### Closeout review

Before archiving, link the delivered outcome and verify that its intended audience can use it without reading the card.

Use the same boundary names and outside-in order in the final Flow and test walkthrough. Keep the review proportionate to the work. For work that is not a feature path, use these stages in place of boundaries:

| Work | Stages |
| --- | --- |
| Build, packaging, release | Trigger (`check`, `release`) → build task → verification → publication → consumer |
| CI and automation | Event → workflow job → Gradle entry point → side effect or gate result |
| Refactor | Caller → changed boundary → collaborators |
| Investigation | Larger intent → question → evidence source → measurement → finding and limits → delivered outcome |

For refactors and investigations, walk through the evidence behind each claim. When the work changes tests or fixtures, include the affected scenarios in the test walkthrough.

- **Component map** — Expand the flow with the meaningful components the card introduced, extracted, or changed in place. Identify reused components where they explain a handoff. Use delivery commits and diffs to establish provenance. Link to code and describe each component's responsibility, caller or trigger, and what it passes along. Check that supporting paths are reachable. Use a small diagram when it makes the main path easier to follow.
- **Test walkthrough** — Start with what a caller can accomplish and the outermost available test of ordinary use. Trace that operation inward through the boundaries it uses. Link exact named tests at the points they illustrate and read their assertions to verify the claims. Include consequential empty, limited, or failure cases. Keep fixture details where they explain the contract.

Before archiving test changes, use the walkthrough to show the [test review](TESTING.md#test-review) outcome. For each consequential regression, connect the condition that exposes it to the action and the failing observation. If the walkthrough supplies a rationale the test itself obscures, fix the test and repeat the review before closing.

Use both to check that additions serve a supported use, decisions live at the owning boundary, and tests substantiate the card's claims. If a handoff or assertion is hard to explain, trace it in code before deciding whether the description, test, or implementation needs a focused fix. Record deliberate departures from repository conventions and remaining evidence gaps.

Move any convention the work established into its owning guidance. Replace the remaining plan with a brief outcome and any linked follow-ups. Preserve the Execution Log, move the card to `agents.d/work_completed/`, and update inbound links.

### Archived cards and reopening

Treat an archived card as a snapshot of the work at closeout. Repair links as needed and preserve the original account. Give distinct later work its own card and link back to the snapshot. If work directly continues the same outcome or the maintainer explicitly reopens it, move the card back to `agents.d/work/`, update inbound links, and record why it reopened. On re-close, refresh the outcome, component map, and test walkthrough.

## Versions

- **8** — Requires each card to say who checked the change besides its author, or what evidence stands in for that review.

- **7** — Names an independently usable outcome during planning and checks its delivery before archive.

- **6** — Frames investigations around larger intent and distinguishes findings, requested advice and authorized decisions through closeout and reuse.

- **5** — Adds defect escape analysis, representative local evidence, the whole-change refactor review, non-feature closeout stages, agent tool dogfooding, and moves conventions off cards into owning guidance.
- **4** — Adds closeout component maps and test walkthroughs, snapshot and reopening rules, and more explicit delivery evidence and slice ownership.
- **3** — Adds boundary flows, ordered delivery slices, proportionate evidence, and whole-card review.
- **2** — Replaces routine checklists and command logs with concise decisions and acceptance evidence. Adds iterative test review and explicit closeout.
- **1** — Earlier checklist and command-log format. Completed cards retain their original protocol.
