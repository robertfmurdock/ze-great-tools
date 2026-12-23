# TOOL-293 — Keep warnings visible and results clean when Gradle runs quietly

**Work card protocol: 7**

## Goal

Let someone scripting our Gradle plugins with `-q` capture exactly the result from stdout and still see any warning. RoB treats `-q` output as an API surface. Today [TOOL-291](TOOL-291-warnings-as-errors.md) logs every plugin warning with `logger.warn`, so `-q` hides them all, including the shallow-checkout warnings that say a Digger or Work Cards report may be incomplete.

RoB chose one rule for every warning on 2026-12-23: under `-q`, warnings go to stderr. Classifying warnings by severity was considered and dropped as needless complexity.

Compatibility: no major change. Results, exit codes, defaults and `warningsAsErrors` stay the same. Normal runs keep `logger.warn`. CLIs already write warnings to stderr and stay unchanged. Callers who merge stderr into stdout, or treat any stderr output as failure, will notice the new lines.

## Flow

1. A caller runs a task quietly and captures the result, for example `./gradlew listWorkCards -q > cards.md`.
2. The plugin's one [warning channel](../context/TOOL_DESIGN.md#warnings) reports a warning. If Gradle shows warnings at the current log level, the channel uses `logger.warn`. If not, it logs the same `WARNING: <message>` line with `logger.error`, which Gradle sends to stderr. The level is read when the task runs, so configuration cache reuse follows the current invocation.
3. stdout holds only the result. stderr holds the warnings. With `warningsAsErrors` on, the build still fails and names each warning.

## Constraints and acceptance evidence

- For each plugin (Tagger, Digger, Work Cards, Certifier, GitHub Checks), run a task with a synthetic warning and capture stdout and stderr separately. TestKit's `output` merges them, so use separate writers. Under `-q`, stderr has the warning once and stdout has only the result, or nothing for tasks that print none. In a normal run the warning appears once, on stdout. Fingerprint's seam is `internal`, so an in-module test checks the level its channel chooses.
- Repeat one quiet run from a configuration cache entry stored by a normal run, so a stored log level would be caught.
- Every result-printing task whose channel can warn, plus `previousVersion` and `commitReport`, has a quiet run asserting its exact output. An exact match on TestKit's merged output counts, since it leaves no room for anything on either stream.
- Tagger's shipped `calculateVersion` warnings already go to stderr in their own format. Leave them for [TOOL-156](../work/TOOL-156-january-major-removals.md#candidate-register). Its `tag` skip message keeps its text and follows the same rule as other warnings.

Evidence behind the choice, from Gradle 9.9.4 on 2026-12-23: `-q` hides `logger.warn`, Gradle's deprecation summary and the Problems API report link. Java compiler warnings, `logger.error` and `System.err` reach stderr under `-q`. Gradle has no convention of its own for nudging about warnings in quiet runs.

## Outcome

A script can capture any plugin's `-q` stdout as the result and read its warnings on stderr. Delivered in "Send Gradle plugin warnings to stderr in quiet runs". The [warnings guideline](../context/TOOL_DESIGN.md#warnings) owns the rule for the next plugin.

## Component map

1. **Raising a warning.** Tasks and extensions raise warnings as before. None of them picks a level.
2. **Choosing the stream.** One channel per plugin reads the log level as it reports each warning: [WorkCardsTask](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/WorkCardsTask.kt), [DiggerExtension](../../tools/digger-plugin/src/main/kotlin/com/zegreatrob/tools/digger/DiggerExtension.kt), [InstallCertificate](../../tools/certifier-plugin/src/main/kotlin/com/zegreatrob/tools/certifier/InstallCertificate.kt), [FingerprintWarnings](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/FingerprintWarnings.kt), [ChecksWarnings](../../tools/github-checks-plugin/src/main/kotlin/com/zegreatrob/tools/checks/ChecksWarnings.kt) and Tagger's new [reportWarning](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/tagger/Warnings.kt), which `tag` and `calculateVersion` share.
3. **Delivering it.** Gradle sends `warn` to stdout and `error` to stderr.

## Test walkthrough

