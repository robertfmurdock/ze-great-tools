# TOOL-142 — Compare Maven publications with Fingerprint

**Work card protocol: 6**

## Goal

Let a build maintainer identify exactly which Maven publications changed and why. Extend [Fingerprint](../../tools/fingerprint-plugin/README.md) beyond project inputs to the files consumers receive. Preserve the existing project and aggregate comparisons. A standalone Gradle build can use this feature with no release tooling.

## Flow

1. Today [compareProjectFingerprints](../work_completed/TOOL-135-project-fingerprint-report.md) reports production input changes. A project can publish many coordinates or none. A marker or platform can change without a corresponding binary.
2. A maintainer generates publication fingerprints with Gradle. Each participating build supplies its Maven publication identities, owners, file roles, sizes and content digests, including generated descriptors. Write a deterministic local manifest with a documented format.
3. Compare against a caller-supplied local manifest with the same version and target selection. Report added, removed, changed and unchanged coordinates with the affected files. Show incomplete or incompatible comparisons explicitly. A user can inspect this locally without credentials or uploads.

## Constraints and acceptance evidence

- Apply the plugin in an unrelated Gradle build using Maven Publish. Generate a baseline and compare it using only the public task interface. Cover root and target artifacts, classifiers, POMs, module metadata, platforms and plugin markers. Explain exclusions such as signatures and repository indexes.
- Repeating a fixed-version build in another checkout gives the same result. A resource edit, a POM-only runtime dependency edit with an identical plugin JAR, a new marker and a removed publication each identify the affected coordinates. Show a test-only edit leaves production payloads unchanged.
- Never equate missing data with equality. Account for version-bearing archive entries and reject incompatible comparisons. Expose comparison results in a documented machine-readable form as well as human-readable output. Callers choose the baseline and decide what to publish.

## Plan

1. Deliver local inventory and comparison through the Fingerprint plugin. Exercise multiple publications per project, included builds and missing baselines.
2. Document a standalone example and verify it against the packaged plugin. [TOOL-146](TOOL-146-release-fingerprint-assets.md) owns adoption in this repository and can follow separately.

## Execution log

- 2026-12-19 — TOOL-137 found missing project rows and changes to descriptors and archive contents caused solely by a version bump. Compare like versions before interpreting payload changes.
