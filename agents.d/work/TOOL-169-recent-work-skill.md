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

## Plan

1. Deliver the shared [skill text](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/WorkCardsSkill.kt), adapter examples, checked-in copy and evidence together. Reuse existing list, explanation, references and installer scenarios.
