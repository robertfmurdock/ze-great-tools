# TOOL-318 — Return the commits behind a Digger contribution on request

**Work card protocol: 8**

## Goal

Let an agent trace a contribution to every included commit without reconstructing Git ranges. Keep ordinary summaries compact and existing Kotlin and JSON callers compatible. Incubate on the current major with no default switch or removal in [TOOL-156](../work/TOOL-156-january-major-removals.md).

## Flow

Request commit evidence with a current or historical report. Digger uses the same selected commits as its summary and returns ordered full IDs per contribution. Use Git for individual diffs, trailers and impact claims. No need for a new range selector.

## Constraints and acceptance evidence

- Verify a multi-commit window with a middle commit that cannot be recovered from the endpoints, adjacent tags, merge history and an empty window. Compare membership to independent Git evidence and reconcile count and ordering. Do not expose messages or addresses through the option.
- Exercise CLI JVM and Node, Gradle and any affected supported readers and writers. Verify unchanged default payloads and old inputs. Align schema, examples and help with actual output.

## Outcome

Use [CLI commit evidence](../../command-line-tools/digger-cli/README.md#read-one-release) or [Gradle report options](../../tools/digger-plugin/README.md#read-one-release) to request `commitIds`. The option defaults off. There is no extra Git query. An unrequested list remains absent in JSON.

**Independent review** — The discovery agent reviewed cross-version linkage, selection, projections and Gradle wiring. It identified an older plugin constructor call. [previousPluginCanConstructTheReportReader](../../tools-tests/digger-core-test/src/jvmTest/kotlin/com/zegreatrob/tools/digger/core/DiggerPluginCompatibilityTest.kt) reproduced NoSuchMethodException and passed after preserving the original signature. The compatibility fix and help clarification followed the review. Endpoint-only or reversed lists are plausible mistakes. The merge specifications compare all seven IDs with independent Git output in order and check a separate one-commit release.

## Component map

The [CLI](../../command-line-tools/digger-cli/src/commonMain/kotlin/com/zegreatrob/tools/digger/cli/ContributionCommand.kt) and [extension](../../tools/digger-plugin/src/main/kotlin/com/zegreatrob/tools/digger/DiggerExtension.kt) resolve explicit overrides and file defaults. [DiggerCore](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/DiggerCore.kt) maps the exact summary commits to IDs only when requested. The [codec](../../tools/digger-json/src/commonMain/kotlin/com/zegreatrob/tools/digger/json/ContributionDataJson.kt) preserves the nullable list.

## Test walkthrough

- `willCountBothMergesAndAllFiveCommitsAcrossNestedBranches` in [current](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/CurrentContributionTestSpec.kt) and [all](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/AllContributionTestSpec.kt) compares `git rev-list` with the packaged shape across JVM, Node and Gradle. The first run got null instead of seven IDs. Existing no-option examples still compare complete summaries. Aliases at one commit form one window, so no empty duplicate is emitted.
- [namedReleaseMatchesItsHistoryEntryAndReadsOnlyThatLogRange](../../command-line-tools/digger-cli/src/commonTest/kotlin/com/zegreatrob/tools/digger/cli/AllContributionDataTest.kt) overrides disabled file settings and reconciles named and historical evidence. [canRoundTripListSuccessfully](../../tools-tests/digger-json-test/src/commonTest/kotlin/com/zegreatrob/tools/digger/json/ContributionParserTest.kt) retains a middle ID and a summary without a list.

## Execution log

- 2026-12-28 — The original log mentioned a README mismatch. Recheck current examples before treating that historical note as a live defect.
- 2026-12-28 — The current CLI README no longer had the [old commits array mismatch](../digger-dogfooding.md#commit-evidence-in-a-contribution). Documented IDs and how to inspect individual changes instead.
