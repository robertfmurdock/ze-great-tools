# TOOL-221 — Rehearse Fingerprint adoption from setup through release comparison

**Work card protocol: 7**

## Goal

How little code and release knowledge does a customer need to generate and compare fingerprints safely? Show a first-time user how to start with a digest and log, then add project and Maven inventories. Show existing users what they can delete. Record reproducible examples, actual consumer patches and unsupported paths in the [design notes](../selective-publication-ideas.md#customer-code-before-and-after). Treat the single-task proposal and [TOOL-152](../work_completed/TOOL-152-previous-release-assets.md) savings as hypotheses. The maintainer decides whether to support or distribute a feature.

## Flow

1. Start with a disposable Gradle build that produces a Maven publication and has no Tools conventions. Apply Fingerprint and generate a digest and log. Save a baseline outside the build directory and compare an unchanged checkout and a changed artifact at the same version and targets. Start locally without Tagger or GitHub.
2. Add both inventories. Show the incremental configuration to select the right publications, include them in the digest and explain a difference. Compare today's [generation and reporting APIs](../../tools/fingerprint-plugin/README.md#include-maven-files-in-the-aggregate-digest) with the smallest credible alternative. Identify which choices require customer knowledge.
3. In disposable copies of Tools and Jsmints as shipped, exercise a local prototype of the [proposed comparison](../selective-publication-ideas.md#proposed-comparison-contract) against saved files and simulated downloads. Trace previous-version lookup through the match flag, report requests, explanations and retained files. Repeat Jsmints with both inventories.
4. Stop at the caller's version decision. [TOOL-222](TOOL-222-fingerprint-release-assets-trial.md) independently examines attaching candidate files to a release.

## Constraints and acceptance evidence

- Show the complete first-use configuration and before-and-after patches for existing consumers. Separate one-time setup, recurring workflow code and the incremental cost of both inventories. Count nonblank lines added, removed and retained at equivalent behavior. Include settings, catalogs, credentials setup, targets, included builds and any helper code. List filenames, flags, ordering and failure decisions the customer still owns. Identify work moved elsewhere.
- Check an ordinary edit and a Maven-only change against the expected files. Use the [coverage audit](../../tools/fingerprint-plugin/README.md#audit-maven-publication-coverage) to distinguish ease of setup from accurate coverage. Reuse the [Jsmints evidence](../fingerprint-dogfooding.md#jsmints-coverage-audit) where applicable. [TOOL-220](TOOL-220-fingerprint-pipeline-coverage.md) investigates ongoing coverage feedback separately.
- Exercise the [six cases](../selective-publication-ideas.md#worked-consumer-flow) and a failed current producer. Only verified equality can force a snapshot. Skip report downloads on a match, preserve successful siblings on failure and keep credentials out of results. Check Tools can still read the staged Maven inventory and retry publication versions. Inspect Jsmints' retained best-effort upload wiring.
- Explain which customer responsibilities the prototype eliminates beyond what documented defaults and existing providers achieve. Record local versus simulated CI limits. No live releases, real tokens, client migration, permanent prototype or API commitment.

## Plan

1. Establish the fresh consumer example and measure the additional work to get trustworthy inventory comparisons.
2. Rehearse the two-file Jsmints path and both four-file builds. Report the smallest supported setup observed, remaining adoption costs and any tradeoffs in failure handling.
