# TOOL-225 — Review the end-to-end Fingerprint consumer experience

**Work card protocol: 7**

## Goal

Can a release maintainer adopt Fingerprint safely using the existing public API and documentation? Identify where customers still have to reconstruct behavior or repeat decisions across the release cycle. Add a worked walkthrough and ranked recommendations to the [release design notes](../selective-publication-ideas.md#should-release-fingerprinting-become-a-shared-plugin). The maintainer decides whether to change documentation, adopt an API or migrate a workflow.

## Flow

1. Start with a Gradle build that already calculates versions and publishes releases. Identify which shipped files the aggregate covers and how the customer selects producers and targets. Use [Tools and Jsmints](../selective-publication-ideas.md#consumer-patches) to contrast required draft assets with a separate best-effort upload.
2. Resolve a trusted previous release. Run [compareRelease](../../tools/fingerprint-plugin/README.md#compare-a-release) at its version and targets. Trace how the caller explains changes and supplies a verified match to version calculation. Keep the default false when comparison cannot establish a match.
3. Regenerate at the calculated candidate version, hand the selected files to the publisher and use that exact handoff as the next baseline. Show where the customer preserves candidate identity, validates required assets and handles upload failure.

## Constraints and acceptance evidence

- Start from the [coverage investigation](../work_completed/TOOL-220-fingerprint-pipeline-coverage.md), [consumer patches](../work_completed/TOOL-221-fingerprint-release-consumer-trial.md), [comparison task](../work_completed/TOOL-223-fingerprint-release-comparison.md) and [attachment rehearsal](../work_completed/TOOL-222-fingerprint-release-assets-trial.md). Check their assumptions against the current public interface. Distinguish shipped behavior, local trials and proposals.
- Show one consistent configuration per consumer across the full flow. Count customer-maintained nonblank Gradle, Actions and helper lines, invocations and repeated choices once per workflow. Separate temporary plugin resolution and customer release policy from reusable Fingerprint work. Compare alternatives at equivalent coverage and failure behavior.
- Trace unchanged inputs, a shipped-file edit and an unavailable baseline through the version decision and next handoff. Identify where a stale match, missing diagnostic or failed producer could mislead the caller. Reuse representative evidence and rehearse only uncovered transitions in disposable local copies. No real credentials, live uploads, publishing, client edits or permanent prototypes.
- For each material difficulty, show the customer code or decision that would disappear, its replacement, remaining responsibilities and compatibility cost. Weigh safety and diagnostic value alongside code savings. Include keeping the current interface and improving examples. Explain which findings justify follow-up work and which do not.

## Plan

1. Assemble the two walkthroughs from the current [plugin guide](../../tools/fingerprint-plugin/README.md) and prior evidence. Mark unsupported assumptions and gaps between steps.
2. Check those gaps locally. Incorporate [TOOL-224](TOOL-224-portable-fingerprint-results.md) findings when available. If still open, assess today's result handling and flag any recommendation that depends on portable results.
3. Publish the comparison and recommendations in the design notes. Capture distinct follow-up investigations separately and leave adoption decisions with the maintainer.

## Execution log

- 2026-12-21 — The attachment trial found no line savings for either default workflow at equivalent behavior. This review asks whether looking across the whole cycle reveals costs missed by evaluating each step separately.
