# TOOL-141 — Retry missing Maven publications from GitHub release assets

**Work card protocol: 6**

## Goal

Let a maintainer repair a published [Tools BOM](../../tools/tools-bom/build.gradle.kts) that references modules missing from Maven Central after a failed deployment. Preserve everything needed for republication in GitHub Releases and retry from those original files without rebuilding or issuing a new version. Keep asset preparation and recovery together on this card.

## Flow

1. Today the [root release](../../build.gradle.kts) validates GitHub downloads and fingerprints. [TOOL-139](../work_completed/TOOL-139-confirmed-publication-history.md) found a failed Central deployment with a tag but no GitHub release. That incident illustrates the ordering risk. It did not establish that a broken BOM shipped.
2. Before a Maven deployment can partially succeed, save its complete publication files in GitHub Releases. Include the BOM, module and platform artifacts, Maven and Gradle metadata, signatures and checksums as applicable. Identify the source revision, exact coordinates, destination and file digests. Verify retrieval before proceeding. Determine how to preserve these assets without advancing the [comparison baseline](../selective-publication-ideas.md#comparison-baseline) prematurely.
3. A maintainer selects the affected BOM version. Trace each required version to its original release assets, including versions retained from earlier releases. Show which publications are already present, missing, conflicting or uncertain and which can safely be retried.
4. On explicit request, retry only missing publications from verified assets through the existing Maven publication infrastructure. Report any unresolved coordinates and why they remain blocked. Verify that a consumer using the original BOM can resolve the affected dependencies.

## Constraints and acceptance evidence

- Rehearse against an isolated repository. Interrupt deployment after the BOM and one module arrive. Show a fresh consumer failing on the missing module, then resolving the intended versions after repair using only retained release files as publication inputs. Include a retained version from a prior release.
- Compare uploaded files with the original digests. Leave existing publications untouched. Repeat recovery and verify zero additional uploads. Do not rerun the full release, retag or publish to unrelated channels.
- Exercise missing or corrupt assets, conflicting remote content and uncertain deployment status. Explain what the operator can check next without attempting an unsafe upload. Distinguish deliberate omissions from failed deployment.
- Verify the GitHub asset lifecycle and Central retry restrictions before choosing the mechanism. Identify any limits an isolated rehearsal cannot prove, including pending staging operations. No live publication or incident recovery is authorized by this card.

## Plan

1. Trace release ordering and the files sent to Central. Establish where to retain the complete deployment and how to find it after failure, even if the normal GitHub release never completes. Check asset size limits and avoid storing credentials or private keys.
2. Preserve and verify the release assets, then provide a read-only recovery preview that maps BOM constraints to the original files and current deployment state.
3. Add the operator-triggered retry and recovery instructions. Rehearse interruption, repair and repeat execution through consumer resolution.

## Execution log

- 2026-12-19 — The maintainer chose GitHub release assets for routine comparisons and requested a separate crisis recovery path. Preparing those assets for republication and consuming them during repair belong to this same outcome. The storage layout and retry entry point remain open.
