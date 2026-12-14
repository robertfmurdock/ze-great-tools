# TOOL-109 — Help agents choose the smallest useful work-card command

**Work card protocol: 5**

## Goal

Let a team teach agents to use its installed work-card tooling in one step. Ship a short, opt-in `work-cards` skill with the [JVM and npm CLIs](../../command-line-tools/work-cards-cli/README.md) and [Gradle plugin](../../tools/work-cards-plugin/README.md). A request like “What’s the goal of ART-7?” should take one targeted read, even for an archived card. The team still owns its process.

## Flow

1. A maintainer chooses the interface already configured for the project. `work-cards skill` or `./gradlew showWorkCardsSkill -q --console=plain` prints a ready-to-save `SKILL.md` from the installed version. Shared core owns the guidance. Each interface supplies its own command examples so agents see one way to do the work.
2. Both READMEs give a copyable project setup, a way to verify discovery and an upgrade procedure that lets maintainers review changes. For hosts without skill discovery, provide a one-line repository instruction pointing to the saved file, e.g. “For Git-backed work card requests, read <path> and use the project’s configured commands.”
3. The skill description identifies Git-backed Markdown work card requests. On activation, match the question to the smallest useful report. For ART-7’s goal, run `work-cards explain ART-7 --section Goal` or `./gradlew explainWorkCard --card=ART-7 --section=Goal -q --console=plain`. Use the returned path, lines and relevant links. Check implementation separately for delivery claims.

## Constraints and acceptance evidence

- Cover discovery by status or configured field, direct ID and section reads, outgoing links versus incoming references before a move, the configured example and next ID suggestion. Explain that IDs are not reserved. Respect project configuration, local instructions and missing settings. Avoid copying a flag reference, assuming this repo’s headings or prefix, or claiming the reports edit cards.
- Export works before any cards or example exist. No automatic writes, global installation, permission grants or new server. Show how to check that the CLI is available or the plugin applied separately from skill discovery. Preserve existing commands and output.
- Exercise shared behavior and consume the extracted JVM ZIP, installed npm package and applied plugin in a separate project. Save each export as directed, check valid frontmatter and clean Markdown, and run the advertised commands against custom directories and a non-TOOL prefix. Both CLIs should agree. Check Gradle’s own spellings and quiet output.
- Check usefulness separately from packaging. In a fresh available agent session, compare the same requests with and without the skill. Record host, discovery, commands, unnecessary reads and answer accuracy. Ask for an archived goal, links that would break on a move, and the next ID. Expect one relevant report each without listing everything or reading unrelated cards. An unrelated Markdown edit should leave the skill idle. Revise if the skill adds work without improving decisions. Record untested hosts as documentation-only coverage.

## Authoring and registration references

Reviewed 2026-12-14. Recheck before shipping setup instructions.

- Follow the [Agent Skills specification](https://agentskills.io/specification), [OpenAI skill guidance](https://learn.chatgpt.com/docs/build-skills) and [Anthropic authoring practices](https://platform.claude.com/docs/en/agents-and-tools/agent-skills/best-practices). Use a precise name and trigger description, load detail only when needed and evaluate realistic prompts.
- Save at `.agents/skills/work-cards/SKILL.md` for [Codex](https://learn.chatgpt.com/docs/build-skills), [Gemini CLI](https://geminicli.com/docs/cli/skills/) and [GitHub Copilot](https://docs.github.com/en/copilot/concepts/customizations/agent-skills). [Claude Code](https://code.claude.com/docs/en/skills) uses `.claude/skills/work-cards/SKILL.md` and supports a linked skill directory. Avoid duplicate registrations on hosts that scan both.
- [OpenAI MCP registration](https://learn.chatgpt.com/docs/extend/mcp?surface=cli) and [Claude Code MCP registration](https://code.claude.com/docs/en/mcp) apply to servers. This skill uses existing shell access. Revisit a separate tool integration only for a demonstrated need those commands cannot meet.

## Outcome

Both CLIs and the Gradle plugin export a project-local skill on demand. The commands in the flow are available from this checkout. Installation and upgrades remain explicit.

## Closeout review

### Component map

- CLI users reach [Skill](../../command-line-tools/work-cards-cli/src/commonMain/kotlin/com/zegreatrob/tools/workcards/cli/Skill.kt) through [Main](../../command-line-tools/work-cards-cli/src/commonMain/kotlin/com/zegreatrob/tools/workcards/cli/Main.kt). Clikt prints the CLI variant without loading workspace settings.
- Gradle users reach [ShowWorkCardsSkillTask](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/ShowWorkCardsSkillTask.kt) through lazy [plugin registration](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/WorkCardsPlugin.kt). The task adds quiet, plain output flags to the examples and logs the export at quiet level.
- Both pass eight command examples to [workCardsSkill](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/WorkCardsSkill.kt). Core owns the frontmatter and decision guidance. The two README recipes above cover setup, discovery, fallback and upgrade review.

### Test walkthrough

- [WorkCardsSkillCliTest](../../command-line-tools/work-cards-cli/src/commonTest/kotlin/com/zegreatrob/tools/workcards/cli/WorkCardsSkillCliTest.kt) runs the packaged JVM and Node launchers and checks successful exit and empty stderr. [WorkCardsSkillFunctionalTest](../../tools-tests/work-cards-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/workcards/WorkCardsSkillFunctionalTest.kt) applies the plugin in TestKit and captures the quiet task output.
- Both run [exportsInstallableSkillBeforeCardsAreConfigured](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/WorkCardsSkillTestSpec.kt) in a temporary workspace. It checks the opening metadata and ordered command blocks, catching a banner, missing example or swapped command. [WorkCardsSkillCoreTest](../../tools-tests/work-cards-test/src/commonTest/kotlin/com/zegreatrob/tools/workcards/WorkCardsSkillCoreTest.kt) exercises the same contract with distinct inputs on JVM and JS. The scenario first failed on the unknown CLI command and missing Gradle task.
- Whole-change Testmints, design, Gradle and documentation review tightened command ordering and clarified configured sections and link scope. IDEA formatted and inspected both READMEs. External guidance returned HTTP 200. Local links are covered by the repository check.

## Execution log

- 2026-12-14 — The [dogfooding log](../work-cards-dogfooding.md) records broad listings for ID selection and direct file reads for sections. Targeted commands now exist. The remaining hypothesis is that agents will choose them more reliably with guidance available at the point of use. Shipping it with the installed version keeps examples aligned and saves each team from maintaining a command table.
- 2026-12-14 — In a separate Gradle consumer with the included tools build, custom open/done directories, size field and template, all eight examples matched the extracted JVM ZIP and offline npm install byte for byte. Used local -Pversion=5.4.0 artifacts, with no publication. Both CLI exports were identical and the skill validator accepted both command variants.
- 2026-12-14 — Fresh read-only Codex CLI sessions (gpt-6.3-astra) answered the same combined prompt correctly with and without the skill. Baseline read settings, four help screens and searched Markdown alongside explain, references and next. With automatic discovery, those three reports gave the goal, incoming link, potentially affected outgoing link and ART-8. The first run skipped search. A repeat after clarifying link scope also searched Markdown for ART-7. Neither needed help or a listing. The read-only JVM runs emitted JNA temp warnings on stderr. No general token saving inferred.
- 2026-12-14 — A separate goal-only session read the skill and ran only `work-cards explain ART-7 --section Goal`. A spelling-only prompt read only notes.md. Claude Code, Gemini CLI and Copilot setup is documentation-only. The repository check passed with --no-daemon after a reused daemon could not launch npm.
