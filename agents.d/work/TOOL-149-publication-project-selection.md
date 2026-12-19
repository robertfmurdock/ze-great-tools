# TOOL-149 — Select publication projects independently in Fingerprint

**Work card protocol: 6**

## Goal

Let a [Fingerprint](../../tools/fingerprint-plugin/README.md) consumer inventory all Maven publications while tracking production inputs for a smaller set of projects. Preserve existing selections when callers omit the new setting.

## Flow

1. Today the [Tools build](../../tools/build.gradle.kts) supplements the plugin's selection with a detached configuration that names an internal variant.
2. Let callers configure publication project selection through the [extension](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/FingerprintExtension.kt). Default to the existing includedProjects selection. Allow an explicit selection of all projects even when includedProjects is restricted.
3. [generatePublicationFingerprints](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationFingerprintsTask.kt) resolves each selected index once. Keep root participation, included-build selection and production input tracking unchanged.

## Constraints and acceptance evidence

- In a packaged plugin consumer with two publishers, track A's inputs. Verify the default inventory contains A, an explicit B selection contains B alone and all includes both without duplicate roles. Compare aggregate and project fingerprints across those runs.
- Exercise configuration after early task realization and configuration-cache reuse. Preserve the existing Isolated Projects scenario.
- Replace the Tools workaround. Compare the same-version inventory against the previous wiring and the enabled stable Sonatype task graph as in [TOOL-146](../work_completed/TOOL-146-release-fingerprint-assets.md). Explain any differences.

## Plan

1. Add and document the independent selection in the plugin with consumer coverage.
2. Adopt it in Tools and remove the extra index resolution.

## Execution log

- 2026-12-19 — [Dogfooding](../fingerprint-dogfooding.md#covering-the-release-graph) exposed 18 missing publications when the inventory inherited the production input selection.
