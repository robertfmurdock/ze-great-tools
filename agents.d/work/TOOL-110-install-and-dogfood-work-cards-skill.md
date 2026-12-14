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

## Plan

1. Current owner is the agent picking up this card. Use the installer here, simplify local instructions, wire the read-only comparison into `check`, and record the first fresh-session observation against the baseline.

## Execution log

- 2026-12-14 — TOOL-109 verified discovery in a separate consumer. This checkout still uses handwritten instructions. The maintainer agreed to opt-in writes, local adoption and drift detection, and identified routine dogfooding as the continuing measure of skill effectiveness.
- 2026-12-14 — Both adapters now install explicitly. A blocked target exposed an unhandled native Node error, so the filesystem adapter now normalizes write failures alongside read failures. A separate Gradle project ran check without a skill, then installed a file identical to the quiet export. Repeating the install preserved its inode and modification time.
