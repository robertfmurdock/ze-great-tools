# TOOL-252 — How little must a plugin author declare to publish the dependencies it generates?

**Work card protocol: 7**

## Goal

Help RoB choose the smallest producer change that makes generated dependencies discoverable to release tooling and keeps them correct for consumers. Recommend a pattern in the [selective publication notes](../selective-publication-ideas.md) and show what an author would write. RoB owns adoption and any new supported API.

## Flow

1. Start with [TestMints before migration](../../docs/fingerprint-plugin-bom.md#what-changed-in-the-testmints-rehearsal). One convention expands a root version into both plugins. Action Mint adds three libraries and a processor to separate consumer configurations. Mint Logs requests one library.
2. Compare the [rehearsed platform](../../docs/fingerprint-plugin-bom.md#2-use-the-same-coordinate-twice) with deriving template inputs from published constraints and, for a single library, a direct dependency. Can the author name each managed dependency once and still control where the plugin adds it?
3. A release owner discovers the relationships from the marker. A separate build applies the plugin and resolves the intended versions. Show what the author must edit again when adding a dependency to just one plugin.

## Constraints and acceptance evidence

- Start before the constraints exist. Use explicit `publicationDependency` assignments per the [policy](../context/TOOL_DESIGN.md#selective-publication-of-generated-dependency-requests) established by [TOOL-251](../work_completed/TOOL-251-selective-constraint-versions.md). Compare how authors declare dependencies while keeping version assignment fixed.
- Compare complete diffs from the same starting tree, including settings, publications, convention, task inputs, templates and plugin code. Count new published coordinates, repeated module lists and recurring edits. Separate release selection from consumer configuration choices. Check whether a direct dependency changes the plugin classpath.
- Reuse [TOOL-249](../work_completed/TOOL-249-selective-release-workflow.md) evidence where equivalent. With distinct retained versions and an advancing processor, compare marker discovery through POM and Gradle metadata with independent JVM, JS and KSP resolution. Keep the processor off application runtime. Check whether the unrelated plugin rebuilds or advances. Exercise a stale template value to identify which check would catch drift.
- Prefer ordinary Gradle declarations when equally clear and safe. Explain any tradeoff between initial migration and later maintenance, including whether the recommendation changes for an existing platform owner. Use disposable builds and local repositories only.

## Plan

1. Reconstruct the two original producer declarations at TestMints af213ca. Sketch the smallest before/after example for each and identify which claims still need a local probe.
2. Exercise the unresolved cases, publish the examples and costs, and bring RoB the decision. Create delivery cards for warranted gaps.

## Execution log

- 2026-12-22 — RoB invited adoption-cost follow-up after TOOL-249. The rehearsal proved the platform works. It left open how much producer configuration a new adopter needs.
