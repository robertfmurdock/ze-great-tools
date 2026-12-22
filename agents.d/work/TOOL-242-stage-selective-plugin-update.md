# TOOL-242 — Stage a selective plugin update from a generated release plan

**Work card protocol: 7**

## Goal

Deliver an opt-in Gradle capability that lets a release owner plan and stage selective Maven updates across builds without hand-entering assignments, copying planner code or picking publish tasks. Document how to enable it alongside the [plugin BOM recipe](../../docs/fingerprint-plugin-bom.md). [TOOL-241](../work_completed/TOOL-241-plan-from-published-constraints.md) derived the plan in a disposable probe. The operator still applied it and selected the additions. Incubate on the current major with unchanged release defaults. RoB retains adoption and breaking-change decisions. Record compatibility evidence in [TOOL-156](TOOL-156-january-major-removals.md).

## Flow

1. The owner identifies both publishing builds and supplies a candidate version. For an existing uniform release, derive initial assignments from its trusted inventories and verify the retained artifacts are available in the staging repository. On later runs read the saved assignments and comparison inventories. Use explicit publication selection today. [TOOL-237](TOOL-237-fingerprint-publication-selection.md) can proceed independently.
2. Run Fingerprint at the comparison versions. Join both inventories and read candidate descriptors by build, project and publication. Apply the [worked selection rules](../selective-publication-ideas.md#deriving-the-assignments). Write a reviewable plan giving each coordinate's version, action and reason.
3. Feed that plan into producer configuration before projects choose versions. Bind project versions, platform constraints and the generated plugin coordinate from the same record. Select only advancing publications for a file repository, making the platform available before the plugin needs it.
4. Check staged metadata and an independent consumer against the plan. Save the mixed assignments separately from the comparison inventories for the next run.

## Constraints and acceptance evidence

- Apply the packaged capability in a separate Gradle build using only documented configuration. Verify that callers who omit the opt-in keep their existing publication behavior. Keep producer names in build configuration and expected results. No live publication or client migration.
- Start from the staged 1.2.3 release and saved inventories without a handwritten assignment file. With the [35-coordinate example](../selective-publication-ideas.md#checking-the-plan), change only JVM processor source. Show the five reasons and five new coordinates at 1.2.4. Verify the 30 retained at 1.2.3 were never republished. Missing or unavailable comparison evidence must stop staging.
- Discover all assigned versions from the marker. Apply the plugin by ID without a consumer BOM, run JVM KSP with the new processor, and check retained JS and JVM libraries and processor absence from JVM runtime. Keep the missing-reference control separate from execution.
- Offer 1.2.5 without editing source. Verify an identical assignment map and no publication tasks selected. Run from a fresh checkout with saved records and the staged repository. Require no edits to a version map or task list between runs.

## Plan

1. Expose plan generation to Gradle callers and verify the saved plan from an independent build. Start by importing the uniform baseline, then exercise the processor edit and replay. Reuse the [Tools selection loop](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PreviewPublication.kt) where practical without requiring Tools group or directory conventions.
2. Connect the saved plan to local staging and verify the consumer and replay. Document the commands, producer bindings and remaining operator choices.

## Execution log

- 2026-12-22 — Follow-up to TOOL-241. [TestMints #706](https://github.com/robertfmurdock/testmints/issues/706) covers publishing the relationship and verifying the plugin. The existing local recipe supplies the acceptance scenario independently.
- 2026-12-22 — Revised the proposed outcome after closeout review. The TestMints example exercises the packaged capability. A standalone demonstration would still leave each producer implementing the planner.
