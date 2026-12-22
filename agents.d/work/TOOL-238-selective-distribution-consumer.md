# TOOL-238 — Find the simplest way to distribute TestMints selectively

**Work card protocol: 7**

## Goal

TestMints would benefit from selective distribution. What is the simplest way for its release owner to publish a change, retain unaffected versions and give consumers working dependencies? Deliver a reproducible Gradle example and recommendation in [selective publication ideas](../selective-publication-ideas.md#could-another-gradle-build-use-this-planner). Show which decisions Tools and TestMints could share and which belong in each build. RoB owns product scope and adoption.

## Flow

1. Trace the ordinary TestMints workflow at `af213ca5` from version calculation through candidate generation, draft assembly and registry tasks. Start with the [verified Maven selection and four-file attachment](../fingerprint-dogfooding.md#covering-the-release-graph). Reuse the [Tools rehearsal](../work_completed/TOOL-148-rehearse-selective-publication.md) to identify reusable decisions in the [planner](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PreviewPublication.kt) and [metadata reader](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PublicationPayload.kt). Keep repository-specific upload policy local.
2. Start from a locally staged release. Change only `action-processor`. Trace the generated `PluginVersions` through Action Mint's KSP and common dependencies, plugin implementation, marker and cross-build BOM. Identify which relationships appear in published metadata and which the producer supplies. Compare advancing coupled modules together with supplying exact versions to generated code. Show how each choice handles an unrelated library edit and an unchanged rerun.
3. Stage only the proposed additions alongside the previous artifacts. In a fresh consumer resolve the BOM, a retained library, the changed module and a multiplatform variant. Resolve the plugin by ID, apply it and resolve the dependencies it adds, including the processor. Check generated metadata against the assignments. Show how a user finds the plugin and BOM versions.
4. Carry the resulting version record into the next comparison. Show what the release owner writes in Gradle and CI, which files go into the draft and how the next run distinguishes retained versions from new changes. Explain the first-release case and what the caller can do when previous registry delivery is unknown.

## Constraints and acceptance evidence

- Use disposable builds and local repositories. A reduced example must preserve the relevant relationships and agree with the actual graph. Keep normal version calculation and release gates in the trace. Separate the temporary quota pause from intended distribution and local resolution from hosted delivery. No live tags, uploads, client migration or permanent prototype.
- For each case show advance and retain decisions, reasons, assigned versions and observed resolution. Separate version-only changes from source changes. Withhold a required coordinate as a control on the resolution check. A forced omission or bypassed gate cannot establish a customer requirement. Trace any proposed safeguard to a failure reachable through supported use.
- Compare the simplest working build-local solution with the smallest shared alternative for the same consumer outcomes. Show the customer patch, remaining declarations, manual steps and recurring maintenance. Count extra publications and producer work where they distinguish viable designs. Skip historical savings analysis.
- Recommend shared behavior only when it removes demonstrated recurring work while preserving resolution. Specify its inputs, outputs, validation, caller responsibilities and smallest useful delivery. If local configuration suffices, publish the working recipe and stop. If no option works, show the first failing handoff and the smallest change needed to make the consumer resolve. Do not assume a new plugin or API.

## Plan

1. Establish the local release and consumer example. Try grouping first, then check where finer assignments change the result or simplify the caller.
2. Verify the next run, compare customer wiring and document the recommendation with enough evidence to implement it or close the inquiry.

## Execution log

- 2026-12-21 — TestMints uses one generated version for four Action Mint dependencies and for Mint Logs' library. Tools' internal build logic serves its own release process.
- 2026-12-21 — RoB confirmed the benefit of selective distribution for TestMints. The open decision is how to deliver it with minimal customer work.

## Cards to write

- For a demonstrated gap, write only the first independently playable implementation with the customer example, required inputs and expected resolution. Include generated references in that slice if correctness depends on them. If the recipe suffices, write a guide card only for a remaining documentation gap.
- Put dependent version application, metadata checks or delivery adapters under **Cards to write** on the card that will establish their contract. Leave them there until its results make them playable.
