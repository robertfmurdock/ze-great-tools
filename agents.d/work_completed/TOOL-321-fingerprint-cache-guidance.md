# TOOL-321 — Explain why a cached Fingerprint comparison can hide checkout paths

**Work card protocol: 8**

## Goal

Help a release agent decide whether a matching report establishes portability and what evidence to collect when a fresh runner advances many publications. Keep comparison behavior and release policy unchanged.

## Flow

Start at `planSelectivePublication` or a KLIB path warning. In the [Fingerprint guide](../../tools/fingerprint-plugin/README.md#investigate-a-klib-checkout-path-warning), walk from the selected files and prerequisite advances to the provenance of producer outputs. Distinguish restored compiler output from a skipped fingerprint check and compare against an uncached same-input control.

## Constraints and acceptance evidence

- Use the [recorded cache comparison](../fingerprint-dogfooding.md#covering-the-release-graph) and [relocation evidence](../work_completed/TOOL-256-selective-checkout-relocation.md) to show why 107 retained publications in a warm comparison did not establish fresh-runner equivalence. Identify what a saved digest alone cannot tell the operator.
- Point to the [producer outcome](../work_completed/TOOL-262-portable-klib-output.md) as an example with debugger tradeoffs. Avoid blanket cache deletion, suppression of byte differences, claims about unsupported layouts or a universal compiler switch. Reuse existing evidence.

## Outcome

The [troubleshooting steps](../../tools/fingerprint-plugin/README.md#when-a-cached-match-disappears-on-a-fresh-runner) explain why a restored KLIB and a skipped inspection can each hide checkout paths, and how to compare two fresh inventories without publishing.

## Evidence walkthrough

The plan’s reason column separates changed files from reference advances. The [cached and fresh comparisons](../selective-publication-ideas.md#fresh-runners-and-checkout-paths) retained all 107 publications with restored outputs but advanced 80 directly and 25 through references with fresh compilation. The guide follows the KLIB string tables and module checksums to a changed root, then directs consumers to check source lookup after a producer fix. Reused existing evidence. No new rehearsal, compiler flag, test task or comparison policy.

**Independent review** — Not reviewed. A reader could equate silence with portability. The guide now explains that the warning searches for the current root and explicitly asks for fresh producer runs at two locations.

## Execution log

- 2026-12-28 — The producer was fixed in TestMints. This follow-up addresses interpretation for other consumers.
- 2026-12-28 — Checked the instructions against the saved plan, compiler and debugger evidence. The example is specific to that producer and target set.
