# TOOL-228 — Use Fingerprint’s compareRelease in Tools CI

**Work card protocol: 7**

## Goal

Make the safest complete Fingerprint integration the easiest to adopt. Replace the manual fingerprint downloads and comparisons in the [Tools workflow](../../.github/workflows/main.yml) with the public [compareRelease task](../../tools/fingerprint-plugin/README.md#compare-a-release). Give other maintainers a working example that preserves Tools’ release gates.

## Flow

1. On a build, resolve the previous version once. Preserve the distinction between confirmed first release and uncertain history. Only for a trusted numeric tag, pass the version and a fresh empty absolute staging directory to comparison and retain both for planning.
2. Run `./gradlew -q --continue -Pversion="$PREVIOUS_VERSION" :compareRelease --github --directory="$PREVIOUS_ASSETS" --reports=all --export-match` with release targets. Start each decision at false. Keep comparison optional. In the separate required `calculateVersion` step, force a snapshot only on a successful comparison step with its own true export.
3. On stable builds, reuse the staged evidence for [planned publication](../context/GITHUB_ACTIONS_PLAYBOOK.md#planned-tools-publication). Preserve the separate versions retry, release listing, candidate save at the calculated version, preview and delivery checks. Snapshots still skip stable preparation.

## Constraints and acceptance evidence

- Compare the current workflow with the delivered diff. Record customer-maintained lines, repeated choices, Actions steps and Gradle launches on match and non-match in the [release cycle review](../selective-publication-ideas.md#release-cycle-review). Explain differences in retries, report presentation and remaining shell code. Keep release policy and plugin API unchanged.
- Exercise the actual decision inputs with local staged files or a disposable download stand-in. Show match without report downloads, POM-only difference with diagnostics, missing digest, failed producer, and failure after export. Only the successful match passes true. Check skipped comparison for first release and uncertain history separately. Required calculation failure must stop delivery.
- Verify the workflow parses after removing shared YAML anchors. The versions download currently reuses the Maven retry block. Show that a listed but incomplete Maven transfer still blocks stable planning and uncertain history cannot become confirmed absence. Reuse existing checks and the [comparison rehearsal](../selective-publication-ideas.md#single-task-rehearsal) where representative. Document local versus hosted limits. No publishing or release dispatch.

## Plan

1. Trace the current workflow through version calculation and stable preview, including all consumers of the staged directory. Capture the before counts.
2. Switch retrieval, comparison and the guarded version input together. Preserve independent downloads and validate both release paths before recording the measured change.

## Execution log

- 2026-12-21 — Requested as the first application of the [worked guide](../../tools/fingerprint-plugin/README.md#work-through-a-java-release). The scope and handoff investigations can proceed independently.
