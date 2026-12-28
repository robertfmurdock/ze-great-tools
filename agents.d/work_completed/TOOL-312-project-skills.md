# TOOL-312 — Install skills for applied Tools plugins in one deliberate step

**Work card protocol: 8**

## Goal

Let a consumer maintainer expose available project commands to future agents without prescribing tool use in AGENTS.md. Keep installation opt-in. Incubate on the current major with no default switch or removal in [TOOL-156](../work/TOOL-156-january-major-removals.md).

## Flow

From the consumer root, request one Gradle installation for participating applied plugins. Show which skills can be installed and where. Start with [Work Cards](../../tools/work-cards-plugin/README.md#give-agents-the-work-cards-skill), pick up Digger and Tagger exports when available, and use the project wrapper in the installed instructions.

## Constraints and acceptance evidence

- Verify a single plugin, multiple participating plugins in different application orders and a missing export. Only install usable commands. Avoid duplicate skills, cross-project scans and writes during ordinary configuration or checks.
- Preserve current installer paths, target selection, overwrite protections and repeat-install behavior. Report conflicts and partial results accurately. Show the resulting consumer diff and upgrade steps. Installation alone does not prove selection.

## Outcome

[Install project skills](../../README.md#install-project-skills-with-gradle) with one opt-in wrapper task. No consumer script edits for participating plugins. Each writes its own version’s commands. Older plugins without an export do not participate. Check the printed paths against the expected set.

## Component map

[ProjectSkills](../../tools/skills-gradle/src/main/kotlin/com/zegreatrob/tools/skills/ProjectSkills.kt) registers the task once per project. Each applied plugin contributes its own Markdown lazily. The JVM helper is an implementation dependency, outside the supported library BOM, and reuses [Work Cards installation](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/InstallWorkCardsSkill.kt) for target and overwrite safety. No extra application or plugin marker is needed. The tradeoff is the Work Cards runtime dependency in Tagger and Digger plugins. Checked the generated POM and module metadata.

## Test walkthrough

[projectInstallsOnlyAppliedSkillsAndPreservesTeamEdits](../../tools-tests/tagger-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/tagger/AdditionalTasksFunctionalTest.kt) failed on the missing task and now checks a reported partial install and the preserved file. In the same suite eachProjectInstallsItsOwnSkillsRegardlessOfPluginOrder reverses the plugins and isolates a single-plugin child. Both use the existing TestKit classpath. [Existing installer checks](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/InstallWorkCardsSkillTestSpec.kt) exercise repeated installation and linked-directory refusal.

**Independent review** — The Work Cards agent identified linkage risk with an older plugin resolving a newer core. [TOOL-316](TOOL-316-bounded-work-card-list.md) preserved both old signatures. Reverse order and single-project coverage were added after review. Actual published mixed versions were not installed.

## Execution log

- 2026-12-28 — RoB wants voluntary selection. The setup belongs to the consumer maintainer.
