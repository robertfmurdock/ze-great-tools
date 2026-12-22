# TOOL-220 — Investigate Maven coverage feedback during routine Fingerprint runs

**Work card protocol: 7**

## Goal

Before a pipeline uses a matching fingerprint to skip a release, what can an ordinary run tell maintainers about changes in Maven publication coverage? Record the evidence and limits in the [Fingerprint dogfooding log](../fingerprint-dogfooding.md#covering-the-release-graph) so the maintainer can decide whether any feedback belongs in normal operation.

## Flow

1. In a disposable composite with Maven inputs, run [`compareRelease --directory=/absolute/saved --reports=all`](../../tools/fingerprint-plugin/README.md#compare-a-release) at the saved version and targets. Trace the current Tools workflow separately so the investigation does not assume adoption.
2. Trace what generation and comparison can observe, including when the digest matches. Compare those observations with the independent [release graph audit](../../tools/fingerprint-plugin/README.md#audit-maven-publication-coverage) from [TOOL-219](../work_completed/TOOL-219-audit-publication-coverage.md).
3. Show which observations could help a maintainer decide to run the audit, what could go unnoticed and what additional evidence would be needed to verify coverage.

## Constraints and acceptance evidence

- Probe a changed owner at unchanged coordinates, a classifier change, a selection change and a newly published project absent from both inventories. Include an ordinary content edit and an unchanged run as controls.
- Use [TOOL-221's POM edit](../selective-publication-ideas.md#start-with-a-saved-digest) as the control for Maven inclusion. Contrast a file excluded from both inventories with one that disappears from the current inventory. For each, identify what can be detected before requesting any previous reports and what a previous TSV or independent audit adds.
- On equality, verify that even `--reports=all` skips previous reports. Use simulated gh to observe requests. Separately inspect the saved TSV for signals the ordinary run missed. Account for any extra retrieval or Gradle work needed to surface them. On difference or unavailable, record which explanations the task actually prints.
- Compare what the pipeline surfaces today with what its existing inputs could reveal. Include a missing baseline. Distinguish legitimate inventory changes from evidence of a coverage problem.
- Use the [Jsmints cases](../fingerprint-dogfooding.md#jsmints-coverage-audit) as a reference. Account for extra Gradle work, baseline requirements and noisy or misleading warnings. Preserve current digest, pipeline and release behavior during the investigation.

## Plan

1. Trace the [Tools workflow](../../.github/workflows/main.yml) through the matching-digest path and identify which evidence is available before the release decision.
2. Replay the cases through `compareRelease`, compare results with the audit and document the tradeoffs, including keeping the audit opt-in with no additional pipeline feedback.

## Execution log

- [TOOL-221](../work_completed/TOOL-221-fingerprint-release-consumer-trial.md) skipped report downloads on equality. [TOOL-223](../work_completed/TOOL-223-fingerprint-release-comparison.md) implemented that behavior in the plugin. The investigation now checks it directly alongside the existing workflow.
