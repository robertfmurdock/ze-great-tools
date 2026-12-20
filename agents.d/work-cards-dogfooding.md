# Work cards dogfooding log

Follow the [agent tool dogfooding guidance](context/WORK_CHECKLIST.md#agent-tool-dogfooding). A useful observation might explain how one report answered the question or why the agent needed extra reads. When discovery mattered, record how the agent found the command if known. Distinguish misleading guidance from a command limitation. A successful command alone does not establish that the skill helped.

## Getting started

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

- **2026-12-10** — Reading Coupling's cards for the comparison used `cat`. Coupling has no work card plugin (only its own `listOpenWorkCards`), and this build's `explainWorkCard` has no workspace option. The `work-cards` CLI accepts `--workspace` but was not installed. Publication is [TOOL-86](work_completed/TOOL-86-publish-work-card-cli-and-plugin.md); Coupling's metadata needs are [TOOL-93](work_completed/TOOL-93-work-card-metadata-for-downstream-repos.md).
- **2026-12-10** — Executing TOOL-92, `explainWorkCard --card=TOOL-92` served as the card read and its local reference list matched the links that needed context. Coupling's CPL-98 and CPL-102 precedents were again read with `cat` from a local checkout, for the same reason as above.
- **2026-12-10** — Executing TOOL-93, `explainWorkCard --card=TOOL-93` served as the card read. Checking the plugin against Coupling's cards needed a scratch Gradle project that copied `agents.d/work` and included this repository's `tools` build, because the plugin is unpublished and Coupling's own build cannot apply it.
- **2026-12-10** — Closing TOOL-93, a locally installed `work-cards list --workspace <scratch copy of Coupling's cards>` with a `.work-cards` file reproduced Coupling's estimate report without a scratch Gradle build. Pointing `--workspace` at the Coupling checkout itself was not tried, to keep the settings file out of Coupling's tree.
- **Desired outcome** — Apply the published plugin in Coupling, or install the CLI.

- **2026-12-20** — [TOOL-159](work_completed/TOOL-159-assess-work-cards.md), Dashboard. The exported archive example starts at DASH-1. With npm 5.11.1, adding `--sort entered` surfaced DASH-30. Its explanation led to DASH-24, while `references DASH-30` found DASH-31’s next step at line 60 without searching Markdown. Dashboard’s local 5.5.0 install rejected the sort despite the newer lockfile. [TOOL-169](work_completed/TOOL-169-recent-work-skill.md) covers discovery.
