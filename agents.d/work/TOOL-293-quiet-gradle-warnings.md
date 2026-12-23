# TOOL-293 — Keep warnings visible and results clean when Gradle runs quietly

**Work card protocol: 7**

## Goal

Let someone scripting our Gradle plugins with `-q` capture exactly the result from stdout and still see any warning. RoB treats `-q` output as an API surface. Today [TOOL-291](../work_completed/TOOL-291-warnings-as-errors.md) logs every plugin warning with `logger.warn`, so `-q` hides them all, including the shallow-checkout warnings that say a Digger or Work Cards report may be incomplete.

RoB chose one rule for every warning on 2026-12-23: under `-q`, warnings go to stderr. Classifying warnings by severity was considered and dropped as needless complexity.

Compatibility: no major change. Results, exit codes, defaults and `warningsAsErrors` stay the same. Normal runs keep `logger.warn`. CLIs already write warnings to stderr and stay unchanged. Callers who merge stderr into stdout, or treat any stderr output as failure, will notice the new lines.

## Flow

1. A caller runs a task quietly and captures the result, for example `./gradlew listWorkCards -q > cards.md`.
2. The plugin's one [warning channel](../context/TOOL_DESIGN.md#warnings) reports a warning. If Gradle shows warnings at the current log level, the channel uses `logger.warn`. If not, it logs the same `WARNING: <message>` line with `logger.error`, which Gradle sends to stderr. The level is read when the task runs, so configuration cache reuse follows the current invocation.
3. stdout holds only the result. stderr holds the warnings. With `warningsAsErrors` on, the build still fails and names each warning.

## Constraints and acceptance evidence

- For each plugin (Tagger, Digger, Work Cards, Certifier, GitHub Checks), run a task with a synthetic warning and capture stdout and stderr separately. Fingerprint's seam is `internal`, so an in-module test checks the level its channel chooses. TestKit's `output` merges them, so use separate writers. Under `-q`, stderr has the warning once and stdout has only the result, or nothing for tasks that print none. In a normal run the warning appears once, on stdout.
- Repeat one quiet run from a configuration cache entry stored by a normal run, so a stored log level would be caught.
- Every result-printing task whose channel can warn, plus `previousVersion` and `commitReport`, has a quiet run asserting its exact output. An exact match on TestKit's merged output counts, since it leaves no room for anything on either stream.
- Tagger's shipped `calculateVersion` warnings already go to stderr in their own format. Leave them for [TOOL-156](TOOL-156-january-major-removals.md#candidate-register). Its `tag` skip message keeps its text and follows the same rule as other warnings.

Evidence behind the choice, from Gradle 9.9.4 on 2026-12-23: `-q` hides `logger.warn`, Gradle's deprecation summary and the Problems API report link. Java compiler warnings, `logger.error` and `System.err` reach stderr under `-q`. Gradle has no convention of its own for nudging about warnings in quiet runs.

## Plan

1. Deliver the rule in all six plugins together with their stream tests, so quiet output behaves the same everywhere. Update the [warnings guideline](../context/TOOL_DESIGN.md#warnings) in the same change: it currently says `-q` hides warnings. State there that `-q` stdout is an API surface holding only the result.

## Execution log

- 2026-12-23 — RoB asked whether Gradle has a conventional quiet nudge, then chose stderr for all warnings under `-q` and asked for this card. RoB accepted that the release built from `f9cb6c98` hides plugin warnings under `-q` until this ships.
- 2026-12-23 — Tagger had no single warning channel: `tag` and `calculateVersion` logged separately, and `tag`'s skip message was a third call. One internal helper now owns the choice. Fingerprint and GitHub Checks channels take a Gradle `Logger` instead of a function, so a caller can no longer choose the stream.
- 2026-12-23 — The acceptance bullet first asked for an exact quiet run of every task that prints a result. It narrowed to tasks whose channel can warn, plus the two Tagger tasks that already ran quietly with loose assertions. The guides, `compareRelease` and `preparePublicationAudit` have no warning channel, so this change cannot alter their output.
- 2026-12-23 — Test harnesses that TOOL-291 moved to `--warn` run with `-q` again. The Tagger and Work Cards ones read the two streams separately instead of parsing merged text.
- 2026-12-23 — Fingerprint tests that compared the merged output of a quiet `compareProjectFingerprints` run failed, because aggregation's own warning now reaches stderr. The report on stdout was unchanged. They now capture stdout, as a script would. Outside callers who merge the streams will see the same difference.
