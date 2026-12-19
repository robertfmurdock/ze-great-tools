# TOOL-151 — Collect Fingerprint outputs for archival

**Work card protocol: 6**

## Goal

Let Gradle consumers archive selected [Fingerprint](../../tools/fingerprint-plugin/README.md) outputs without reconstructing paths or task dependencies. Keep release destinations and upload policy with the consumer.

## Flow

1. A consumer selects the aggregate digest, diagnostic log, project manifest or publication manifest through the plugin's public Gradle API.
2. Supply the selected files with their producing tasks to an ordinary Gradle archive task or a release asset collection. Reuse existing task output providers where they suffice.
3. The [root build](../../build.gradle.kts) combines aggregate outputs with the Tools-only publication manifest. Tagger uses the same collection for validation and release packaging.

## Constraints and acceptance evidence

- In a packaged consumer, archive from a clean build and compare exact filenames and bytes with producer outputs. Relocate an output to catch hard-coded paths. Repeat with configuration-cache reuse.
- An aggregate-only archive must work with a failing publication producer. Adding the publication manifest must cause that failure to surface. Applying Fingerprint alone must not schedule extra work.
- Verify the repository still stages the four fingerprint files exactly once, retains the Tools-only inventory and fails validation for a withheld file. Keep Tagger, GitHub and credentials out of Fingerprint. No live release.

## Plan

1. Check which public output providers already support composition. Expose the smallest missing API and document a standalone archive example.
2. Replace redundant [release asset wiring](../work_completed/TOOL-146-release-fingerprint-assets.md) and repeat the local staging check.

## Execution log

- 2026-12-19 — The root currently combines literal paths, task output providers and explicit producer dependencies for the same archive destination.
