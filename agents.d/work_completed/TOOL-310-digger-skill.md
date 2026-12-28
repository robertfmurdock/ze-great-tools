# TOOL-310 — Let agents recognize release credit and ticket questions as Digger tasks

**Work card protocol: 8**

## Goal

Give agents a small optional Digger skill for answering who contributed and which stories appear in a release. Keep existing commands and defaults. Incubate on the current major with no default switch or removal in [TOOL-156](../work/TOOL-156-january-major-removals.md).

## Flow

An agent sees a release handoff request. The skill selects the installed CLI or applied plugin, checks tag assumptions, and uses `current-contribution-data . --format=json` for the current window or selects the exact tag from history for an earlier release. Use the configured report file on Gradle. Cite the selected boundary and flag missing evidence.

## Constraints and acceptance evidence

- Follow the [Work Cards export precedent](../work_completed/TOOL-109-work-cards-agent-skill.md). Verify shipped JVM, npm and Gradle guidance against HEAD at a tag and after another contributor lands. Keep the later author out of earlier credit. Preserve privacy and verification settings. Stop on failed verification even when an old file remains.
- Identify when a PR range, individual trailer or patch evidence requires Git. Never infer delivered behavior from story IDs. Keep the skill idle for unrelated Git edits.

## Outcome

The [portable skill](../../skills/digger/SKILL.md) leads to the installed version's `digger skill` or `showDiggerSkill`. The [project installer](../../README.md#install-project-skills-with-gradle) saves the Gradle variant.

## Component map and test walkthrough

[Shared guidance](../../tools/digger-guide/src/commonMain/kotlin/com/zegreatrob/tools/digger/guide/Skill.kt) switches examples by launcher. [skillDistinguishesCurrentWorkFromEarlierCredit](../../command-line-tools/digger-cli/src/commonTest/kotlin/com/zegreatrob/tools/digger/cli/GuideTest.kt) failed with unknown command, then checked raw frontmatter and both queries. [Project installation](../../tools-tests/tagger-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/tagger/AdditionalTasksFunctionalTest.kt) verifies the wrapper forms. [TOOL-315](TOOL-315-digger-release-query.md) exercises exact selection after HEAD moves. [TOOL-308](TOOL-308-cold-agent-study.md) records the guided Node case and voluntary Git fallback. Installed CLI guidance cannot guarantee activation.

**Independent review** — The Work Cards agent reviewed command spelling and registration. It found the earlier plugin linkage issue covered by [TOOL-316](TOOL-316-bounded-work-card-list.md). Refined the description after the spike without another agent review.

## Execution log

- 2026-12-28 — The [credit log](../digger-dogfooding.md#check-credits-at-a-release-tag) shows how current output can include the wrong people after HEAD advances.
