# TOOL-336 — Verify a retained plugin uses the advanced processor

**Work card protocol: 8**

## Goal

Catch stale generated processor requests in ordinary Fingerprint verification even when the publication plan selects the right versions.

## Flow

A clean consumer applies the same Action plugin before and after a library-only release. Compile and run the generated output against each umbrella.

## Constraints and acceptance evidence

Reuse the composite [generated request](../../tools/fingerprint-plugin/src/functionalTest/resources/composite/plugin.gradle.kts) and isolated consumer with local staging. Advance the processor, then plan from the resulting release record and change only the library. Check that only library and umbrella advance on the second step. Apply the same Action marker in clean consumers against each umbrella. Require new processor output both times and library output changing from original to new. Keep Logs at its original version and execute its task. The existing independent build injects a retained BOM from an advanced plugin. It cannot expose a stale generated processor request in a retained plugin.

## Outcome and component map

[RetainedProcessorFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/RetainedProcessorFunctionalTest.kt) stages a processor change locally, carries its release record into a library-only plan and reuses the [composite consumer](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/CompositeProject.kt). Action stays at 1.0.1 and Logs at 1.0.0.

### Test walkthrough

The second plan advances exactly library and umbrella. Each fresh consumer compiles generated Java, prints the new processor output and reads the library resource. Only the library output changes. Both Logs tasks print “logging enabled”. Pinning the generated request to 1.0.0 with the live constraint intact passed the plan assertion but printed “original processor”. Four fresh projects share TestKit home with offline local repositories and build caching off. The same fault took 27.36 s with private homes and 14.36 s shared. Five producer and four consumer requests avoid registry setup. This proves local selection, leaving the identity of recovered registry bytes untested.

**Independent review** — The coordinator reviewed the fault and passing diff. A fresh reviewer checked the combined fixtures and assertions. No changes requested here. See [timings and gaps](TOOL-288-release-rehearsal-retrospective.md#feedback-time).

## Execution log

- 2027-01-01 — RoB approved this ordinary functional test under [TOOL-288](TOOL-288-release-rehearsal-retrospective.md). Keep the optional rehearsal intact.
