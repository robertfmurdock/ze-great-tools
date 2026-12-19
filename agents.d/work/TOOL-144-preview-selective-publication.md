# TOOL-144 — Plan and preview a selective Maven release

**Work card protocol: 6**

## Goal

Let a maintainer run a read-only Gradle task before deployment to see which Tools publications would advance, which versions would be reused, why, and the estimated change in Central upload bytes. Keep release behavior unchanged.

## Flow

1. Supply a candidate stable version and the previous GitHub release assets locally or through the [workflow](../../.github/workflows/main.yml). Use the [release fingerprint assets](../work_completed/TOOL-146-release-fingerprint-assets.md) for comparable file changes and [release versions](../work_completed/TOOL-143-release-publication-versions.md) for the coordinates each consumer can request.
2. The Tools build applies the [baseline rules](../selective-publication-ideas.md#comparison-baseline). For full recovery, assign the fresh candidate version to every current Tools publication and record the reason in the plan and preview. Skip directly to plan validation and reporting. If retrieval remains uncertain, stop without an executable plan.
3. For selective planning, consume Fingerprint’s structured comparison at matching baseline versions. Separate changes caused solely by assigning the candidate version from changes requiring publication.
4. Starting with changed or new publications, follow multiplatform variant links, dependency references, marker POMs and BOM constraints. Repeat until all consumers that need updated references are included. Explain each decision with the changed file or dependency chain.
5. Validate the current publication graph and assigned versions in both modes. Report proposed versions, additions, removals, unresolved cases and projected payload bytes against a full release. Emit one machine-readable plan bound to the candidate version, inputs and baseline evidence, including confirmed absence. Record each coordinate’s assigned version, destination, action and reason. Render the preview from this plan. Both [local rehearsal](TOOL-148-rehearse-selective-publication.md) and [deployment](TOOL-145-selective-maven-release.md) consume it unchanged.

## Constraints and acceptance evidence

- This task alone decides what advances. Verify the preview agrees with the plan, identical inputs reproduce it, and an invalid current inventory or unresolved dependency blocks both modes.
- Exercise first release, a tag without a published release, a confirmed missing manifest, malformed assets, incompatible versions and an incomplete record. Verify each full plan retains nothing and explains why. Use the resulting release assets to plan selectively again.
- Simulate an outage, authentication failure, ambiguous 404 and interrupted transfer. Verify a successful retry uses the recovered baseline and persistent uncertainty yields no executable plan.
- Reproduce the [focused Work Cards and shared Git adapter edits](../work_completed/TOOL-137-central-publication-savings.md). Reconcile decisions and estimated bytes against locally generated files. State exclusions. The historical percentages are estimates, not targets.
- With identical plugin bytes and an updated runtime module, show the implementation and marker advancing. Show an unrelated module staying back. Include a BOM-only change, a no-change release and a removed dependency still referenced by a consumer.
- Use the versions declared in GitHub release assets without reconciling past deployments. No routine registry queries, signing, uploads or Tagger changes.

## Plan

1. Build the preview against local release fixtures. Keep repository selection rules in the Tools build and file comparisons in Fingerprint.
2. Pass release and per-asset retrieval outcomes from the workflow to the planner so it can distinguish confirmed absence from transfer failure. Validate from a clean checkout with the same Gradle entry point used by CI.

## Execution log

- 2026-12-19 — The preview gives maintainers a way to inspect dependency effects and savings before enabling any publication changes.
- 2026-12-19 — The maintainer chose full publication at a fresh version to recover from a confirmed unusable baseline. The planner owns this decision. Retry or stop on uncertain retrieval to avoid spending Central quota unnecessarily.
