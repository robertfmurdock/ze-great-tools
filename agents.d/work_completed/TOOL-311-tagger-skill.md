# TOOL-311 — Help agents explain a version decision without tagging

**Work card protocol: 8**

## Goal

Let an agent recognize next-version, snapshot and blocked-release questions and answer them using the project’s Tagger configuration. Preserve existing publication behavior. Incubate on the current major with no default switch or removal in [TOOL-156](../work/TOOL-156-january-major-removals.md).

## Flow

Expose a task-oriented skill with the CLI and plugin. Start with `tagger calculate-version --format=json` or `./gradlew calculateVersion` using the installed interface. Show the version, snapshot status and supported reasons from the result or existing diagnostics. Explain what evidence is missing if calculation fails.

## Constraints and acceptance evidence

- Verify exported guidance against the packaged JVM and npm CLIs and applied plugin for a releasable change, dirty checkout and wrong branch. Respect strict settings and distinguish errors from snapshot results. Use existing reason fields where sufficient.
- No tag, push, release, configuration edits or implied permission to publish. Avoid activation for unrelated dependency-version edits. Keep ordinary command output unchanged.

## Outcome

[Portable guidance](../../skills/tagger/SKILL.md) and the version-specific `tagger skill` and `showTaggerSkill` exports explain calculations and limits. See [installation](../../tools/tagger-plugin/README.md#give-agents-the-tagger-skill).

## Component map and test walkthrough

[Shared guidance](../../tools/tagger-guide/src/commonMain/kotlin/com/zegreatrob/tools/tagger/guide/Skill.kt) supplies one query per launcher. [skillExportsOnlyTheReadOnlyVersionQuery](../../command-line-tools/tagger-cli/src/commonTest/kotlin/com/zegreatrob/tools/tagger/cli/GuideTest.kt) failed with unknown command before registration. It checks the CLI frontmatter and only indented command. [eachProjectInstallsItsOwnSkillsRegardlessOfPluginOrder](../../tools-tests/tagger-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/tagger/AdditionalTasksFunctionalTest.kt) checks the installed Gradle calculation. Existing calculation specs cover release and snapshot behavior. The [spike](TOOL-308-cold-agent-study.md) exercised a dirty checkout with Node. Activation and answers for every branch state remain unmeasured.

**Independent review** — The Work Cards agent checked task wiring and skill commands. The successful Tagger installation and reversed order assertions followed that review.

## Execution log

- 2026-12-28 — Tagger already offers structured calculation. The discovery gap arises before an agent knows to ask for it.
