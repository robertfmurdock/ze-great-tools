# TOOL-170 — Explain unknown work card dates in shallow clones

**Work card protocol: 6**

## Goal

A contributor looking for recently completed work can tell when a shallow checkout prevents chronological ordering and how to recover. [TOOL-159](../work_completed/TOOL-159-assess-work-cards.md#ordering-migration-and-failure) saw TOOL-1 and TOOL-2 first with `entered unknown` in a depth-one clone. The labels protect against invented dates but leave the cause unexplained. RoB decides whether the extra diagnostic is acceptable on the current major.

## Flow

1. Run `work-cards list --status archived --sort entered` or `./gradlew listWorkCards --card-status=archived --sort=entered -q --console=plain`. Apply the same rule to settings and task properties, `created` and legacy `--completion=git`.
2. When the selected cards require Git dates, reuse the existing `git rev-parse --is-shallow-repository` result. Share the observation through the [Git adapter](../../tools/git-adapter) with [TOOL-167](TOOL-167-digger-shallow-history.md). Distinguish shallow, full and indeterminate. Each tool owns the consequences and recovery text.
3. For confirmed shallow history, Work Cards core signals once per listing. CLI writes to stderr and Gradle logs a warning visible under quiet execution. Example for entry order — “This checkout is shallow. Archive entry dates are unknown. Fetch full history and rerun, or sort by a recorded date field if your project has one.” Match the wording to the requested event and status.
4. Keep the successful report, unknown labels, deterministic order and Markdown or rendered output unchanged. Never fetch automatically or silently substitute another date source.

## Constraints and acceptance evidence

- Extend [shallowHistoryWarnsOncePerGitListingUntilFullHistoryReturns](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCardFieldsTestSpec.kt) or its shared fixture. Today the assertion covers unknown rows only. First demonstrate the missing explanation. Use two archived cards whose entry order differs from ID order in a depth-one clone. Require one warning per Git-backed report, intact output and success. Restore full history in the fixture and verify actual chronology returns without warning.
- Check both [status history](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/CardHistory.kt) and [legacy archive paths](https://github.com/robertfmurdock/ze-great-tools/blob/5.31.0/tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ArchiveHistory.kt). Preserve existing Git safeguards and command counts. ID and recorded field sorts remain Git-free. Empty selections and legacy active-only lists need no shallow warning. Failed probes and ambiguous IDs must never be diagnosed as shallow from missing dates alone.
- Verify diagnostic routing and report output through Gradle/JVM and CLI JVM, installed npm/Node, Linux x64 and local macOS ARM64. Include redirected Markdown and rendered CLI output. Document recovery in both guides. No new option, default change or migration planned. If output compatibility requires a break, defer it to [TOOL-156](../work/TOOL-156-january-major-removals.md).

## Outcome

Work Cards explains missing Git dates once per affected report. Both guides describe recovery. The request to work on TOOL-170 was taken as acceptance of the additive diagnostic on this major. No Digger behavior changed.

## Execution log

- 2026-12-20 — RoB requested this proposal after identifying the parallel with Digger. Implementation remained open.
- 2026-12-20 — The original shallow fixture checked rows only. With two cards and captured diagnostics the rows passed and all three warning lists were empty. Centralized the existing probe ahead of both readers. A failed probe stays silent. Git tracing in a depth-one local clone showed two probes total for creation and legacy completion alongside ID, recorded field, filtered-empty and legacy active-only controls. After fetching full history the listing ran one probe and one log, with TOOL-162 first and no warning.
- 2026-12-20 — Reviewed the complete change for ownership, simplicity, correctness and Testmints sensitivity. Kept warning routing outside Markdown rendering and the shallow decision outside both history readers. IDEA reported no guide problems or formatting changes. No external links changed.

## Component map and test walkthrough

1. [CLI](../../command-line-tools/work-cards-cli/src/commonMain/kotlin/com/zegreatrob/tools/workcards/cli/ListWorkCards.kt) flags and settings pass the resolved selector and stderr callback to core. [Gradle](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/ListWorkCardsTask.kt) supplies task properties and a labeled quiet log line so `-q` retains the warning. [exportedExamplesTraceLatestArchiveEntryToActiveWorkInBothDirections](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/RecentWorkSkillTestSpec.kt) checks the three unknown bullet rows independently of Gradle log lines.
2. [Listing](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCards.kt) filters before [ordering](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/CompletionOrder.kt) selects eligible cards. Only nonempty Git selections use [repositoryDepth](../../tools/git-adapter/src/commonMain/kotlin/com/zegreatrob/tools/adapter/git/RepositoryDepth.kt). Only full history reaches the existing log readers. Only confirmed shallow history triggers the event-specific callback.
3. [shallowHistoryWarnsOncePerGitListingUntilFullHistoryReturns](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCardFieldsTestSpec.kt) compares exact warning lists and unknown rows for completion, creation and entry. Removing the shallow boundary puts newer CPL-2 before CPL-1 and clears the warning. Checked through core, quiet TestKit, JVM, installed npm, Linux x64 under Docker and local macOS ARM64. Also checked rendered stdout separately from stderr in a depth-one clone on all four CLIs.
