# TOOL-309 — Make the Work Cards skill discoverable outside Tools

**Work card protocol: 8**

## Goal

Let a team find a reusable Work Cards skill by the work it does and install it from the public repository without cloning Tools or inheriting its project policy.

## Flow

Today [the project copy](../../.agents/skills/work-cards/SKILL.md) assumes Gradle. Expose a portable skill through a supported repository skill discovery path. Its description should match questions about Markdown tickets, archived goals and incoming links. On activation, resolve the consumer’s configured launcher and request only the needed section or reference report.

## Constraints and acceptance evidence

- Verify discovery from the distributable tree by name and description. Exercise the advertised path with a CLI-only project, a Gradle project and neither launcher. Avoid guessing a global executable, installing software automatically or reading Tools-specific paths. Keep existing interface-specific exports usable.
- Document the exact source and install path. Distinguish repository discovery from public directory indexing and spontaneous use. Record an external listing only if observed after publication. No ranking gate.

## Outcome

[Portable Work Cards entry](../../skills/work-cards/SKILL.md) and [setup](../../command-line-tools/work-cards-cli/README.md#give-agents-the-work-cards-skill) let a team use either installed interface. The entry routes by available launcher and delegates command examples to the installed version. This keeps the [Digger](../../skills/digger/SKILL.md) and [Tagger](../../skills/tagger/SKILL.md) pattern of one public directory per tool.

## Component map and evidence

- The local skills 1.7.4 CLI ran `add . --list` with telemetry disabled. Before adding the portable entry it advertised the project Gradle copy. Afterward the only Work Cards entry carried the portable Markdown ticket and archived goal description. No public indexing or selection rate was measured.
- The Gradle branch reads [showWorkCardsSkill](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/ShowWorkCardsSkillTask.kt). The CLI branch requests [Markdown export](../../command-line-tools/work-cards-cli/src/commonMain/kotlin/com/zegreatrob/tools/workcards/cli/Skill.kt), preserving installed commands even on a terminal. [exportsInstallableSkillBeforeCardsAreConfigured](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/WorkCardsSkillTestSpec.kt) checks both interfaces. [exportedExamplesTraceLatestArchiveEntryFromAShortListToActiveWorkInBothDirections](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/RecentWorkSkillTestSpec.kt) follows report examples against custom consumer paths on TestKit and the packaged JVM and Node CLIs. With no launcher the entry directs the agent to report the prerequisite. Only the instructions were inspected for that branch.

**Independent review** — The discovery agent verified the installed Node launcher’s Markdown export. The review identified a README link that only resolved in a checkout. Changed it to a repository link and exact source path. That wording and the compatibility overload added later were not independently reviewed. Automatic agent choice remains unmeasured.

## Execution log

- 2026-12-28 — A skills.sh search for work-cards returned no result from this repository. That observation does not establish why.
- 2026-12-28 — A public entry delegates to the installed version rather than duplicating examples. The CLI listing verified local discovery before publication.
