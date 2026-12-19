# TOOL-152 — Investigate previous GitHub release asset retrieval in Tagger

**Work card protocol: 6**

## Goal

Should [Tagger](../../tools/tagger-plugin/README.md) offer reusable read-only retrieval of previous release assets, or should this repository keep retrieval in its workflow or build? Give the maintainer evidence to decide ownership before adding another baseline consumer in [TOOL-143](TOOL-143-release-publication-versions.md). That work can proceed independently.

## Flow

1. Trace how the [workflow](../../.github/workflows/main.yml) obtains Tagger's previous version, downloads named assets and passes files to Gradle. Check which version and asset capabilities [Tagger](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/TaggerPlugin.kt) already exposes.
2. Compare the current workflow, a shared repository step and a possible Tagger capability using one version and multiple named files. Include a consumer with no Fingerprint dependency.
3. Report what each option can distinguish, its local and CI requirements, adapter impact and maintenance cost. Recommend a scope or retaining the current approach. Adoption stays with the maintainer.

## Constraints and acceptance evidence

- Preserve the aggregate decision and [unavailable comparison](../work_completed/TOOL-146-release-fingerprint-assets.md) for older releases. A stale file must never stand in for the requested version.
- Use local fixtures to probe a complete release, absent release, missing asset among siblings, failed authentication and interrupted download. Record which failures are distinguishable and what a second run sees. Separate observed behavior from API proposals and unverified live GitHub behavior.
- Compare credential handling, GitHub CLI dependency, repeat downloads, version consistency, Gradle and CLI support and the cost of a public contract. Keep file interpretation with callers. No release writes, new maintained tooling or API commitment.

## Plan

1. Map current callers and reproduce the important success and failure paths.
2. Compare ownership options against the evidence and record the recommendation, limits and open decisions.

## Execution log

- 2026-12-19 — The workflow invokes previousVersion in three steps and downloads four fingerprint files. Tagger already accepts outgoing assets. Whether it should own retrieval remains open.
