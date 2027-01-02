# Work cards dogfooding log

Follow the [agent tool dogfooding guidance](context/WORK_CHECKLIST.md#agent-tool-dogfooding). A useful observation might explain how the skill led you straight to a card section or why you needed extra reads after following its advice.

## Build and release review

**2027-01-02** — For [TOOL-349](work_completed/TOOL-349-compose-deliverer-release.md), the repository skill paired the next ID suggestion with the whole-card report. Reading the outgoing links together made it easy to check the path from the downstream failure to the producer code and its functional test.

**2027-01-02** — During TOOL-347 closeout, the repository skill’s distinction between the whole card and incoming references mattered. `findWorkCardReferences --card=TOOL-347` also found this log and the release transition card, both outside the migration follow-up.

**2027-01-02** — For [Deliverer](work_completed/TOOL-347-deliverer-plugin.md), the repository skill suggested running `nextWorkCardId --prefix=TOOL` and `showWorkCardExample`. Combining them in one Gradle invocation accounted for archived TOOL-346 beyond the last active ID and supplied the protocol example. The reminder that IDs are not reserved helped leave the deprecation follow-up unnumbered until closeout.

**2027-01-01** — For TOOL-338 and TOOL-341 through TOOL-345 the repository skill pointed to the whole-card report. Gradle could not lock the project cache on the first attempt, so I read the six named files directly. Running `./gradlew explainWorkCard --card=TOOL-342 -q --console=plain` with cache access then gave me the handoff points in MavenRecovery and the GitHub evidence card together. Its local reference list does not include the issue discussion, which supplied the pre-archive bootstrap case.

**2027-01-01** — During GitHub issue triage the project skill pointed to `listWorkCards --limit=all`. Gradle could not open its file hash lock. The installed JVM CLI accepted `work-cards list --limit=all` and returned the same six active paths as GitHub main. The skill supplied the limit option but I had to locate the fallback separately.

**2027-01-01** — The repository skill's `listWorkCards --limit=all` surfaced active work on retained Linux links and release preparation alongside the next ID and example in one Gradle invocation. Reading those plans narrowed [TOOL-339](work_completed/TOOL-339-publish-update-snapshots-once.md) to duplicate snapshot delivery and gave its follow-up existing owners to consult.

**2027-01-01** — At TOOL-339 closeout the available work-cards skill suggested checking incoming references before moving the card. Running `findWorkCardReferences --card=TOOL-339` alongside `nextWorkCardId --prefix=TOOL` identified this log’s link and suggested [TOOL-340](work/TOOL-340-rank-remaining-ci-costs.md) in one invocation.

## Closing the v6 handoffs

**2027-01-01** — The project skill’s incoming reference report for TOOL-156 surfaced two anchored references on one line in selective-publication-ideas.md. Preserving the section anchors mattered when archiving the seven related cards.

## CLI release selection

**2027-01-01** — For TOOL-333 the repository skill’s whole-card report put the planner and both earlier reuse cards alongside the acceptance cases. TOOL-204 supplied prior shared-packaging evidence that the current planner tests alone could not show.

## January major readiness

**2027-01-01** — During the open-card review the project skill’s `findWorkCardReferences --card=TOOL-325` surfaced an inbound link from archived TOOL-298 outside the active list. That link needed only a path repair. The active plans still asked contributors to wait for versions already recorded in TOOL-325’s execution log.

**2026-12-31** — The repository skill's whole-card command `explainWorkCard --card=TOOL-325` put the single-publisher constraint and the dated 5.30.0 example together. Checking the latest GitHub release before running the preview caught a change to all five migration pins.

**2026-12-30** — The project skill’s incoming reference report for TOOL-298 surfaced two distinct links from TOOL-277 and the recovery step in TOOL-325. Repeating `findWorkCardReferences --card=TOOL-298` after the move confirmed all four paths including this log’s earlier entry. Reading the linked paragraphs also exposed stale instructions that a path replacement would leave intact.

**2026-12-30** — For [TOOL-332](work_completed/TOOL-332-finalized-migration-warnings.md), the repository skill's move instructions led me to combine `findWorkCardReferences` and `explainWorkCard` in one Gradle invocation. The incoming report found the cutover link even though it already pointed at the future archive path. The outgoing list identified five sibling links that needed the active directory after the move. A search for the old path alone would have missed both.

**2026-12-30** — With no local semantic index, the project skill's `listWorkCards --limit=all` example surfaced both [the transition register](work_completed/TOOL-156-january-major-removals.md) and [the concurrent delivery risk](work_completed/TOOL-298-retained-delivery-freshness.md) among eight active cards. Searching for January alone would have missed the second decision.

## Diagnosing a Node skill walkthrough failure

**2026-12-21 · [TOOL-191](work_completed/TOOL-191-work-cards-node-timer.md)** — The two-second Mocha deadline can fail a correct packaged walkthrough. Under stress all 40 failures produced the same seven reports as the passing runs and ended at `node:internal/timers:574`. This makes a timeout plausible for [Build 50742360621](https://github.com/robertfmurdock/ze-great-tools/actions/runs/50742360621/job/156580298637), but the frame alone cannot identify the exception.

### What to recover first

Save the failed job's `command-line-tools/work-cards-cli/build/test-results/jsNodeTest/` XML and Mocha failure text before retrying. Look for `Timeout of 2000ms exceeded`, an assertion diff or a child process error. For this build the log gave only the frame, `ci-evidence` counted one failure in 2,438 tests, `test-output` omitted command-line-tools and the [build scan](https://gradle.com/s/574bexggebx7a) required activation. The original exception would settle the failure type. Per-process timings from that runner would help explain the cost.

At f5df225f the CLI used Kotlin 2.5.0's `KotlinMocha.DEFAULT_TIMEOUT` of `2s`. The [Node test task](../command-line-tools/work-cards-cli/build.gradle.kts) has set `10s` since 08b2cb03. This applies per test across the suite. In a fresh local run all 161 passed. Mocha's slowest was the walkthrough at 1,008 ms, followed by `creationAndEntrySurviveArchiveRename` at 640 ms. Gradle XML reported 402 ms for that same walkthrough. Use Mocha's own duration to compare with its deadline.

### Repeating the comparison

1. From the root run `./gradlew :command-line-tools:work-cards-cli:jsNodeTest --tests '*exportedExamplesTrace*' --rerun -q --console=plain`. This installs the tarball and runs [WorkCardsSkillCliTest](../command-line-tools/work-cards-cli/src/commonTest/kotlin/com/zegreatrob/tools/workcards/cli/WorkCardsSkillCliTest.kt) against `command-line-tools/work-cards-cli/build/node-consumer/node_modules/.bin/work-cards`.
2. To capture the exact runner, set `NODE_OPTIONS=--require=/absolute/path/probe.cjs` for that Gradle invocation. In the temporary preload, when `process.env.WORK_CARDS_LAUNCHER` is set and `process.argv.includes('--reporter')`, save `process.cwd()`, `process.execPath`, `process.execArgv`, `process.argv.slice(1)` and the launcher. Skip the empty discovery runner. Clear `NODE_OPTIONS` before spawning children.
3. In a temporary Gradle task use one ProcessBuilder per copy with that working directory, executable, Node arguments, Mocha arguments and launcher environment. Change only the value after `--timeout` between `2s` and `10s`. Start all copies before waiting. Each [walkthrough](../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/RecentWorkSkillTestSpec.kt) creates its own Git workspace. Repeat three batches each at 1, 4 and 12 copies per deadline, then two at 20 for stress. These exercise concurrent Git and Node processes like a parallel build. They do not reconstruct the Linux runner's contention.
4. In the preload wrap Mocha's `Runnable.prototype.run` for the named test. Record `this.timeout()` at entry and `this.duration` and the error at callback. Use `performance.now()` around `child_process.spawnSync` and `fs.rmSync`, saving arguments, status and stdout. Setup ends at the first launcher call. Compare the seven launcher outputs byte for byte, excluding Git's temporary paths and commit hashes. Keep the original callbacks and return values.

### What changed under load

Local arm64 macOS at b6769c59, Gradle Node 24.22.1 and Mocha 11.8.0. Total ranges are milliseconds per test. Counts include every copy.

| Concurrent copies | Runs per deadline | 2 s | 10 s |
| ---: | ---: | ---: | ---: |
| 1 | 3 | 826–1,067 | 822–834 |
| 4 | 12 | 908–929 | 907–930 |
| 12 | 36 | 1,351–1,653 | 1,414–1,765 |
| 20 | 40 | 2,320–2,727, all timed out | 2,243–2,645 |

Median milliseconds at the old deadline, rounded independently. HEAD is Git's `rev-parse` before writing the shallow boundary.

| Copies | Setup | Skill | List | Explain 6 | References 6 | Explain 4 | Explain 8 | HEAD | Shallow list | Cleanup | Total |
| ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 1 | 78 | 105 | 118 | 107 | 101 | 103 | 104 | 6 | 110 | 7 | 840 |
| 4 | 89 | 111 | 126 | 115 | 112 | 108 | 110 | 6 | 118 | 14 | 918 |
| 12 | 141 | 204 | 225 | 187 | 185 | 180 | 172 | 10 | 172 | 10 | 1,522 |
| 20 | 218 | 386 | 378 | 306 | 321 | 350 | 314 | 10 | 274 | 9 | 2,558 |

All 182 unmodified runs completed cleanup and returned identical launcher stdout with zero child exit codes. The full list ordered ART-6 (moved January 2) before ART-1 and ART-9 (January 1). Known dates affect order but are not printed. ART-6 pointed to ART-4. Both notes.md and ART-8 pointed back to ART-6. The shallow list showed ART-1, ART-6 and ART-9 with `entered unknown`.

Mocha checks elapsed time on return even when synchronous calls block its timer. A timeout can therefore follow complete output and cleanup. Missing calls warrant checking the last completed phase. As a separate control, replacing ART-8 with ART-9 only in returned `references ART-6` stdout at 10 seconds failed the incoming-link assertion at 886 ms. That diff identifies a traversal mismatch even with more time available.

The seven launches account for most of the increase, including commands that do no history sorting. These timings combine startup, CLI work and any internal Git calls. They cannot isolate startup alone. The evidence supports extra time for this walkthrough. It does not establish a need for ten seconds on every test or identify a minimum safe deadline.

## Getting started

Follow-up — [TOOL-308](work_completed/TOOL-308-cold-agent-study.md) — Measure voluntary tool use and cost in fresh agent sessions.

- **2026-12-15** — Opening [TOOL-111](work_completed/TOOL-111-render-cli-markdown.md), I used the project skill to run `./gradlew nextWorkCardId --prefix=TOOL showWorkCardExample -q --console=plain`. One invocation supplied the next ID and the card structure without a directory scan or help lookup.

- **2026-12-14** — After [TOOL-110](work_completed/TOOL-110-install-and-dogfood-work-cards-skill.md), a fresh Codex session asked for TOOL-108’s goal and source lines read the context index and project skill, then ran only `explainWorkCard --card=TOOL-108 --section=Goal` with quiet flags. It correctly cited lines 5–7 without help, listings, file searches or extra card reads. AGENTS.md points to the skill, so automatic selection and fallback cannot be distinguished from this run.

- **2026-12-14** — Before local adoption, opening [TOOL-110](work_completed/TOOL-110-install-and-dogfood-work-cards-skill.md) used the repository instructions for `listWorkCards` and `nextWorkCardId --prefix=TOOL`. They supplied the active survey and next ID without an archive listing. No Work Cards skill was available in the session.

- **2026-12-14** — With the exported CLI skill, fresh Codex sessions skipped the four help lookups observed without it. A goal-only request used one section report. For a move, one run also searched Markdown for the ID after the skill called out limits on incoming references. See [TOOL-109](work_completed/TOOL-109-work-cards-agent-skill.md).

- **2026-12-14** — Planning [TOOL-109](work_completed/TOOL-109-work-cards-agent-skill.md), `listWorkCards` and `nextWorkCardId --prefix=TOOL` covered overlap and numbering. For archived TOOL-108, `explainWorkCard --section=Goal` showed two outgoing links while `findWorkCardReferences` found one incoming link. Choosing by link direction avoided a repository search.

- **2026-12-14** — For [TOOL-108](work_completed/TOOL-108-work-cards-npm.md), the offline installation of npm pack output ran `work-cards explain TOOL-108 --section=Goal` against the checkout, including both local references before staging. The registry install of 5.3.0 found this entry as the only inbound link before archival.

- **2026-12-13** — For [TOOL-105](work_completed/TOOL-105-work-cards-javascript-cli.md), `explainWorkCard` surfaced the TOOL-86 publication handoff. The offline npm installation with only Node on PATH matched the installed JVM reports for `explain TOOL-105` and `references TOOL-105`. The Gradle reference task found no inbound links before the first archive. On re-close, the KMP Node launcher found this entry as the sole inbound link.

- **2026-12-13** — For [TOOL-86](work_completed/TOOL-86-publish-work-card-cli-and-plugin.md), the extracted JVM CLI and a separate Gradle project using locally installed Maven artifacts agreed on ART-7. The CLI read custom directories from `.work-cards` and displayed an estimate via `--field`. `findWorkCardReferences` also found an inbound link in an untracked card that Git's tracked-file search missed.

- **2026-12-13** — During [TOOL-107](work_completed/TOOL-107-work-card-publication-review.md), the installed CLI and Gradle agreed on seven reports. A typo in `--field` suggested changing Kotlin code, `nextWorkCardId` without a prefix suggested editing the task, and an empty `references` report printed only a heading. Repeated the affected commands after improving recovery and empty output in this checkout.

## Reading a card

- **2026-12-28** — At `b4cc7ed3`, `work-cards explain TOOL-308 --section Goal` followed by `work-cards references TOOL-308` returned identical goal lines and five source locations from three launchers. Repeated pairs took 0.29–0.30 s with installed Node, 0.82–0.83 s with the JVM and 0.15–0.16 s with a local macOS native build. [TOOL-324](work_completed/TOOL-324-work-cards-startup.md) separates first runs and setup costs. Node was already installed here.

- **2026-12-28** — For [TOOL-308](work_completed/TOOL-308-cold-agent-study.md), the local Gradle `explainWorkCard --card=TOOL-156 --section=Goal` report returned 422 bytes in 3.32 s against a 24,016-byte card. A targeted `rg -n -A 6` returned 340 bytes in 0.008 s with the section length known. The skill file was 2,913 bytes. The report supplied boundaries without guessing the context length. Single observations before adding follow-up links, with project instructions present. No token count.

- **2026-12-15** — During TOOL-111, piping `work-cards explain TOOL-111 --section Goal` from both packaged launchers preserved the path and original lines 5–8. The same command in a terminal rendered the heading without line numbers. The piped report gave me the source locations directly.

- **2026-12-13** — For TOOL-99, `explainWorkCard` supplied the design review and `findWorkCardReferences` found the three links to update on archive. Both `showWorkCardExample` and the installed `work-cards example` reproduced the worked example from this checkout.

- **2026-12-13** — Executing TOOL-98, `explainWorkCard --card=TOOL-98` gave the initial walkthrough. Adding `--section=Flow` returned only lines 9–13 with the path and no unrelated references.

- **2026-12-11** — Executing TOOL-96, `explainWorkCard --card=TOOL-96` provided the card and its outgoing references for the initial walkthrough; no fallback was needed for that read.

- **2026-12-11** — Executing TOOL-97, `explainWorkCard --card=TOOL-97` provided the goal, acceptance criteria, and references in one report; no fallback was needed for the initial read.

- **2026-12-11** — Executing TOOL-95, `explainWorkCard --card=TOOL-95` supplied the goal, edge cases, and references in one report. No fallback was needed for the initial card read.

- **2026-12-11** — Reviewing TOOL-94, `explainWorkCard --card=TOOL-94` provided the card and references. Read the five referenced cards directly in one batch to compare their sections; the full-card command would have repeated the surrounding report. TOOL-98 tracks section reads.

- **2026-12-11** — Comparing work card tooling and creating follow-up cards, `listWorkCards` surveyed active and archived IDs and `explainWorkCard --card=TOOL-94` confirmed the initial card and its references. Existing README and core reads established current capabilities before proposing additions; the first proposals had included capabilities already available. The resulting review and separate feature cards start at [TOOL-94](work_completed/TOOL-94-work-card-design-review.md).
- **2026-12-10** — While comparing Coupling's card process and drafting TOOL-92 and TOOL-93, the agent read TOOL-83, TOOL-86, and TOOL-91 with `cat` and `sed` instead of `explainWorkCard`. Avoidance: it already had the paths from `listWorkCards` and wanted specific sections, not the full numbered text and reference list. Unclear whether this is a tool gap or habit.
- **Desired outcome** — Undecided. Watch for whether section-level reads recur before proposing a change.

## Finding incoming references

- **2026-12-20** — Closing [TOOL-155](work_completed/TOOL-155-plan-january-major-release-assessments.md) at `2acc8317`, `findWorkCardReferences --card=TOOL-156` showed the archived plan and all seven active assessments in one report. That checked for missing handoffs to the shared removal card, which a broken-link check alone would miss.

- **2026-12-19** — Archiving [TOOL-130](work_completed/TOOL-130-native-cli-distributions.md), `findWorkCardReferences --card=TOOL-130` identified five links across three cards, including two links to local validation. The full card report showed which outgoing links needed a new relative path. A text search also returned historical mentions that needed no edit.

- **2026-12-16** — Reviewing [TOOL-112](work_completed/TOOL-112-review-work-cards.md) at b3d33fd1, both installed CLIs missed a link copied directly from list output for a parenthesized filename. [TOOL-113](work_completed/TOOL-113-work-card-link-destinations.md) records the reproduction. The Gradle incoming report confirmed all five ordinary follow-up links after archiving.

- **2026-12-15** — Before moving TOOL-111, the locally packaged Node CLI's `work-cards references TOOL-111` explicitly reported no matching Markdown links. That was enough to proceed without a separate search.

- **2026-12-13** — Closing TOOL-98, `findWorkCardReferences --card=TOOL-98` identified all three links from TOOL-94 and TOOL-100 to update for the move.

- **2026-12-11** — Closing TOOL-96, `findWorkCardReferences --card=TOOL-96` found three links in two archived cards to update before moving it. The result is bounded by the documented Markdown and directory exclusions.

## Reading a list

- **2026-12-15** — During TOOL-111, comparing packaged `work-cards list --format rendered` with the source revealed repeated paths on terminals without hyperlinks. The new list test now checks each path appears once.

## Allocating the next card ID

- **2026-12-11** — Creating [TOOL-104](work_completed/TOOL-104-order-work-cards-by-completion.md), `listWorkCards` surveyed active work in ID order and `nextWorkCardId --prefix=TOOL` supplied the next ID. Completion ordering needs a separate source because ID order does not establish when work finished.

- **2026-12-11** — Creating TOOL-103, `nextWorkCardId --prefix=TOOL` returned the next ID across active and archived cards without a full listing.

- **2026-12-11** — `nextWorkCardId --prefix=TOOL` returned TOOL-101 in this repository after implementing [TOOL-95](work_completed/TOOL-95-work-card-next-id.md). Earlier, `listWorkCards --card-status=all` showed the highest ID while creating the follow-up cards, but the full listing was large.
- **2026-12-10** — Opening TOOL-92 required `listWorkCards --card-status=all` piped through `grep -o` and `sort` to find TOOL-91 as the highest ID. `WORK_CHECKLIST.md` had said the command "provides the highest current card number"; that wording is now corrected.
- **Desired outcome** — Report the next free ID, or the highest, across active and archived cards.

## Cards in another repository

Follow-up — [TOOL-314](work_completed/TOOL-314-cli-first-use.md) — Give agents a short reproducible first read with each CLI.

- **2026-12-10** — Reading Coupling's cards for the comparison used `cat`. Coupling has no work card plugin (only its own `listOpenWorkCards`), and this build's `explainWorkCard` has no workspace option. The `work-cards` CLI accepts `--workspace` but was not installed. Publication is [TOOL-86](work_completed/TOOL-86-publish-work-card-cli-and-plugin.md); Coupling's metadata needs are [TOOL-93](work_completed/TOOL-93-work-card-metadata-for-downstream-repos.md).
- **2026-12-10** — Executing TOOL-92, `explainWorkCard --card=TOOL-92` served as the card read and its local reference list matched the links that needed context. Coupling's CPL-98 and CPL-102 precedents were again read with `cat` from a local checkout, for the same reason as above.
- **2026-12-10** — Executing TOOL-93, `explainWorkCard --card=TOOL-93` served as the card read. Checking the plugin against Coupling's cards needed a scratch Gradle project that copied `agents.d/work` and included this repository's `tools` build, because the plugin is unpublished and Coupling's own build cannot apply it.
- **2026-12-10** — Closing TOOL-93, a locally installed `work-cards list --workspace <scratch copy of Coupling's cards>` with a `.work-cards` file reproduced Coupling's estimate report without a scratch Gradle build. Pointing `--workspace` at the Coupling checkout itself was not tried, to keep the settings file out of Coupling's tree.
- **Desired outcome** — Apply the published plugin in Coupling, or install the CLI.

- **2026-12-20** — [TOOL-159](work_completed/TOOL-159-assess-work-cards.md), Dashboard. The exported archive example starts at DASH-1. With npm 5.11.1, adding `--sort entered` surfaced DASH-30. Its explanation led to DASH-24, while `references DASH-30` found DASH-31’s next step at line 60 without searching Markdown. Dashboard’s local 5.5.0 install rejected the sort despite the newer lockfile. [TOOL-169](work_completed/TOOL-169-recent-work-skill.md) covers discovery.

## Finding an unanswered review question

Follow-up — [TOOL-320](work_completed/TOOL-320-missing-field-discovery.md) — Help agents find missing card fields without scanning display labels.

**2026-12-25 · [TOOL-295](work_completed/TOOL-295-explore-required-card-content.md#execution-log)** — At `105665ad` the JVM CLI displayed `UNANSWERED` on 282 archived rows. Filtering that field for `UNANSWERED` returned zero. Missing text is display-only. The listing still needed a manual scan and a decision about which cards predated the rule.
