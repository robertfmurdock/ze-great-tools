# TOOL-238 — Can two builds share selective publication planning?

**Work card protocol: 7**

## Goal

Let a release owner ship fewer artifacts while consumers still resolve every required version. Use TestMints and Tools to decide whether a supported planner would remove enough recurring work to justify a shared contract. Deliver a reproducible worked example and recommendation in [selective publication ideas](../selective-publication-ideas.md#could-another-gradle-build-use-this-planner). RoB owns product scope and adoption.

## Flow

1. Starting from a previous stable release, trace the normal version decision, generation at the comparison version, candidate build, GitHub draft assembly and distribution in each build. Reuse the [Tools rehearsal](../work_completed/TOOL-148-rehearse-selective-publication.md) and [TestMints inventory](../fingerprint-dogfooding.md#covering-the-release-graph). Use explicit selection today. Compare current full TestMints delivery with selective delivery for the same changes.
2. Model a change confined to `action-processor`. Follow the generated `PluginVersions` through Action Mint's KSP and common dependencies, the plugin implementation and marker, and the cross-build BOM. Check what the [Tools planner](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PreviewPublication.kt) can infer from [publication metadata](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PublicationPayload.kt) and what only the producer knows.
3. Try the simplest viable assignments, including advancing coupled modules together and supplying exact retained versions to generated code. Compare with consumer-owned configuration. Exercise an unrelated library edit that should leave a plugin untouched and an unchanged rerun. Distinguish version substitution from a real input change.
4. Stage the previous artifacts and only proposed additions in a local repository. Resolve the BOM, a retained library, changed module and plugin by ID in a fresh consumer. Apply the plugin and resolve the dependencies it adds, including the processor. Check a multiplatform variant, marker and generated metadata. Withhold a required coordinate to prove the consumer detects a bad assignment.

## Constraints and acceptance evidence

- Use disposable builds and local Gradle experiments. A reduced consumer is sufficient if it preserves the relevant relationships and is checked against the real graph. No live tags, uploads, client changes, permanent prototype or dependency on registry availability. Treat the quota pause separately from normal intended publication. A GitHub release alone cannot establish registry availability.
- Show a table of advance/retain decisions, reasons, resulting versions and actual resolution for each case. Include the first release and identify the fallback when previous delivery is unknown. Separate local resolution from unverified Portal or Central behavior. Show how users discover plugin and BOM versions.
- Compare publications, files, bytes, producer work, client wiring and maintenance for equivalent outcomes. Include the version record and draft assets required for the next run. Reuse the verified four-file Tagger wiring. Identify the smallest shared inputs and outputs, owners of dependency declarations, validation and unsupported cases. Keep repository-specific delivery policy with its owner.
- Recommend extraction only for a common, demonstrated decision that preserves consumer correctness and reduces recurring work over simpler grouping or local logic. Otherwise document the working local alternative or decisive failure and stop. A negative result must identify which assumption failed. No requirement to migrate either repository or ship a public API.

## Plan

1. Map both real release paths and build the local version and resolution control.
2. Replay the edits through competing assignments, verify the resulting consumer and compare the costs. Publish the decision with enough input and output examples to implement the selected boundary or close the inquiry.

## Execution log

- 2026-12-21 — TestMints `af213ca5` uses one generated version for four Action Mint dependencies and for Mint Logs' library. The current Tools implementation serves its own build. Its local assumptions alone provide no case for extraction.

## Cards to write

- If justified, write a first independently useful implementation for the demonstrated common decision, including a worked consumer, explicit inputs and a verifiable output. Include generated references in that slice if correctness depends on them. Otherwise create a separate feature only for a demonstrated remaining need.
- If later integration depends on that implementation, put planning for version application, metadata checks or delivery adapters under **Cards to write** on the implementing card. Do not open dependent cards here. If existing configuration wins, write only any demonstrated missing guidance.
