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

## Execution log

### 2026-12-25 — What a maintainer can do today

At `105665ad`, I used the [JVM launcher](../../command-line-tools/work-cards-cli/README.md#try-it-in-this-checkout) with per-call settings against the real files. This needed no disposable build or edits to either repository.

```sh
work-cards list --status archived --field '{"name":"review","section":"Outcome","pattern":"^[- ]*\\*\\*Independent review\\*\\* — (\\S.*)","missing":"UNANSWERED"}'
```

Every one of 282 rows showed `UNANSWERED`. All predate protocol 8, including 58 without a protocol marker. Treating those as violations would flag 282 exempt cards. Even [TOOL-291](../work_completed/TOOL-291-warnings-as-errors.md#execution-log) describes a review in prose elsewhere. Adding `--filter-field review --filter-value UNANSWERED` returned **zero** rows. [Exact filters](../../tools/work-cards-plugin/README.md#filter-by-a-field) compare extracted values only. A caller must scan the report and decide which omissions matter. There was no eligible archived omission in this sample.

Coupling at `eb067b768` still asks for estimates before work in `agents.d/context/WORK_CHECKLIST.md`. Its root build already configures a Time field. Running the same extraction from this checkout returned ten active estimates, including CPL-5 at 3 days. This establishes a use for the field. Demand for an additional reminder is unconfirmed.

```sh
work-cards list --workspace ../Coupling --field '{"name":"estimate","section":"Time","pattern":"(?i)^\\s*(?:-\\s+)?\\*\\*(?:(?:Initial|Revised) )?(?:remaining-work )?estimate\\b[^:]*:\\s*(?:\\*\\*\\s*)?(\\d+\\s+(?:hours?|days?|weeks?))\\b","missing":"No estimate recorded"}'
```

### Caller comparison

Use three illustrative cards with the same layout for both designs. TOOL-301 has `- **Independent review** — Reviewed. Sam checked the patch.` in `## Outcome`. Active TOOL-302 has only the label. Archived TOOL-1 predates the rule. These are predictions, separate from the measurements above.

- **Display only.** Change the first command to `--status all`. Expect `Reviewed. Sam checked the patch.`, `UNANSWERED`, `UNANSWERED` respectively. No diagnostic on `work-cards references TOOL-302`. A separate missing-field report or check could omit complete cards, but scanning the archive still needs an exemption policy and somebody has to remember another command.
- **Proposed reminder.** Reuse the first JSON field in `.work-cards` under `fields`, adding `"requiredOn":"archive", "reason":"Explain who checked the change or how a missed defect would surface."`. At the usual incoming-link check, use proposed `work-cards references TOOL-302 --before-archive` or `./gradlew findWorkCardReferences --card=TOOL-302 --before-archive`. With escalation off, retain the link report. Emit `WARNING: TOOL-302 is missing review. Explain who checked the change or how a missed defect would surface.` through the existing warning channel. Checking complete TOOL-301 emits nothing extra. Ordinary references on TOOL-1 remain silent. Only an active move candidate is in scope. Plain references are also used during planning, when this warning would be premature.

**Advice.** Prefer the second design if a reminder is wanted. Update the archive instruction in the generated skill at adoption. Checking the intended move covers old active cards and reopened work without parsing version prose, guessing chronology from IDs or requiring Git dates. This only helps people who follow that instruction. If detecting moves made outside the tool becomes essential, revisit a separate check against changed cards.

Coupling could add proposed `requiredOn.set("activeList")` and `reason.set("Estimate the work before starting.")` inside its existing estimate field. This reaches the whole active backlog, including work nobody has started, and misses readers who go straight to `explain`. Its usual `./gradlew listWorkCards` would warn once per missing estimate in the active rows returned, avoiding a manual scan. No archive scan. Both triggers use a nonblank extracted value, before display fallback. A placeholder can pass and differently formatted prose can be missed. Neither design judges quality.

No field requirement means no new diagnostics. Both Tools launchers currently enable `warningsAsErrors`, so opting in here would fail the explicit pre-archive check on omission. Strict mode suppresses the link report. For a gentle CLI trial use `--warnings-as-errors=false` on that invocation, which also relaxes other warnings for that call. Gradle uses its own extension and has no matching command-line override. Keep unrelated commands unchanged. If a separate flag would routinely be forgotten or that tradeoff is unacceptable, keep display fields alone.

Proposed Gradle equivalent inside `workCards` (independent of CLI settings)

```kotlin
field("review") {
    section.set("Outcome")
    pattern.set("""^[- ]*\*\*Independent review\*\* — (\S.*)""")
    missing.set("UNANSWERED")
    requiredOn.set("archive")
    reason.set("Explain who checked the change or how a missed defect would surface.")
}
```

- 2026-12-26 — RoB approved optional friction during check. Each repository should decide how to respond. TOOL-297 separates informational reporting from warnings and failure, with no policy enabled by default.

## Outcome

RoB chose optional checks with repository-defined responses. [TOOL-297](../work/TOOL-297-configurable-card-checks.md) owns delivery. Until then, teams can use the two listing commands above to inspect omissions manually. Neither command enforces a rule.

### Component map and test walkthrough

The investigation in `59da16c6` and decision in `0be48fa4` changed no executable behavior. The JVM listing passed section matches from [ListingFields](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListingFields.kt) to [WorkCardFilter](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCards.kt) before display. The zero filtered rows despite 282 displayed fallbacks show why filtering cannot find omissions. TOOL-286 and Coupling supply positive controls. A rule needs to distinguish an empty extraction from literal fallback text and exempt earlier snapshots. No evidence here measures how often a reminder changes a contributor's behavior.

**Independent review** — The Fingerprint investigator independently reproduced the ten Coupling rows with the JVM CLI. The review corrected the strict-mode result, distinguished Gradle configuration from CLI settings and identified the timing limitation of an active listing. After that review the same archive command extracted [TOOL-286](../work_completed/TOOL-286-fingerprint-functional-feedback.md#outcome)'s answer when it became the 283rd row. No proposed option was implemented or exercised. The closeout review checked extraction and filtering against source. The follow-up syntax remains a proposal.
