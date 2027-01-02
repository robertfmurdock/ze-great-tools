# TOOL-348 — Guide Fingerprint delivery callers to Deliverer

**Work card protocol: 8**

## Goal

Give 6.x release owners an actionable migration warning when they use delivery through Fingerprint alone. Preserve compiled callers, unchanged scripts and saved approvals. [TOOL-347](../work_completed/TOOL-347-deliverer-plugin.md) moved ownership. Coordinate any removal with [TOOL-345](TOOL-345-release-upgrades.md). This card authorizes no removals.

## Flow

1. A build uses a migrated delivery feature through Fingerprint. Distinguish that use from ordinary measurement, comparison, verification and coverage. Applying Fingerprint by itself is silent.
2. Direct the build owner to [add Deliverer](../../tools/deliverer-plugin/README.md#migrate-a-release) at the implementation boundary. Keep Fingerprint wherever a producer supplies inventories. Avoid deprecating a shared symbol that is also the supported Deliverer entry point.
3. Repeat the release step with Deliverer. The warning disappears, one writer remains and prior records still work.

## Migration inventory and evidence

- [Local planning](../../docs/fingerprint-plugin-bom.md#6-plan-and-stage-a-selective-update-locally) uses `planSelectivePublication`, `stageSelectivePublication`, `publicationDependency`, `assignedVersions` and `selectiveComparisonVersion`. Keep imports and tasks for existing composite records. New file builds can [preview and stage](../../tools/deliverer-plugin/README.md#retain-unchanged-versions) via `previewDelivery`, `verifyDeliveryPlan` and `stageDelivery`. Never suggest that the compact files replace a signed record.
- [Composite delivery](../../docs/fingerprint-plugin-bom.md#deliver-selected-publications-to-local-destinations) uses `selectivePublication` with a uniform baseline, destination map, GitHub tag, protected storage or producer set and GitHub comparison. Exercise `captureUniformRelease`, `exportSelectiveComparison`, `planSelectivePublication`, `stageSelectivePublication`, `prepareSelectiveDelivery`, `deliverSelectiveCentral`, `resumeSelectiveCentral`, `verifySelectivePortal`, `resumeSelectivePortal` and [restoreSelectiveAttempt](../../docs/fingerprint-plugin-bom.md#recover-an-approved-stage-in-a-different-checkout) through the same Deliverer implementation.
- [Archive planning](../../tools/deliverer-plugin/src/main/kotlin/com/zegreatrob/tools/archive/ArchiveRelease.kt) keeps both `archivePublication` overloads, `archiveAssignment`, `applyArchivePublication` and `applyVerifiedArchivePublication`. Compare the [Tools caller](../../build.gradle.kts) using `deliverer.githubArchive` with the callback path. Exercise `planPublication`, `verifyPublicationPreview`, `verifyPlannedPublication` and `verifyArchivePublication`.
- [Archive recovery](../../docs/fingerprint-plugin-bom.md#plan-an-archive-before-registry-delivery) keeps `bootstrapSelectiveArchive`, `recoverSelectiveArchive`, `writeSelectiveArchive`, `requiredPublications`, `readMavenArchive`, `verifyMavenGeneration`, `writeMavenArchive` and `recoverMavenRelease`. [PublishedDelivery](../../tools/fingerprint-plugin/README.md#retry-delivery-from-a-published-release) and its evidence, origin, module and attempt types remain callable with Deliverer alone. Pure library calls have no plugin context. Provide documentation for them without warning migrated callers.

## Plan

1. Identify the earliest reliable Gradle boundary for each warning. Cover old-only, new-only and both plugin orders. Require one actionable warning per affected build, quiet stdout preserved and warningsAsErrors escalation. Do not warn for tasks registered but unused.
2. Run unchanged scripts and the [compiled caller](../../tools/deliverer-plugin/src/legacyCaller/kotlin/LegacyRelease.kt) across independent upgrades. Verify identical assignments, retained origins, signed recovery and no duplicate registry attempts. Check hosted availability separately before recommending a released version.
3. Have an independent reviewer check warnings against the migration examples and compiled paths.

## Execution log

- 2027-01-02 — Requested separately by RoB during TOOL-347. Warning implementation belongs here.
