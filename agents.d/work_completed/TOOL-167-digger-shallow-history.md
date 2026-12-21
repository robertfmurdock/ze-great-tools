# TOOL-167 — Alert release analysts to shallow Digger history

**Work card protocol: 6**

## Goal

Give analysts a chance to recover missing history before assigning credit. [TOOL-158](TOOL-158-assess-digger.md) found that a successful report could omit an author and two stories at the same release tip.

## Flow and component map

1. **CLI and Gradle.** Current and all use [DiggerCoreFactory](../../command-line-tools/digger-cli/src/commonMain/kotlin/com/zegreatrob/tools/digger/cli/DiggerCoreFactory.kt) or [DiggerExtension](../../tools/digger-plugin/src/main/kotlin/com/zegreatrob/tools/digger/DiggerExtension.kt). Each supplies a warning callback independent of command tracing. The CLI writes to stderr. The extension logs at quiet level for tasks and direct calls. gitHead still reads only HEAD.
2. **Report.** [DiggerCore](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/DiggerCore.kt) selects tags with `matchingTags()`. Current and all each call `warnIfShallow()` once before reading commits, even without matching tags. Both use `contribution()` to apply the label and release metadata. Only confirmed shallow history triggers the warning about omitted stories and credits. Fetch full history and tags and rerun. Digger never fetches on the analyst’s behalf. Verify the intended range separately because even full history can lack tags.
3. **Git.** [GitAdapter](../../tools/git-adapter/src/commonMain/kotlin/com/zegreatrob/tools/adapter/git/GitAdapter.kt) traces the local probe through its usual runner. [repositoryDepth](../../tools/git-adapter/src/commonMain/kotlin/com/zegreatrob/tools/adapter/git/RepositoryDepth.kt) shares the observation with [Work Cards](TOOL-170-work-cards-shallow-history.md). Failed or unexpected output stays indeterminate. Silence makes no completeness claim.

## Outcome

RoB approved one extra Git call per report and a warning on confirmed shallow history on the current major. No new setting, migration, change to report data or [major removal](../work/TOOL-156-january-major-removals.md).

## Execution log

- 2026-12-20 — Existing fixtures had complete history. A depth-one file URL clone at the second annotated tag produced valid partial JSON. Fetching recovered the hidden story and co-author, but the initial JVM warning list was empty.
- 2026-12-20 — The first Linux package warned on Git 2.47.3 but missed a shallow clone on 2.39.5. That version rejected the Work Cards global flag `--no-lazy-fetch` while plain `git rev-parse --is-shallow-repository` returned true. Kept the guarded Work Cards invocation and used plain rev-parse in Digger without a fallback call.
- 2026-12-20 — Verified success JSON and a separate stderr warning for both reports on JVM, Node, macOS ARM64 and Linux x64. Built native archives with local fixture version 5.11.1. Ran Linux under Docker with Git 2.39.5 and 2.47.3 and macOS with Git 2.56.1. Native debug symbol generation warned about Kotlin cache objects. Archive tests passed.
- 2026-12-20 — Whole-change and Testmints review retained the real clone and fetch to expose stale output at unchanged HEAD. Reused the existing trace and untagged scenarios. Keeping the warning in the common report path covers direct calls and avoids duplicate task diagnostics.

- 2026-12-20 — Reopened after review of `7523f823`. RoB requested stronger tracing and JSON stream checks and separate ownership of the warning and tag filter. Reused existing scenarios. The two JVM JSON cases took 0.45 s combined and the current trace took 0.15 s in a focused suite run. Testmints review found the old current adapter passed a global flag to a subcommand. The usage error mentioned `<git-repo>`, satisfying its substring check without running Git.
- 2026-12-20 — Rechecked both report paths. Moving the warning to stdout temporarily broke both CLI tests. The refactor preserves Git call order and leaves Gradle logging and the CLI warning callback unchanged.

## Test walkthrough

1. **CLI and Gradle.** The [current](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/CurrentContributionTestSpec.kt) and [all](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/AllContributionTestSpec.kt) specs run `shallowReleaseWarnsOnceUntilFetchingHistoryRestoresStoryAndCredit` through CLI and quiet TestKit tasks. Direct extension calls against a shallow clone each logged once under -q alongside gitHead. JVM and Node still failed outside a repository. Existing contribution freshness tests cover environment export.
   - [Current](../../command-line-tools/digger-cli/src/commonTest/kotlin/com/zegreatrob/tools/digger/cli/CurrentContributionDataTest.kt) and [all](../../command-line-tools/digger-cli/src/commonTest/kotlin/com/zegreatrob/tools/digger/cli/AllContributionDataTest.kt) run `shallowJsonReportKeepsWarningOnStderrAndPartialDataOnStdout` through the root command. Marking the second commit as the shallow boundary leaves one visible commit. [The shared assertion](../../command-line-tools/digger-cli/src/commonTest/kotlin/com/zegreatrob/tools/digger/cli/ShallowJsonReport.kt) checks exit status, a single stderr warning and success JSON parsed from stdout. Each test checks the one-commit result in its own response shape.
2. **Report.** [verifyReleaseRecovery](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/ShallowRelease.kt) checks the visible tip story and absent Ada address, one exact warning, then both stories and Ada’s address at v2 without warning after fetching. A stale report fails recovery. A repeated warning fails the exact list. Both `withShowCommandsDisabledDoesNotLogGitCommandsToOutput` cases also reject warnings on full untagged history.
3. **Git.** `tracingCurrentReportShowsOneDepthProbeAndReturnsTheCommit` requires the exact depth command once and a parsed one-commit report. With the old adapter it saw zero probes and no report. `linearHistoryUsesOneTagListingOneDepthProbeAndOneLog` checks both ranges and the trace. Compared with [TOOL-133](TOOL-133-digger-full-history-git-calls.md), linear all goes from two to three calls. At 395741fe the local JVM trace showed four for all including one merge range, and four for current including HEAD. The extra probe is independent of tag count.
