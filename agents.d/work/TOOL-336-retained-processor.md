# TOOL-336 — Verify a retained plugin uses the advanced processor

**Work card protocol: 8**

## Goal

Catch stale generated processor requests in ordinary Fingerprint verification even when the publication plan selects the right versions.

## Flow

A clean consumer applies the same Action plugin before and after a library-only release. Compile and run the generated output against each umbrella.

## Constraints and acceptance evidence

Reuse the composite [generated request](../../tools/fingerprint-plugin/src/functionalTest/resources/composite/plugin.gradle.kts) and isolated consumer with local staging. Advance the processor, then plan from the resulting release record and change only the library. Check that only library and umbrella advance on the second step. Apply the same Action marker in clean consumers against each umbrella. Require new processor output both times and library output changing from original to new. Keep Logs at its original version and execute its task. The existing independent build injects a retained BOM from an advanced plugin. It cannot expose a stale generated processor request in a retained plugin.

## Plan

1. Extend the [isolated consumer](../../tools/fingerprint-plugin/src/functionalTest/resources/composite/consumer.gradle) coverage in a focused Fingerprint functional test. Show that selecting the old processor changes the observed output.
2. Compare matched functional suite and check times before and after the change. Report the added fixture cost and any remaining coverage gap to [TOOL-288](TOOL-288-release-rehearsal-retrospective.md).
3. Record who checked whether the scenario catches the regression and which evidence they used.

## Execution log

- 2027-01-01 — RoB approved this ordinary functional test under [TOOL-288](TOOL-288-release-rehearsal-retrospective.md). Keep the optional rehearsal intact.
