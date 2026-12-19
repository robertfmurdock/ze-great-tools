# TOOL-143 — Record applicable Maven and plugin versions in GitHub Releases

**Work card protocol: 6**

## Goal

Let a consumer find the applicable Tools BOM and plugin versions for a release. Give the next build a machine-readable record of which versions to reuse across releases.

## Flow

1. The [release workflow](../../.github/workflows/main.yml) resolves the previous version once through Tagger and shares successful downloads of that release's version record and fingerprint assets under the [comparison baseline decision](../selective-publication-ideas.md#comparison-baseline).
2. Gradle combines the prior record with this release's publication choices. Record the applicable version and originating release per Maven coordinate and plugin ID, distinguishing Central and Portal. Mark newly selected, retained and unknown entries.
3. Attach the record to the [GitHub release](../../build.gradle.kts) and show consumers which BOM to import and which versions to put in the plugins block.

## Constraints and acceptance evidence

- Retry after a missing or interrupted download with old files present. Verify consumers see only complete files from the requested release. A missing version record or publication manifest must leave a successful aggregate comparison intact. Only the aggregate controls the snapshot decision.
- Start with today's full release selection. Stage a full A and a selective B with an unchanged BOM and one advanced plugin. Verify B identifies the BOM from A and the plugin from B.
- Handle a first release, a missing GitHub release, an unreadable record and a retired coordinate. Never infer a retained version solely from the previous tag. A full selection can establish a new record without prior data.
- Check [BOM](../../tools/tools-bom/build.gradle.kts) coverage against documented direct dependencies and generated constraints. Explain exclusions. Verify a reader can find the BOM and plugin versions without inferring them from the GitHub tag.
- No routine registry lookup or claim of successful retrieval. [TOOL-139](../work_completed/TOOL-139-confirmed-publication-history.md) documents partial delivery. [TOOL-141](TOOL-141-retry-maven-publication.md) owns recovery payloads and retries.

## Plan

1. Generate the record and consumer summary from the current publication graph and prior assets. Check full, mixed and unavailable inputs locally.
2. Consolidate retrieval in the workflow and include both outputs in release preparation. Validate the round trip through the next build and the retry cases. Document discovery and the limits of the record.

## Execution log

- 2026-12-19 — The maintainer selected GitHub release assets as the baseline. [TOOL-138](../work_completed/TOOL-138-selective-release-consumers.md) showed that BOM constraints and plugin version requests need separate treatment.
- 2026-12-19 — After reviewing [TOOL-152](../work_completed/TOOL-152-previous-release-assets.md), the maintainer agreed to consolidate retrieval here and leave Tagger’s public API unchanged.
