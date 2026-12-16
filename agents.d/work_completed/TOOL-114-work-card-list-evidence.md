# TOOL-114 — Make Work Cards list tests distinguish failure causes

**Work card protocol: 5**

## Goal

Prove that invalid statuses fail for the intended reason and that successful field reports exit cleanly.

## Flow

Supply status through a CLI flag, .work-cards or Gradle task option. Inspect the command outcome and diagnostic. Core takes a typed enum, so it cannot receive an unknown string.

## Constraints and acceptance evidence

With both directories present, ignoring pending must fail the test. A missing directory or unrelated TestKit exception must also fail it. A correct field report with a nonzero exit must fail the CLI spec. Check both platforms and TestKit.

## Outcome

Status rejection now runs only at string parsing boundaries. Both CLI field adapters require a successful exit before comparing reports. Production behavior is unchanged.

## Execution log

- [TOOL-112](TOOL-112-review-work-cards.md) found unrelated errors can satisfy the current failure assertion.
- Confirmed the shared numeric-order scenario ran on JVM and Node before removing the narrower direct core test.
- Temporary faults made the new tests fail on an ignored settings key, a missing directory, a successful Gradle invocation, an unrelated Gradle task error and correct field output with exit 1 in both CLI adapters. Restored all inputs.
- Clikt names --status only for flags. Both sources report “invalid choice: pending” on JVM and Node.

## Component map and test walkthrough

- CLI status — [unknownStatusFails](../../command-line-tools/work-cards-cli/src/commonTest/kotlin/com/zegreatrob/tools/workcards/cli/ListWorkCardsCliTest.kt) creates both directories and runs the packaged CLI via --status or the [settings adapter](../../command-line-tools/work-cards-cli/src/commonTest/kotlin/com/zegreatrob/tools/workcards/cli/ListWorkCardsSettingsFileCliTest.kt), which writes status alongside directory settings. Only a nonzero exit with the invalid choice on stderr passes.
- Gradle status — [unknownStatusFails](../../tools-tests/work-cards-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/workcards/ListWorkCardsFunctionalTest.kt) uses buildAndFail and requires both the card-status option and the pending enum conversion error. Runner exceptions propagate. The shared list adapter now reads failed build output only from UnexpectedBuildFailure.
- Core — [defaultsToActiveAndSortsByNumericCardNumber](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCardsTestSpec.kt) still compares the full report including titles and paths through the [typed adapter](../../tools-tests/work-cards-test/src/commonTest/kotlin/com/zegreatrob/tools/workcards/ListWorkCardsCoreSpecTest.kt). An unknown string would only test fixture conversion.
- Field reports — [fieldReportsCaptureFromLastMatchingLineInItsSection, lessThanExcludesBoundaryUnitsAndMissingValues and newestDatesFirstWithUnknownCompletionsLast](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCardFieldsTestSpec.kt) cover plain, filtered and ordered listings. The [flag](../../command-line-tools/work-cards-cli/src/commonTest/kotlin/com/zegreatrob/tools/workcards/cli/ListWorkCardFieldsCliTest.kt) and [settings](../../command-line-tools/work-cards-cli/src/commonTest/kotlin/com/zegreatrob/tools/workcards/cli/ListWorkCardFieldsSettingsFileCliTest.kt) adapters pass each successful result through [successfulReport](../../command-line-tools/work-cards-cli/src/commonTest/kotlin/com/zegreatrob/tools/workcards/cli/CliRun.kt) before the shared output comparison.
- Whole-change Testmints review confirmed the remaining failure helpers require diagnostics and the shared spec retains the deleted ordering assertions.
