# TOOL-110 — Install the Work Cards skill in one command and use it here

**Work card protocol: 5**

## Goal

Let teams install the [TOOL-109 skill](../work_completed/TOOL-109-work-cards-agent-skill.md) in a project with one command. Make this repository the first Gradle consumer. Keep the checked-in skill current and use the [dogfooding log](../work-cards-dogfooding.md) to learn whether agents actually choose better reports over time.

## Flow

1. From the project root, run `work-cards skill --install` with either [CLI](../../command-line-tools/work-cards-cli/README.md) or `./gradlew installWorkCardsSkill` with the [plugin](../../tools/work-cards-plugin/README.md). The adapter passes its existing export and the requested destination to shared installation logic. Create missing directories and write `.agents/skills/work-cards/SKILL.md`.
2. Select `.claude/skills/work-cards/SKILL.md` with `--install=claude` or Gradle’s `--target=claude`. For a custom target, append SKILL.md to the specified project-relative directory. Reject traversal and symlinks. Report the resulting path and whether the file changed.
3. Run the Gradle installer here and commit its output. Point agents to that file when discovery is unavailable. Remove duplicated command recipes from [AGENTS.md](../../AGENTS.md) and the [checklist](../context/WORK_CHECKLIST.md), preserving local policy, prefix, evidence requirements and workflow.
4. This repository’s `check` compares the committed skill with the current Gradle export. A missing or stale copy fails with a review and refresh command. Agents record notable results in the existing log so maintainers can distinguish discovery problems, guidance problems and command limitations.

## Constraints and acceptance evidence

- Keep `work-cards skill` and `./gradlew showWorkCardsSkill -q --console=plain` as read-only stdout exports. Require explicit installation and explicit `--force` for replacement. No implicit writes from settings, plugin application or validation.
- Exercise shared scenarios through core, the installed JVM and Node CLIs and Gradle TestKit. In an empty project, check the default, Claude and custom destinations against the corresponding export. An identical file succeeds untouched. A differing file survives a rejected install, then matches the export after a forced install. Include a blocked path and ensure a failed install reports the problem without damaging unrelated files.
- Keep the drift check local to this build. Demonstrate that it passes on a matching file, fails without rewriting a missing or edited file, and passes after explicit refresh. Verify a plugin consumer has no new obligation to install a skill.
- In a fresh session here, ask a natural question about an archived card section without naming a command. Record discovery or fallback, the chosen report, correctness and extra reads. A passing drift check establishes currency only. Use later ordinary card work for ongoing feedback without telemetry, a reporting quota or a waiting period.

## Outcome

Teams can install, compare and refresh either variant. This repository consumes the Gradle skill. Its build checks currency, and [field observations](../work-cards-dogfooding.md) track usefulness.

## Closeout review

### Component map

- In `c1e37425`, [Skill](../../command-line-tools/work-cards-cli/src/commonMain/kotlin/com/zegreatrob/tools/workcards/cli/Skill.kt) keeps the default CLI export and handles explicit installation. [WorkCardsPlugin](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/WorkCardsPlugin.kt) registers [InstallWorkCardsSkillTask](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/InstallWorkCardsSkillTask.kt) separately from [ShowWorkCardsSkillTask](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/ShowWorkCardsSkillTask.kt). Both Gradle tasks use the same renderer.
- [installWorkCardsSkill](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/InstallWorkCardsSkill.kt) receives Markdown, project root, target and force choice. It validates the path and selects create, unchanged, conflict or replace. [JVM](../../tools/work-cards-core/src/jvmMain/kotlin/com/zegreatrob/tools/workcards/WorkspaceFile.jvm.kt) and [Node](../../tools/work-cards-core/src/jsMain/kotlin/com/zegreatrob/tools/workcards/WorkspaceFile.kt) create new files exclusively and prepare replacements beside the destination.
- The [project skill](../../.agents/skills/work-cards/SKILL.md) supplies Gradle syntax. AGENTS.md covers discovery and fallback. The checklist retains local policy. The [root build](../../build.gradle.kts) wires checkWorkCardsSkill into check without scheduling installation or imposing it on consumers.

### Test walkthrough

- [WorkCardsSkillCliTest](../../command-line-tools/work-cards-cli/src/commonTest/kotlin/com/zegreatrob/tools/workcards/cli/WorkCardsSkillCliTest.kt) runs the installed JVM and Node launchers and checks exit status and streams. [WorkCardsSkillFunctionalTest](../../tools-tests/work-cards-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/workcards/WorkCardsSkillFunctionalTest.kt) calls TestKit with real task options and checks the task outcome. [WorkCardsSkillCoreTest](../../tools-tests/work-cards-test/src/commonTest/kotlin/com/zegreatrob/tools/workcards/WorkCardsSkillCoreTest.kt) exercises the same decisions on both platforms.
- In [InstallWorkCardsSkillTestSpec](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/InstallWorkCardsSkillTestSpec.kt), `installsProjectSkill`, `installsClaudeSkill` and `installsInCustomDirectory` compare actual content with the corresponding export. `leavesMatchingSkillAlone`, `preservesLocalChangesWithoutForce` and `forceReplacesDifferingSkill` check messages and resulting files. `reportsBlockedDirectoryWithoutDamagingIt` and `forceCannotReplaceSkillThroughLinkedDirectory` verify failures preserve existing content. Removing the symlink guard made the latter fail on a successful replacement.
- Direct root verification covered the build-only integration. Before registration the task was absent. Missing and deliberately edited copies failed with refresh instructions, leaving absence and the edited checksum intact. Installation and forced refresh each restored a match, including with configuration caching. The check graph included comparison and excluded installation.
- Whole-change Testmints, production, Gradle and documentation review covered the installer and consumer. Strengthened CLI stream checks and verified the shared scenarios were discovered in all five suites. IDEA inspected and formatted the READMEs, provider links returned HTTP 200, and checkMarkdownLinks covers repository links. No publication or other host behavior inferred.

## Execution log

- 2026-12-14 — TOOL-109 verified discovery in a separate consumer. This checkout initially used handwritten instructions. The maintainer agreed to opt-in writes, local adoption and drift detection, and identified routine dogfooding as the continuing measure of skill effectiveness.
- 2026-12-14 — Both adapters now install explicitly. A blocked target exposed an unhandled native Node error, so the filesystem adapter now normalizes write failures alongside read failures. A separate Gradle project ran check without a skill, then installed a file identical to the quiet export. Repeating the install preserved its inode and modification time.
- 2026-12-14 — Installed the Gradle variant here and replaced duplicated command recipes with discovery and fallback guidance. A fresh Codex session answered the archived TOOL-108 goal correctly with a single section report. The repository instruction names the skill, so this verifies the combined setup and does not isolate the trigger description.
