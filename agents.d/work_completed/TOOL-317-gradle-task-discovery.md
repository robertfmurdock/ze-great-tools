# TOOL-317 — Find the right Gradle report and its output from task help

**Work card protocol: 8**

## Goal

Let an agent in a consuming build choose a read-only task and locate its answer without searching recent build files. Preserve quiet output and existing task behavior.

## Flow

From `./gradlew tasks` and `help --task currentContributionData`, explain Digger’s current release window and where to read the generated JSON. Cover `allContributionData` too. Describe default paths relative to the configured build directory, and explain overrides. Point to the matching guide for interpretation.

## Constraints and acceptance evidence

- Check the applied plugin’s actual task listing, help and declared output files with default and relocated build directories. Distinguish an exact-tag report from work after that tag. A failed run cannot validate an older file. Keep stdout consumers intact.
- Check the same discovery path for Tagger, Work Cards and Dashboard Test Summary. Preserve clear existing descriptions. Where ambiguous, name the question, answer location and side effects concisely.

## Outcome

The [Digger tasks](../../tools/digger-plugin/src/main/kotlin/com/zegreatrob/tools/DiggerPlugin.kt) share each default relative path between task help and the output provider. The [guide](../../tools/digger-guide/src/commonMain/resources/help/digger-guide.md) covers overrides, GitHub export and stale files after failure. Tagger’s guide describes the version workflow. Dashboard names its JSON destination. Existing Work Cards descriptions already distinguish queries from installation.

## Component map and test walkthrough

Inspected the root `tasks` list and `help --task` for both contribution reports. Gradle shows the release window, directory-relative path and guide task. [DiggerPluginTest](../../tools-tests/digger-plugin-test/src/test/kotlin/com/zegreatrob/tools/digger/DiggerPluginTest.kt) `report descriptions point to both files under the configured build directory` applies the plugin, relocates the directory and compares each help description with the actual task output relative to that directory. It failed on the old wording and passed in 28 ms. It replaces an existence-only check without another Gradle launch. Task execution and quiet behavior are unchanged.

**Independent review** — Not reviewed. The most likely omission was GitHub environment export bypassing the files despite task success. Checked both task actions and added that exception beside the failed-run warning.

## Execution log

- 2026-12-28 — Quiet Gradle execution left the agent searching build files. The current task listing still says current commit and omits both JSON paths.
- 2026-12-28 — Confirmed the new entries for both reports, Git HEAD, calculation versus tagging, and Dashboard with the applied plugins.
- Gradle review found Digger declaring gitHead dependencies twice and nesting a file provider. Wired both input files with flatMap. The dry run schedules gitHead once before both reports.
