# TOOL-144 — Plan and preview a selective Maven release

**Work card protocol: 6**

## Goal

Let a maintainer run a read-only Gradle task before deployment to see which Tools publications would advance, which versions would be reused, why, and the estimated change in Central upload bytes. Keep release behavior unchanged.

## Flow

1. Supply a candidate stable version and the previous GitHub release assets locally or through the [workflow](../../.github/workflows/main.yml). Use the [release fingerprint assets](../work_completed/TOOL-146-release-fingerprint-assets.md) for comparable file changes and [release versions](../work_completed/TOOL-143-release-publication-versions.md) for the coordinates each consumer can request.
2. The Tools build consumes Fingerprint’s structured comparison at matching baseline versions. Separate changes caused solely by assigning the candidate version from changes requiring publication.
3. Starting with changed or new publications, follow multiplatform variant links, dependency references, marker POMs and BOM constraints. Repeat until all consumers that need updated references are included. Explain each decision with the changed file or dependency chain.
4. Report proposed versions, additions, removals, unresolved cases and projected payload bytes against a full release. Emit one machine-readable plan bound to the candidate version, inputs and baseline. Record each coordinate’s assigned version, destination, action and reason. Render the preview from this plan. Both [local rehearsal](TOOL-148-rehearse-selective-publication.md) and [deployment](TOOL-145-selective-maven-release.md) consume it unchanged.

## Constraints and acceptance evidence

- This task alone decides what advances. Verify the preview agrees with the plan, identical inputs reproduce it, and unresolved references or unavailable comparisons cannot produce an executable plan.
- Reproduce the [focused Work Cards and shared Git adapter edits](../work_completed/TOOL-137-central-publication-savings.md). Reconcile decisions and estimated bytes against locally generated files. State exclusions. The historical percentages are estimates, not targets.
- With identical plugin bytes and an updated runtime module, show the implementation and marker advancing. Show an unrelated module staying back. Include a BOM-only change, a no-change release and a removed dependency still referenced by a consumer.
- Use the versions declared in GitHub release assets without reconciling past deployments. Missing or incompatible assets make the comparison unavailable. No routine registry queries, signing, uploads or Tagger changes.

## Plan

1. Build the preview against local release fixtures. Keep repository selection rules in the Tools build and file comparisons in Fingerprint.
2. Connect real release assets once they identify the effective versions and comparable fingerprints. Validate from a clean checkout with the same Gradle entry point used by CI.

## Execution log

- 2026-12-19 — The preview gives maintainers a way to inspect dependency effects and savings before enabling any publication changes.
