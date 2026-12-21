# TOOL-221 — Rehearse Fingerprint release comparison as a customer

**Work card protocol: 7**

## Goal

Can existing Fingerprint users replace their incoming release wiring with one comparison task without sacrificing diagnostics or safe retries? Record actual consumer patches, remaining setup and any unsupported paths in the [design notes](../selective-publication-ideas.md#customer-code-before-and-after). Use [TOOL-152](../work_completed/TOOL-152-previous-release-assets.md) estimates as hypotheses. The maintainer decides whether to implement or distribute a supported feature.

## Flow

1. In disposable copies, start with Tools and Jsmints as shipped. Exercise a local prototype of the [proposed comparison](../selective-publication-ideas.md#proposed-comparison-contract) at the resolved previous version and target selection.
2. Compare against saved files and simulated downloads. Observe the match flag, report requests, explanations and retained files. Check Tools can still read its staged Maven inventory. Stop before any release or upload.
3. Repeat Jsmints with both inventories. Show all consumer changes including setup outside the root build and workflow.

## Constraints and acceptance evidence

- Compare actual added and removed lines and remaining decisions against the same behavior. Count any new catalog, credential, target or included-build wiring separately. Check the retained publication-version retry path and Jsmints best-effort upload configuration by inspection.
- Exercise the [six cases](../selective-publication-ideas.md#worked-consumer-flow) and a failed current producer. Check successful siblings remain usable, failed transfers cannot match, only non-matches need report downloads and no credentials enter results. Record any differences between local and CI use.
- No live releases, real tokens, client migration, permanent prototype or API commitment. Distinguish simulated evidence from hosted behavior.

## Plan

1. Reproduce the two-file Jsmints path and compare its customer patch to current wiring.
2. Exercise both four-file builds and report which responsibilities can move behind a supported boundary.
