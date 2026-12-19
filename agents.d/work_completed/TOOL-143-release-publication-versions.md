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
- No routine registry lookup or claim of successful retrieval. [TOOL-139](TOOL-139-confirmed-publication-history.md) documents partial delivery. [TOOL-141](../work/TOOL-141-retry-maven-publication.md) owns recovery payloads and retries.

## Outcome

Stable GitHub releases include [consumer instructions](../../README.md#finding-release-versions) and two version assets. The existing full selection and temporary pause remain in force. [TOOL-144](../work/TOOL-144-preview-selective-publication.md) and [TOOL-145](../work/TOOL-145-selective-maven-release.md) own future selective planning and deployment.

## Execution log

- 2026-12-19 — The maintainer selected GitHub release assets as the baseline. [TOOL-138](TOOL-138-selective-release-consumers.md) showed that BOM constraints and plugin version requests need separate treatment.
- 2026-12-19 — After reviewing [TOOL-152](TOOL-152-previous-release-assets.md), the maintainer agreed to consolidate retrieval here and leave Tagger’s public API unchanged.
- 2026-12-19 — Reused the current Tools manifest for Central coordinates and six Portal IDs via their markers. Dashboard is the separate Portal-only release in tools-plugins and advances during the pause. A tag alone would incorrectly advance every skipped entry.
- 2026-12-19 — Whole-change review covered Gradle inputs and outputs, release task selection, TestMints scenarios and documentation. Independent review (elapsed time and token count unavailable) prompted a snapshot dry run that found the generator in the graph. Restricted the assets to stable releases. Kept Kotlin test assertions consistent with the existing tools-plugins suite. IDEA found no README problems.

## Component map and test walkthrough

1. **Workflow.** The [Build job](../../.github/workflows/main.yml) shares one Tagger result and a fresh runner directory. Each gh invocation promotes its own completed file. Ran the extracted step with real Tagger, gh and aggregate comparison at 5.11.2 against a local HTTPS fixture, keeping earlier directories. Complete → missing publication and version files → interrupted publication → 404 → complete exposed 4, 2, 3, 0 and 4 requested files. Only the 404 lost the aggregate match. Partial bytes remained under a staging name. No hosted run or registry writes.
2. **Preparation.** The [root](../../build.gradle.kts) supplies the same pause decision as release and the current manifest to the [private task](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/GeneratePublicationVersions.kt). The [TestKit scenario pausedBuildReusesCentralAndToolsPluginVersionsButAdvancesDashboard](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/PublicationVersionsTest.kt) feeds the first generated file to the next build and checks distinct marker and Portal rows plus Dashboard. The [version model](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PublicationVersions.kt) iterates current keys only. In the same suite, nextReleaseRetainsBomAdvancesPluginAndOmitsRetiredModule checks exact rows and consumer snippets after a mixed selection. unavailableBaselineLeavesSkippedBomUnknown checks blank fields for malformed, truncated and wrong-tag inputs.
3. **Validation and consumer.** Stable check with linuxX64 selected generation and validation in a dry run. Release dry runs selected generation at 5.11.1 and omitted it at 5.11.2-SNAPSHOT. Ran validateGithubReleaseAssets at 5.11.1 with staged Linux archives, first without a record and then with a synthetic full 5.11.0 baseline. During the pause the summary changed from unknown to 5.11.0 for the BOM and six Tools plugins, keeping Dashboard at 5.11.1. The TSV covered 50 Central coordinates and seven Portal IDs. This proves local preparation only.
4. **BOM.** Generated 5.11.1 POM and Gradle constraints matched the eight declared projects, including [Digger JSON and model](../../tools/digger-plugin/README.md#read-and-write-contributions-in-kotlin). The BOM aligns multiplatform roots and selected plugin implementations. Target artifacts follow variant selection. Plugin markers use explicit versions. Guides, internal dependencies and build platforms have no documented direct consumer requirement. No new constraints or API commitments.
