# TOOL-171 — Include Maven publications in the aggregate fingerprint

**Work card protocol: 6**

## Goal

A POM is part of the published artifact. Editing only its description must produce a different aggregate fingerprint, even when every JAR is identical. [TOOL-160](../work_completed/TOOL-160-assess-fingerprint.md) reproduced a false match for both the Fingerprint plugin and its marker.

## Flow

1. Run [aggregateFingerprints](../../build.gradle.kts) on the release revision and save the digest. Use the same version and targets on the candidate.
2. Include the selected Tools Maven publication files in the aggregate digest alongside the existing production inputs. Reuse [publication evidence](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationFingerprintsTask.kt) from the same build. Cover coordinates, file roles and contents, including POM-only markers.
3. After a POM edit, compareAggregateFingerprints reports FINGERPRINT_MATCH=false. The [Build job](../../.github/workflows/main.yml) leaves Tagger free to apply its usual version rules. Project inputs can still compare equal. The publication report explains which files changed.

## Defect escape

The aggregate covers production inputs and outgoing binaries. The publication inventory separately detects POM changes. Both comparisons can pass their own tests while the release digest misses a changed publication. Catch this at aggregate generation by asserting on the saved digest itself.

## Constraints and acceptance evidence

- Repeat TOOL-160’s description-only edit at 5.11.1 with default targets. Verify only the two POMs differ in the publication inventory, the digest changes and comparison against the original fails. Restore the description and require the original digest and a match. Exercise aggregateFingerprints alone as well as the three CI comparisons together so task ordering cannot hide missing inputs.
- Check a POM-only marker, added or removed publication files and an existing production change outside Maven. Equivalent clean checkouts should match. Missing required producer output must fail generation even with an old inventory on disk. No previous inventory, publishing credentials or upload should be needed to generate the digest.
- Keep the current Tagger decision, project report, publication selection and standalone offline comparisons. Avoid duplicate generation and preserve isolation. Prefer explicit repository wiring on the current major. Check the first comparison with a legacy digest and document any one-time mismatch. RoB decides whether other plugin consumers should opt in. Route any breaking default through [TOOL-156](TOOL-156-january-major-removals.md) after testing both paths.

## Plan

1. Reproduce the false match at the aggregate boundary. Deliver digest coverage and its release wiring together. Verify the existing CI handoff locally without publishing.

## Execution log

- 2026-12-20 — RoB clarified that the fingerprints themselves should differ. This supersedes TOOL-160’s warning proposal and the subsequent suggestion to change the snapshot override.
