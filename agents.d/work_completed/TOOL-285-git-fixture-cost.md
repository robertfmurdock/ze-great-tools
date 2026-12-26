# TOOL-285 — Reduce Git process launches in shared repository fixtures

**Work card protocol: 8**

## Goal

Contributors running shared Tagger and Digger scenarios get faster feedback while retaining real Git behavior, independent working directories and the same adapter coverage.

## Flow

The [Tagger convention scenarios](../../tools-tests/tagger-test/src/commonMain/kotlin/com/zegreatrob/tools/tagger/CalculateVersionConventionFileTestSpec.kt) arrange history through [GitHelper](../../tools/git-test/src/commonMain/kotlin/com/zegreatrob/tools/test/git/GitHelper.kt). Initialization writes commits, tags the first when requested, checks the branch once and normally sets up a remote. Each adapter then exercises the command against that repository. Callers that need a commit ref still use `addCommitWithMessage`. Digger’s two reports build local histories for regex overrides and explicit verification opt-outs, then run the same CLI and Gradle adapters.

## Constraints and acceptance evidence

- Compare Git operations for identical fixture histories and repeat representative warm JVM and Node suites with the same filters and concurrency. Record timings and case counts. Separate setup savings from compiler and TestKit work.
- Preserve commit and tag identities visible to assertions, branch behavior under different Git defaults, upstream tracking, detached heads, explicit remote pushes and isolation from user configuration. Keep shared helper contracts for callers that use returned refs.


## Execution log

- 2026-12-23 — The two CalculateVersion command classes took about 31 seconds on JVM and 27 seconds on Node during a concurrent rerun. These totals include exercising the CLI. The setup share remains unmeasured.
- 2026-12-25 — Implementation notes. [GitAdapter](../../tools/git-adapter/src/commonMain/kotlin/com/zegreatrob/tools/adapter/git/GitAdapter.kt) starts one process per `show` and `status`. The three-commit convention fixture discards three `show HEAD` results and reads the branch twice. The two-commit bare-origin fixture in `trackingRelease` discards two and reads the branch twice. Existing tests pass with this extra work. A failing process-count assertion would need instrumentation in the helper and would constrain its implementation. Compare these call paths and rerun the behavioral tests instead.
- 2026-12-25 — Initialization now skips one lookup per commit and one status call per remote. `sharedRevertPatternCancelsMajorAndItsQuotedMarkerLeavingMinor` saves four launches and still calculates 1.3.0. [`movementDuringAnnotatedTagCreationLeavesBothTagsOnVerifiedCommit`](../../command-line-tools/tagger-cli/src/commonTest/kotlin/com/zegreatrob/tools/tagger/cli/TagCommandTest.kt) saves three and checks the original commit's tag in both repositories after HEAD moves. Checkout failures propagate. A blank branch still falls back to master. No alternate Git default was forced.
- 2026-12-25 — Matched warm Tagger CLI `jvmTest` and `jsNodeTest` runs together with `--max-workers=2`, each with `--tests '*CalculateVersionCommand*' --tests '*TagCommandTest*' --rerun`. All 169 cases per target passed before and after. XML class sums for the 132 calculation cases fell from 25.840 to 21.253 s JVM and 22.137 to 18.060 s Node. The 37 tag cases took 12.557 then 12.776 s JVM and 9.638 then 10.565 s Node. Totals include CLI execution and exclude compilation and TestKit. Concurrent builds and different start offsets limit timing claims. A further run overlapped another Tagger task and included a new red case, so its results were excluded.
- 2026-12-25 — Digger CLI AllContributionDataTest passed 37 cases each on JVM and Node. [`replaysCancellationAndWarnsWhenALaterRevertTargetsARelease`](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/AllContributionTestSpec.kt) uses returned commit IDs in revert messages and checks the release windows and the specific ID in the warning.
- **Independent review** — The coordinator and Checks implementer reviewed the helper, including the branch selected before remote setup and the returned commit ID that Digger uses. No further changes. Retain the remote for the two revert scenarios that explicitly fetch after another commit.
- 2026-12-25 — Compared two consecutive runs on `38c9e090` and two after changing only Digger setup. Selected `canReplace*` and `freshTagsSet*` in both ContributionDataTest classes (JVM and Node) and ContributionFunctionalTest classes (TestKit), with `--rerun --max-workers=2` together. Each suite kept 16 cases. Sums of XML class times in seconds follow. These include adapter work and TestKit startup when applicable, exclude compilation and are not wall time. The Node reporter assigned 0.001 s to one entire class, so use process counts rather than its timing for savings.

| Suite | Before | After |
| --- | --- | --- |
| JVM | 2.813, 2.762 | 1.972, 1.863 |
| Node | 1.269, 1.230 | 0.513, 0.577 |
| TestKit | 6.457, 6.262 | 5.526, 5.451 |

- Reran the 16 JVM cases and the Tagger conflict and movement cases with `GIT_TEST_DEFAULT_INITIAL_BRANCH_NAME=main`. They passed. The initial branch before fixture normalization was not separately observed.

## Outcome

[GitHelper](../../tools/git-test/src/commonMain/kotlin/com/zegreatrob/tools/test/git/GitHelper.kt) in `59da16c6` saves a lookup per initial commit and a branch query per remote. The [all](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/AllContributionTestSpec.kt) and [current](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/CurrentContributionTestSpec.kt) specs each skip remote add, fetch and upstream setup in eight local histories. That removes 48 launches per suite by inspection. The shared remote default remains available for other callers. No production changes.

**Independent review** — The Checks agent reviewed both final specs against `38c9e090` and found no changes to histories, paths or assertions. The review took about 40 seconds. Token counts unavailable. It prompted a [migration note](../work/TOOL-156-january-major-removals.md#digger-release-tag-verification) for when omitted verification starts requiring a publisher. No test changes after review.

## Component map and test walkthrough

- Current and all reports still exercise the real adapters against fresh Git directories. Each private `initializeLocalHistory` passes its spec's project files, ordered commits and `remoteUrl = null` to GitHelper. Keeping those two short calls private avoids changing the inherited fixture used to test multiple remotes.
- In both specs `canReplaceMajorRegex`, `canReplaceMinorRegex`, `canReplacePatchRegex` and `canReplaceNoneRegex` assert the corresponding release levels. `canReplaceStoryRegex` extracts CowDog-99 and `canReplaceEaseRegex` extracts 4. The same real messages distinguish each custom rule. `freshTagsSetInTheSettingsFileDoesNotWarnOfTheDefaultChange` and `freshTagsSetInTheAdapterDoesNotWarnOfTheDefaultChange` require successful reports and zero omission warnings. Their omitted-setting controls still expect one warning.
- Retain remote setup for verified history, shallow clones, publisher choice, command tracing and Tagger calculations. The earlier shared fixture examples in the execution log check commit IDs, calculated versions and movement during a push. The local cases remove discarded work without changing which reports or assertions run.
