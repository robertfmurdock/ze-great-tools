# TOOL-320 — Help agents find missing card fields without scanning display labels

**Work card protocol: 8**

## Goal

Let an agent find cards missing an estimate or review with existing reports while respecting a team’s eligibility rules. Keep checks optional and project policy local.

## Flow

Today a [display fallback](../work-cards-dogfooding.md#finding-an-unanswered-review-question) cannot be selected by an exact value filter. Teach the skill when to use `work-cards check` or `checkWorkCards`, how to inspect rule scope and when to use a one-time CLI report. Keep the ordinary listing path short.

## Constraints and acceptance evidence

- Use [existing field checks](../work_completed/TOOL-297-configurable-card-checks.md). Contrast an absent field, literal fallback text and an older exempt card. Show how to distinguish no configured rule from a clean result. Do not assume ID order establishes protocol eligibility or silently edit team settings.
- Check the CLI and Gradle skill exports and project copy against supported spellings. Preserve exact filter behavior. State when the project’s eligibility rule still needs manual verification.

## Outcome

[Project guidance](../../.agents/skills/work-cards/SKILL.md#missing-estimates-or-reviews) and both installed skills now route missing estimates or reviews to field checks. They preserve the direct section lookup for a known card.

## Component map and test walkthrough

- [Shared guidance](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/WorkCardsSkill.kt) distinguishes actual values from display fallbacks. [CLI export](../../command-line-tools/work-cards-cli/src/commonMain/kotlin/com/zegreatrob/tools/workcards/cli/Skill.kt) describes one-time rules, and [Gradle export](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/ShowWorkCardsSkillTask.kt) points to project rules. Each links its own field-check guide.
- [exportsInstallableSkillBeforeCardsAreConfigured](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/WorkCardsSkillTestSpec.kt) failed on the missing check example, then passed on core, both packaged CLIs and TestKit. `checkWorkCardsSkill` verified the checked-in copy.
- Existing [reportsBlankAndAbsentEstimatesButAcceptsLiteralFallbackText and checksArchivedCardsFromTheInclusiveNumberWithinOnePrefix](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/CheckWorkCardsTestSpec.kt) distinguish the two missing values from a literal fallback, and exclude ART-9 from the ART-30 rule. They passed without adding more launches. No change to filtering, policy or checks.

**Independent review** — The discovery agent checked the Node export and empty no-rule result, plus the literal fallback and archived-prefix tests. The later legacy export path did not receive a second review.

## Execution log

- 2026-12-28 — TOOL-297 supplied the report after the log entry. The project skill still describes matching values without explaining how to find omissions.
- 2026-12-28 — The installed command examples include JSON output. Both linked README destinations and their missing-field sections were verified. IDEA formatting and grammar tools were unavailable.
- 2026-12-28 — [previousPluginCanStillExportItsOwnCommands](../../tools-tests/work-cards-test/src/jvmTest/kotlin/com/zegreatrob/tools/workcards/WorkCardsPluginCompatibilityTest.kt) reproduced a missing nine-argument JVM export when an older plugin used the new core. Retained that signature without adding unsupported commands to old exports. The focused JVM case took 35 ms.
