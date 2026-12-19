# TOOL-146 — Compare Tools publication fingerprints in CI

**Work card protocol: 6**

## Goal

Show maintainers which Tools publication files changed since the previous release while keeping the current full publication process. This repository owns the release comparison and asset lifecycle.

## Flow

1. The [root build](../../build.gradle.kts) consumes the public [Fingerprint publication report](../work_completed/TOOL-142-publication-fingerprints.md) for the [Tools build](../../tools/build.gradle.kts). Include the manifest in GitHub release asset validation and packaging alongside the existing aggregate and project fingerprints.
2. The [workflow](../../.github/workflows/main.yml) downloads the manifest for Tagger's previous version. Generate a candidate manifest at the baseline version and target selection. Pass both files to the [plugin comparison task](../work_completed/TOOL-147-compare-publication-fingerprints.md).
3. Display the file differences or explain why comparison is unavailable. Keep the aggregate match as the sole fingerprint input to Tagger. [TOOL-144](TOOL-144-preview-selective-publication.md) owns interpretation for upload selection.

## Constraints and acceptance evidence

- Reconcile the manifest with the enabled stable Central task graph. Explain differences from [TOOL-137](../work_completed/TOOL-137-central-publication-savings.md)'s historical 50 publications, including publications outside the selected destination.
- Stage a release locally with CI inputs. Withhold its new manifest to demonstrate asset validation, then restore it and consume that exact file from another checkout. Show a focused edit in the comparison and verify that the stable and snapshot publication tasks remain unchanged.
- An older release without this asset leaves comparison unavailable and preserves the existing aggregate decision. No registry reconciliation, release writes during validation or changes to the public plugin contract.

## Plan

1. Once a plugin version exposes the publication manifest, consume it via the repository's normal plugin dependency. Add asset preparation and validation to the root build.
2. Connect download and comparison to the workflow. Verify the round trip locally and document the equivalent Gradle invocation.

## Execution log

- 2026-12-19 — Separated this repository's use of Fingerprint from delivery of the reusable plugin feature at the maintainer's request.
