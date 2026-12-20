# TOOL-169 — Follow recent work into active cards with the Work Cards skill

**Work card protocol: 6**

## Goal

An agent asked “What just finished and where can I help?” can find evidence without a starting ID, a directory name or a prescribed heading. [TOOL-159](../work_completed/TOOL-159-assess-work-cards.md) recommends this for the current major. RoB decides whether the extra guidance merits space in both exports.

## Flow

1. In the CLI skill show `work-cards list --status archived --sort entered`. In the Gradle skill show `./gradlew listWorkCards --card-status=archived --sort=entered -q --console=plain`. Explain current archive entry, unknowns and configured filters. Use the project launcher. If rejected, check its options and configured selectors before claiming recency.
2. Explain a relevant result and follow its local links. For work referring back to it, use incoming references. Confirm status by explaining the candidate and cite the next action from its text. Links alone establish neither dependency nor permission.
3. If dates are unknown, say so. Use the active list for open work or an existing trusted date field for chronology. Avoid guessing a field or silently changing settings.

## Constraints and acceptance evidence

- Keep ordinary ID, section, listing and move recipes. No report, default, setting or installation changes. Existing projects can diff the displayed Markdown and intentionally refresh their copy, preserving custom launchers. No deprecation.
- Extend [exportsInstallableSkillBeforeCardsAreConfigured](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/WorkCardsSkillTestSpec.kt) with exact adapter commands. Exercise the exported sequence on a layout with custom directories, a lower ID archived later, an outbound active link, a different incoming active link and a non-card reference. Require the right first ID, both active IDs and source lines. Repeat with unavailable history and verify unknown labels. No inference of readiness from links.
- Check CLI JVM, installed npm/Node and Linux x64, local macOS ARM64 where available, and Gradle/JVM. Compare displayed source with fresh installation and unchanged reinstall. Verify differing custom copies remain protected. Refresh this project's skill and run the repository check. Walk the no-ID prompt using just the export and fixture, recording any missing steps separately from command correctness.

## Outcome

Both exports now explain how to start without an ID. The [project copy](../../.agents/skills/work-cards/SKILL.md) matches the Gradle export. Existing installations can compare the displayed source with their copy and keep any custom launcher when merging the new section.

## Execution log

- 2026-12-20 — The CLI JVM export test failed because the archive sort example was missing. Added a single command input to the shared renderer. No changes to reports, defaults, settings or installer behavior.
- Walkthrough using only the export and fixture: ART-7 appeared first. Its line 2 led to the package check at `queue/ART-4-check.md:2`. Incoming references found `notes.md` and the link on line 2 of `queue/ART-8-docs.md`. Only the latter was a card, with a guide update on line 3. Both candidate explanations confirmed active status. No missing steps for this prompt. With shallow history all three dates were unknown, so the list could not establish what finished last. This exercise does not measure how often agents find the recipe unaided.

## Component map and test walkthrough

1. [CLI skill](../../command-line-tools/work-cards-cli/src/commonMain/kotlin/com/zegreatrob/tools/workcards/cli/Skill.kt) and [Gradle show task](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/ShowWorkCardsSkillTask.kt) supply launcher syntax to the [shared text](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/WorkCardsSkill.kt). The export test above checks every command in order before configuration. [Installer scenarios](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/InstallWorkCardsSkillTestSpec.kt) compare fresh contents with display (`installsProjectSkill`), unchanged reinstall (`leavesMatchingSkillAlone`) and protected edits (`preservesLocalChangesWithoutForce`).
2. [exportedExamplesTraceLatestArchiveEntryToActiveWorkInBothDirections](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/RecentWorkSkillTestSpec.kt) runs the displayed examples against custom directories. The revised fixture moves ART-6 after ART-1 and ART-9 so either ID order fails. Both explanation and incoming references use the first listed ID in place of the example ART-7, which is absent from the fixture. Separate path, status and line assertions catch missing links or next actions in either direction.
3. The same test then marks HEAD shallow and requires every row to carry `entered unknown`. Whole-change and Testmints review found no further changes needed. Command execution checks syntax and reports. The walkthrough separately checks whether the prose connects them.
