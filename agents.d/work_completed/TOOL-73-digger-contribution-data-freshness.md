# TOOL-73 — Keep Gradle contribution data current

**Work card protocol: 4**

## Goal

Make Digger's Gradle contribution data reflect the Git history, tag boundaries, and extraction settings used for each invocation, so downstream tools can trust the result. Preserve the existing task names, output format, and export behavior. Inspired by [issue #411](https://github.com/robertfmurdock/ze-great-tools/issues/411).

## Flow

A build invokes `allContributionData` or `currentContributionData` with a Digger extension and repository. Both tasks depend on `gitHead` and use its output as an input. All three tasks run fresh: Digger reads Git history, tags, and settings, then writes contribution JSON to the output file or exports it through `GITHUB_ENV` when configured and available. This card ends at those observable outputs; consumers need no changes.

## Constraints and acceptance evidence

- First reproduce the reported stale `allContributionData` result in a Gradle functional fixture. Compare normal execution with a forced fresh result after a new commit, a relevant tag change, and a changed extraction setting. Check local up-to-date reuse and build-cache reuse separately; record what actually happens before choosing a fix.
- Inspect both contribution tasks and their registration, including GitHub environment export, for the same correctness risk. Verify that repeated export invocations perform their external side effect when requested. Cover any affected path in the same slice.
- Use the simplest reliable execution policy. Track inputs and cache only if all material Git state, configuration, and side effects can be represented correctly; otherwise prefer fresh execution over speculative optimization. Respect Digger's existing tag-boundary and Git-history semantics, including tag changes without a new HEAD. Preserve output semantics and check unchanged-input behavior appropriate to the selected policy.
- Use functional tests at the Gradle task boundary to demonstrate that normal output matches a fresh execution and that the relevant export path still works. Apply `$testmints` and `$gradle-best-practices` to the implementation review; run the repository check required by `CLAUDE.md`.

## Outcome

Contribution tasks and `gitHead` read live Git state on each invocation. Both GitHub exports are separate newline-terminated records, and their streams are closed after writing. Existing task names and JSON formats remain intact; task-output caching is intentionally disabled.

## Execution log

- Planning: both task classes declare the extension internal while declaring an output and cacheability. Registration wires both to `gitHead` and its output; actual task outcomes, including whether that dependency detects relevant changes, remain to be checked before drawing conclusions.
- A functional test reproduced stale `allContributionData` after a label change with the build cache disabled. `gitHead` also had no declared Git-state inputs; its output could be stale after a commit. Tag changes and GitHub environment exports introduce additional state and side effects outside Gradle's declared inputs.
- Marked `gitHead` and both contribution tasks untracked so they read live Git state and perform requested exports on each invocation. This gives up output reuse in favor of correct results without attempting to model all Git state or external environment-file writes.
- Functional coverage checks changed settings against forced fresh output, cache restoration after output removal, new commits and HEAD output, tags added at the same HEAD, and repeated GitHub exports. The original label regression failed before the fix and passed afterward. The first repository-wide check passed; final validation and independent review remain in progress.
- Independent review found that the two environment exports were concatenated without a newline. A strengthened test failed on that defect; both tasks now terminate their records so GitHub can read them separately. Commit and tag scenarios also compare complete normal output against forced fresh output. Final checks and refreshed review remain pending.
- The refreshed independent review identified unclosed export streams; both now close via `use`. The reviewer found no further actionable issues. `./gradlew check -q --console=plain` passed after these changes. The stale local up-to-date result was reproduced before the fix; a stale build-cache restore was not separately observed on the old implementation, although the new cache-enabled deletion scenario verifies the fixed behavior.

## Closeout review

### Component map

- [DiggerPlugin](../../tools/digger-plugin/src/main/kotlin/com/zegreatrob/tools/DiggerPlugin.kt#L16) registers the tasks and supplies the extension and `gitHead` output dependency.
- [HeadTask](../../tools/digger-plugin/src/main/kotlin/com/zegreatrob/tools/digger/HeadTask.kt#L10) reads the repository's current HEAD for callers and dependent tasks. It is untracked because Git can change outside Gradle.
- [AllContributionData](../../tools/digger-plugin/src/main/kotlin/com/zegreatrob/tools/digger/AllContributionData.kt#L13) and [CurrentContributionData](../../tools/digger-plugin/src/main/kotlin/com/zegreatrob/tools/digger/CurrentContributionData.kt#L13) invoke the existing extension and core extraction, then write JSON or append a terminated GitHub environment record. Both execute afresh because Git state and the external export cannot safely be reused from their declared inputs.

### Test walkthrough

The [functional tests](../../tools-tests/digger-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/digger/ContributionFreshnessFunctionalTest.kt) exercise the Gradle tasks in a Git repository. `allContributionDataReflectsChangedLabel` verifies a setting change with the build cache disabled and compares with forced fresh output; `allContributionDataDoesNotRestoreStaleCachedOutput` removes the output and checks a cache-enabled rerun. `contributionTasksReflectNewCommitWithBuildCacheEnabled` checks both JSON outputs and `gitHead` after a commit, and `contributionTasksReflectTagAddedAtSameHead` checks both outputs after a tag change; both compare full output with forced execution. `contributionTasksExportOnEveryInvocation` checks that repeated exports produce two separate records with the changed label. These tests cover the local GitHub environment file contract, not a hosted Actions run.
