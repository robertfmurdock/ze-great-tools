# TOOL-159 — Assess Work Cards for the January major release

**Work card protocol: 6**

## Goal

A contributor picking up someone else’s work wants to understand what happened, what’s still open and where they can help.
Give RoB ranked advice for January 2027. Keeping current behavior is a valid finding.

Assessed against [TOOL-155](TOOL-155-plan-january-major-release-assessments.md#constraints-and-acceptance-evidence) using repository evidence.

## Pass 1 — Imagine

Start a fresh subagent with no inherited conversation (`fork_turns="none"`). Send only the quoted brief below. Omit the title, card, repository context and your own suggestions.

> A contributor picking up someone else’s work wants to understand what happened, what’s still open and where they can help.
>
> Use only this brief. No tools, research or file access. Challenge the premise if you like. Dream up a few genuinely different experiences, including one where the job disappears or no dedicated tool exists. Show what the person does and sees. Which is most exciting? Which is simplest? Feel free to invent possibilities. Label assumptions about people and avoid claims about existing products. Keep it short.

Record the initial ideas in the execution log before evaluating them. Keep the original framing visible even if the investigation changes your mind.

## Pass 2 — Investigate

Use evidence already at hand, like repository examples, CI workflows, tests and documented commitments. No user testing needed. Where visibility ends, label your assumptions and keep going. A missing example here tells us little about outside users.

Compare the sketches with today’s experience. Where does work disappear, and where does it move to another person or into the implementation? Keep promising ideas that are impractical today with a note on what would have to change. Only recommendations go to implementation cards.

Treat these questions as optional leads. Can a contributor pick up recently completed work without learning the repository’s history conventions or rewriting its Markdown? What if a contributor could pick up where someone left off without knowing the card ID, folder layout or even which report to run? What would they see first?

## Execution log

- 2026-12-20 — Independent brief only, before investigation. Assume limited time, concern about duplicating work and some hesitation to step in.
  - Scrub a decision replay, revisit abandoned paths and finish on open decisions.
  - Try the unfinished thing (most exciting). At a broken interaction choose to reproduce, explore a fix or help decide, each with its own history.
  - Ask where an hour of rendering experience would help. See two invitations, participants and last attempts.
  - Eliminate handoff tooling (simplest). Leave a runnable example and a sentence in the workspace. “The preview works until you resize twice. I ruled out caching. Can someone check layout?” Depends on remembering a useful stopping point.
- 2026-12-20 — At `6ae704ab`, checked local adapters, a depth-one clone and Dashboard. The second checkout exposed both a useful reverse link and a launcher older than its lockfile. A separate npm 5.11.1 install isolated version differences from report behavior. No downstream files changed.

## Outcome and January advice

**Least certain** — How often do people start without an ID? Two related repositories and [agent observations](../work-cards-dogfooding.md#getting-started) show what is possible. They cannot establish outside usage or how often links stay current. If most requests name a card, skip the extra skill text. If people repeatedly lose relevant incoming links even with the recipe, reconsider a combined report. No user study or adoption decision.

| Rank | Advice for RoB | Benefit and risk reduced now | Complexity removed, effort and migration |
| --- | --- | --- | --- |
| 1 | [Teach the recent-work sequence](TOOL-169-recent-work-skill.md) | High for an unfamiliar agent. Avoid treating ID order as chronology or overlooking a caller that links back. | Removes command discovery only. Small shared text and adapter verification change. Existing copies need deliberate refresh. |
| 2 | Keep active ID order and both date sources | Predictable offline lists. Avoid making every lookup pay for Git or every author maintain dates. | No change or migration. A reliable team completion field could make history unnecessary for that team. |
| 3 | Defer legacy removal to [TOOL-156](../work/TOOL-156-january-major-removals.md) | No immediate simplification. Protect path-based and archive-only callers of [TOOL-120](TOOL-120-sort-work-cards-by-history.md). | Only removal saves a second history parser, selector precedence and compatibility cases. Modest code work, unknown migration cost. Revisit with released consumer proof and RoB’s acceptance of changed dates. |

## Flow and evidence

### From a finished example to an open task

At the assessment revision, `./gradlew listWorkCards --card-status=archived --sort=entered -q --console=plain` and `work-cards list --status archived --sort entered` showed 155 cards starting with TOOL-158 and TOOL-157. No date configuration or Markdown edits. Known rows show order without timestamps. `./gradlew explainWorkCard --card=TOOL-120 -q --console=plain` lines 14–18 distinguish creation, reopening and entry. Line 30 leads to the implementation. Incoming references led to archived TOOL-121 line 18, insufficient to claim any open assignment.

A more useful example came from ze-great-dashboard. Its `.work-cards` supplies custom directories, YAML area and review fields, prefix and example. Its npm launcher’s ordinary archive list starts with DASH-1. Removing the need to look up sorting and link direction gives this proposed skill walkthrough using existing commands.

1. Run `npm run cards -- list --status archived --sort entered`. With locked npm 5.11.1, DASH-30 leads 34 cards, ahead of DASH-36. Filtering on `--filter-field review --filter-value design` retains 14 including DASH-30. The default active list shows DASH-24 and DASH-31. Filtering active for owner returns an explicit empty result.
2. `explain DASH-30` line 60 points to DASH-24. Its Plan lines 35–41 require RoB’s contract review. Gather the cited evidence before promotion. Another link to DASH-24 reads simply “module promotion” at DASH-33 line 100.
3. `references DASH-30` also finds a status document and **DASH-31**. Its Plan lines 58–60 ask for exercising a packaged widget with that harness. This is a concrete place to help that reading DASH-30 alone misses. Inline links save a search but miss other formats. Check current delivery separately.
4. For a new proposal, `next` suggested DASH-37 without reserving it and `example` returned DASH-1 with frontmatter. Neither is needed to resume. Dashboard’s custom skill uses npm. The generic [skill](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/WorkCardsSkill.kt) shows archive listing without recency. In scratch, npm 5.11.1 skill Markdown matched installation and reinstall reported Unchanged. Gradle offers showWorkCardsSkill and installWorkCardsSkill with Gradle examples. Preserve custom copies when refreshing.

**Recovery** — The actual local npm launcher rejected both selectors. Its installed package was 5.5.0 despite the 5.11.1 lock. Plain listing and section lookup worked. Running the locked release separately restored both flags. An agent can still report active work on older installations, with chronology unresolved.

### What the alternatives cost

The DASH-30 harness approximates trying unfinished work. A runnable example and a sentence spare the next person a search when they already have the workspace. Authors must keep it reproducible and supply stopping points. A harness cannot settle DASH-24’s approval. Contextual invitations at a failing interaction would need reproducible states mapped to live decisions. Decision replay would need reasons for abandoned paths that Git moves cannot supply. Time-based invitations require current ownership, estimates and availability. Neither checkout establishes those inputs. A combined report would move link scanning, ambiguity and relevance judgments into every invocation. The two directions already answer different questions on demand.

### Ordering, migration and failure

- [CLI](../../command-line-tools/work-cards-cli/src/commonMain/kotlin/com/zegreatrob/tools/workcards/cli/ListWorkCards.kt) groups the two selectors by source. In scratch, explicit `--sort id` displaced configured completion and oldest direction. A date sort inherits direction. Two configured selectors failed unless overridden. Two flags failed with “Choose either --sort or deprecated --completion, then remove the other.”
- [Gradle](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/ListWorkCardsTask.kt) receives separate task properties. The extension supplies directories, example and fields. Both flags failed together. In a scratch build, task `completion.set("git")` plus `--sort=entered` also failed. Replace the task assignment with `sort.set("entered")` or clear it before passing the flag. Likewise replace the CLI settings key and value. Both standalone Git selectors ran on Gradle and CLI. For recorded completion replace `--completion=field:done` with `--sort=field:done` and retain archived selection for archive-only results.
- [Core](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/CompletionOrder.kt) validates ID or date ordering. Only dates allow direction. Matching cards sort by raw values before missing placeholders, unknowns last either way, then ID and path for ties. Gradle logs Markdown. CLI auto renders in a terminal and preserves piped source. Forced rendered output kept DASH-30 first. No separate JSON listing contract.
- [History](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/CardHistory.kt) checks depth and replays a single local first-parent add/delete log across both directories by permanent ID. Commit boundaries preserve same-status renames and reset entry on reopening. Ambiguous identities lose dates. [Legacy](https://github.com/robertfmurdock/ze-great-tools/blob/5.31.0/tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ArchiveHistory.kt) dates the latest addition of the current archive path. TOOL-120 measured 31,251 bytes in 0.20 s for its log, a historical sample only. Dropping replay loses chronology for both observed layouts without backfilling fields. No evidence establishes whether repeated compatibility examples reflect independent demand or copied precedent.
- In a depth-one clone the first rows became TOOL-1, TOOL-2 with `entered unknown`. No reliable recency. A scratch archived card with YAML done 2026-12-19 led both field sorts. Missing values showed `?` plus the relevant unknown label. A recorded value survives a move unchanged, so an author must update it on re-entry. Use full history for Git chronology or report uncertainty. [Digger’s shallow-history question](TOOL-167-digger-shallow-history.md) concerns contribution ranges. Here individual rows can still be useful without dates.

### Component and test walkthrough

The assessment changes guidance records only. [TOOL-120’s walkthrough](TOOL-120-sort-work-cards-by-history.md#test-walkthrough) links the shared core, CLI flags, settings and Gradle TestKit implementations. [CLI packaging](../../command-line-tools/work-cards-cli/build.gradle.kts) points common scenarios at JVM scripts, installed npm and extracted native commands. Git process execution differs by JVM ProcessBuilder, Node spawnSync and native process adapters. Keep ordering in common Kotlin. Local JVM, Node and macOS ARM64 release executable agreed on the archive leaders. [Linux x64](TOOL-134-linux-native-clis.md) has CI and public archive evidence including version and example probes. No fresh Linux sort run here. [macOS](../work/TOOL-132-publish-native-macos-clis.md) evidence here is local only.

TestMints review of [creationAndEntrySurviveArchiveRename](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCardFieldsTestSpec.kt) — A created Jan 1 reopens Jan 8, B created Jan 3 archives Jan 10, A returns Jan 12, B renames Jan 13 and edits Jan 14. Creation and legacy both show B then A. Entry alone shows A then B. Substituting path history flips the middle assertion. The helper hides early dates and positional lists hide which order failed. Reading the expectations as named created, entered and legacy rows makes the risk clearer. The edit alone would also leave B first under path order. The separate oldestArchiveEntryUsesLatestMoveAndIgnoresLaterEdits case addresses edits. Same spec’s shallowRootDoesNotSupplyAnArchiveDate requires all three unknown labels. newestDatesFirstWithUnknownCompletionsLast distinguishes a real active date from legacy unknown and a valid-looking missing placeholder.

Whole-card review retained the simpler recipe over a new report. No production, test or build changes. Only the proposed skill change has a new delivery card. No approval, removal or automatic default change inferred.
