# TOOL-142 — Compare Maven publications with Fingerprint

**Work card protocol: 6**

## Goal

Let a build maintainer identify exactly which Maven publications changed and why. Extend [Fingerprint](../../tools/fingerprint-plugin/README.md) beyond project inputs to the files consumers receive. Keep the existing project report, aggregate Tagger decision and publication tasks working independently.

## Flow

1. Today [compareProjectFingerprints](../work_completed/TOOL-135-project-fingerprint-report.md) reports production input changes. A project can publish many coordinates or none. A marker or platform can change without a corresponding binary.
2. A maintainer generates publication fingerprints with Gradle. Each participating build supplies its Maven publication identities, owners, file roles, sizes and content digests, including generated descriptors. Aggregate them into a deterministic release asset alongside the [existing fingerprints](../../build.gradle.kts).
3. Compare against a saved asset with the same version and target selection. Report added, removed, changed and unchanged coordinates with the affected files. Show incomplete or incompatible comparisons explicitly. A user can inspect this locally without credentials or uploads.

## Constraints and acceptance evidence

- Reconcile the [Tools](../../tools/build.gradle.kts) report with the enabled stable Central task graph. Explain differences from [TOOL-137](../work_completed/TOOL-137-central-publication-savings.md)'s historical 50 publications. Include root and target artifacts, classifiers, POMs, module metadata, platforms and plugin markers. Explain exclusions such as signatures and repository indexes.
- Repeating a fixed-version build in another checkout gives the same result. A resource edit, a POM-only runtime dependency edit with an identical plugin JAR, a new marker and a removed publication each identify the affected coordinates. Show a test-only edit leaves production payloads unchanged.
- Never equate missing data with equality. Account for version-bearing archive entries and reject incompatible comparisons. Verify asset inclusion and comparison locally with CI inputs. No Maven selection policy or registry queries in Fingerprint.

## Plan

1. Deliver local inventory and comparison through the Fingerprint plugin. Exercise multiple publications per project, included builds and missing baselines.
2. Wire the report into the [release asset and comparison workflow](../../.github/workflows/main.yml). Verify an older release without this asset still follows the existing aggregate decision.

## Execution log

- 2026-12-19 — TOOL-137 found missing project rows and changes to descriptors and archive contents caused solely by a version bump. Compare like versions before interpreting payload changes.
