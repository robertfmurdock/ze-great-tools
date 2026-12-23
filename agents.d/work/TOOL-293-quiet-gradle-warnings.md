# TOOL-293 — Keep warnings visible and results clean when Gradle runs quietly

**Work card protocol: 7**

## Goal

Let someone scripting our Gradle plugins with `-q` capture exactly the result from stdout and still see any warning. RoB treats `-q` output as an API surface. Today [TOOL-291](../work_completed/TOOL-291-warnings-as-errors.md) logs every plugin warning with `logger.warn`, so `-q` hides them all, including the shallow-checkout warnings that say a Digger or Work Cards report may be incomplete.

RoB chose one rule for every warning on 2026-12-23: under `-q`, warnings go to stderr. Classifying warnings by severity was considered and dropped as needless complexity.

Compatibility: no major change. Results, exit codes, defaults and `warningsAsErrors` stay the same. Normal runs keep `logger.warn`. CLIs already write warnings to stderr and stay unchanged. Callers who merge stderr into stdout, or treat any stderr output as failure, will notice the new lines.

## Flow

1. A caller runs a task quietly and captures the result, for example `./gradlew listWorkCards -q > cards.md`.
2. The plugin's one [warning channel](../context/TOOL_DESIGN.md#warnings) reports a warning. If Gradle shows warnings at the current log level, the channel uses `logger.warn`. If not, it writes the same `WARNING: <message>` line to stderr. The level is read when the task runs, so configuration cache reuse follows the current invocation.
3. stdout holds only the result. stderr holds the warnings. With `warningsAsErrors` on, the build still fails and names each warning.

## Constraints and acceptance evidence

- For each plugin (Tagger, Digger, Work Cards, Fingerprint, Certifier, GitHub Checks), run a task with a synthetic warning and capture stdout and stderr separately. TestKit's `output` merges them, so use separate writers. Under `-q`, stderr has the warning once and stdout has only the result, or nothing for tasks that print none. In a normal run the warning appears once, on stdout.
- Repeat one quiet run from a configuration cache entry stored by a normal run, so a stored log level would be caught.
- Every task that prints a result has a quiet run asserting its exact stdout. `quietRunPrintsOnlyTheResultYetAnEscalatedFailureNamesTheWarning` in [WarningsAsErrorsFunctionalTest](../../tools-tests/work-cards-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/workcards/WarningsAsErrorsFunctionalTest.kt) covers one Work Cards task on merged output. Extend that test rather than adding a parallel one.
- Tagger's shipped `calculateVersion` warnings already go to stderr in their own format. Leave them for [TOOL-156](TOOL-156-january-major-removals.md#candidate-register).

Evidence behind the choice, from Gradle 9.9.4 on 2026-12-23: `-q` hides `logger.warn`, Gradle's deprecation summary and the Problems API report link. Java compiler warnings, `logger.error` and `System.err` reach stderr under `-q`. Gradle has no convention of its own for nudging about warnings in quiet runs.

## Plan

1. Deliver the rule in all six plugins together with their stream tests, so quiet output behaves the same everywhere. Update the [warnings guideline](../context/TOOL_DESIGN.md#warnings) in the same change: it currently says `-q` hides warnings. State there that `-q` stdout is an API surface holding only the result.

## Execution log

- 2026-12-23 — RoB asked whether Gradle has a conventional quiet nudge, then chose stderr for all warnings under `-q` and asked for this card. RoB accepted that the release built from `f9cb6c98` hides plugin warnings under `-q` until this ships.