- **A script captures a result.** `quietRunReusingANormalRunsConfigurationMovesTheWarningToStderrAndPrintsOnlyTheResult` in [WarningsAsErrorsFunctionalTest](../../tools-tests/work-cards-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/workcards/WarningsAsErrorsFunctionalTest.kt) compares both streams exactly. The build script prints while it is configured, so a run that didn't reuse the cache would fail. A log level stored at configuration time fails here and in Digger's `quietReportsReusingANormalRunsConfigurationWriteTheirDataAndWarnOnlyOnStderr` in [WarningsAsErrorsChannelTest](../../tools-tests/digger-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/digger/WarningsAsErrorsChannelTest.kt).
- **An escalated quiet run still names its warning.** `quietEscalatedFailureNamesTheWarningOnStderrAndPrintsNoResult`, in the same Work Cards suite.
- **Every other plugin follows the log level.** A normal and a quiet test each in [CalculateVersionFunctionalTest](../../tools-tests/tagger-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/tagger/CalculateVersionFunctionalTest.kt), [TagFunctionalTest](../../tools-tests/tagger-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/tagger/TagFunctionalTest.kt), [CertifierPluginFunctionalTest](../../tools/certifier-plugin/src/functionalTest/kotlin/com/zegreatrob/certifier/functional/CertifierPluginFunctionalTest.kt) and [ChecksTest](../../tools/github-checks-plugin/src/test/kotlin/com/zegreatrob/tools/checks/ChecksTest.kt). The quiet tag and certificate tests also check that the work happened. Always using `warn` failed every quiet test, and always using `error` failed every normal one.
- **Fingerprint.** [FingerprintWarningsTest](../../tools/fingerprint-plugin/src/test/kotlin/com/zegreatrob/tools/fingerprint/FingerprintWarningsTest.kt) checks the level its channel chooses.
- **Tagger's skip message.** `skippingATagOffTheReleaseBranchIsReportedOnStderrWhenQuiet` belongs to that message and goes away with it.

Native specs ran on Apple silicon with `-PnativeCli=macosArm64`: 664 tests, no failures.

## Remaining evidence gaps

- CI hasn't run this change, and the Linux native CLIs weren't run.
- No quiet test reuses the configuration cache for Tagger, Certifier or GitHub Checks, so one of them storing the level would go unnoticed.
- Digger's `withShowCommandsDisabledDoesNotLogGitCommandsToOutput` specs cannot fail through Gradle, because `-q` hides those commands whatever the setting. This predates the change.
- An earlier version of a Work Cards test failed once under load. It edited the build script between back-to-back runs, which can miss the edit. That cause is likely, not proven. The delivered tests don't edit between runs, and three forced rounds of the changed suites passed.

## Execution log

- 2026-12-23 — RoB asked whether Gradle has a conventional quiet nudge, then chose stderr for all warnings under `-q` and asked for this card. RoB accepted that the release built from `f9cb6c98` hides plugin warnings under `-q` until this ships.
- 2026-12-23 — Tagger had no single warning channel: `tag` and `calculateVersion` logged separately, and `tag`'s skip message was a third call. One internal helper now owns the choice. Fingerprint and GitHub Checks channels take a Gradle `Logger` instead of a function, so a caller can no longer choose the stream.
- 2026-12-23 — The acceptance bullet first asked for an exact quiet run of every task that prints a result. It narrowed to tasks whose channel can warn, plus the two Tagger tasks that already ran quietly with loose assertions. The guides, `compareRelease` and `preparePublicationAudit` have no warning channel, so this change cannot alter their output.
- 2026-12-23 — Test harnesses that TOOL-291 moved to `--warn` run with `-q` again. The Tagger and Work Cards ones read the two streams separately instead of parsing merged text.
- 2026-12-23 — Fingerprint tests that compared the merged output of a quiet `compareProjectFingerprints` run failed, because aggregation's own warning now reaches stderr. The report on stdout was unchanged. They now capture stdout, as a script would. Outside callers who merge the streams will see the same difference.
- 2026-12-23 — Closeout. The main-session review of the whole diff found no further change. Four test modules each keep a few lines for capturing the two streams, since they share no JVM test module.
