# TOOL-183 — Cancel a reverted commit’s version signal without rewriting history

**Work card protocol: 6**

## Goal

Let a maintainer explicitly withdraw the release impact of an unreleased commit when reverting it on a shared branch. Preserve the Git history and Digger’s contribution credit. Tagger and Digger should agree on which explicit version signals remain when they examine the same commits under the same conventions.

## Flow

1. Maintainers opt in via [revertRegex](../../docs/why-tagger.md#cancelling-a-version-bump-before-release) in shared or tool-specific settings, CLI or Gradle. The null default preserves ordinary classification. The full-message expression captures one full commitId. It can match Git’s generated sentence or a dedicated trailer.
2. Tagger calculate-version and calculateVersion resolve cancellation since the baseline before applying per-commit implicit patch and selecting the highest increment.
3. Digger current and all resolve each contribution window independently. Both commits retain full credit. Only version classification skips the target and masks its exact quoted subject on the revert.

## Outcome

RoB approved a minor opt-in feature. Leave automatic recognition off until a major release. A target must be an ancestor inside the window. Missing targets warn and preserve classification. Multiple matches, malformed captures, non-ancestors, duplicate cancellations and cancellation chains fail. Partial reverts should omit matching text. The declaration cannot prove the diff was reversed.

## Execution log

- 2026-12-20 — During [TOOL-182](../work_completed/TOOL-182-digger-tag-freshness.md), restoring the old behavior in the working tree left Tagger calculating 6.0.0-SNAPSHOT until the unpushed major commit was replaced. This was not a committed revert experiment. RoB proposed explicit cancellation for reverts and raised Digger parity. [TOOL-80](../work_completed/TOOL-80-commit-classification-parity.md) shared classification, but both tools still aggregate independently.
- 2026-12-21 — Git’s generated subject can repeat a marker, and its “This reverts commit …” sentence can appear verbatim in a discussion. In local `git interpret-trailers --parse` probes, neither the generated sentence nor a blockquoted example produced a trailer. A final Tagger-Reverts line alongside Co-authored-by did. A pasted unquoted footer would still count. Reserving that footer would let maintainers keep ordinary and partial reverts unchanged.
- Both tools already receive full IDs, parents and messages from [GitAdapter](../../tools/git-adapter/src/commonMain/kotlin/com/zegreatrob/tools/adapter/git/GitAdapter.kt). Digger current and all call the same aggregation once per window. Parent traversal within that window can distinguish a prior ancestor from a sibling on a merged branch without relying on timestamps or extra Git processes. Tagger applies implicit patch per unclassified commit, so treating a cancelled target as unclassified could introduce a patch. Digger distinguishes explicit None from an absent signal.
- RoB requested configurable recognition of Git’s message and a null default, then confirmed the scope, warning policy and minor release in the TOOL-183 discussion. An exact subject comparison keeps intentional markers outside the quotation. Independent review (~50 seconds, token usage unavailable) led to preserving the Revert prefix for custom patterns and naming malformed regexes on Node.
- Whole-change and TestMints review separated cancellation from credit, checked the disabled path and rechecked the two review fixes. IDEA inspected the guides. No new external links. Shared adapter scenarios use local Git without waits, with invalid combinations tested directly in core.

## Component map and test walkthrough

- Tagger and Digger settings and generated schemas carry the same optional pattern. [CalculateVersionCommandTest](../../command-line-tools/tagger-cli/src/commonTest/kotlin/com/zegreatrob/tools/tagger/cli/CalculateVersionCommandTest.kt) invalidRevertPatternNamesTheOption catches a raw JS regex error escaping the CLI.
- Tagger [increment selection](../../tools/tagger-core/src/commonMain/kotlin/com/zegreatrob/tools/tagger/core/ChangeType.kt) skips cancelled messages before fallback. [CalculateVersionConventionFileTestSpec](../../tools-tests/tagger-test/src/commonMain/kotlin/com/zegreatrob/tools/tagger/CalculateVersionConventionFileTestSpec.kt) defaultNullRevertPatternKeepsMajorEvenWhenNoneRevertNamesIt and sharedRevertPatternCancelsMajorAndItsQuotedMarkerLeavingMinor exercise stable 2.0.0 and 1.3.0 via CLI and Gradle. [VersionIncrementTest](../../tools/tagger-core/src/commonTest/kotlin/com/zegreatrob/tools/tagger/core/VersionIncrementTest.kt) onlyAnUnmarkedRevertGetsImplicitPatchAfterCancellation checks both settings and explicit None.
- Digger [aggregation](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/Contribution.kt) retains original metadata. [CurrentContributionTestSpec](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/CurrentContributionTestSpec.kt) sharedRevertCancelsOnlyTheVersionSignalKeepingAllCredit checks Minor, authors, stories, count, endpoints and ease. [AllContributionTestSpec](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/AllContributionTestSpec.kt) replaysCancellationAndWarnsWhenALaterRevertTargetsARelease verifies tagged replay and ordinary classification with a warning in the next window.
- Both use [VersionMessages](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/VersionMessages.kt) for in-window parent traversal, diagnostics and version-only masking. [RevertTest](../../tools-tests/digger-core-test/src/commonTest/kotlin/com/zegreatrob/tools/digger/RevertTest.kt) rejectsInvalidInstructionsWithTheOffendingCommitAndReason checks each conflict. keepsIntentionalMarkersOutsideTheQuotedOriginalAndUnrelatedMajorChanges distinguishes Patch, Major and None. customPatchPatternCanMatchTheRevertPrefixOutsideTheCopiedSubject and anUnmarkedRevertLeavesNoExplicitSignal distinguish a configured prefix from no marker.
