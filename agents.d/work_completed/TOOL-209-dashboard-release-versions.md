# TOOL-209 — Retain unchanged Dashboard versions and link them from each release

**Work card protocol: 7**

## Goal

Let consumers open any new stable GitHub release and see which Dashboard plugin version to apply alongside the listed CLIs. Avoid prompting catalog updates for unchanged Dashboard releases. See [Dashboard versions](../context/GRADLE_PLUGIN_ARCHITECTURE.md#dashboard-versions) for the adopted policy.

## Flow

1. [Publication planning](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PreviewPublication.kt) compares Dashboard with its verified origin. [Version generation](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/GeneratePublicationVersions.kt) records either the new candidate or the retained version and original tag.
2. [Draft verification](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/Distribution.kt) combines the unchanged cli-downloads.md with the Dashboard request from the verified publication record.
3. The release page serves as a version index. Show selected or retained, link the exact Plugin Portal version and originating GitHub tag, and give a copyable plugins block request. For example, a later release retaining [Dashboard 5.13.0](https://plugins.gradle.org/plugin/com.zegreatrob.tools.dashboard-test-summary/5.13.0) would link [tag 5.13.0](https://github.com/robertfmurdock/ze-great-tools/releases/tag/5.13.0) and show `id("com.zegreatrob.tools.dashboard-test-summary") version "5.13.0"`. The Maven BOM does not select plugins.
4. Only selected versions need a new JAR and Portal submission. Operators retry at the origin. The release page can precede distribution, so distinguish a new selection from confirmed availability.

## Constraints and acceptance evidence

- Exercise first selection, unrelated release, second consecutive skip, binary change and metadata-only change. Check the rendered page against both records and resolve the retained request from a standalone consumer. Both skips link directly to the same origin. Preserve existing CLI instructions.
- Verify origin evidence and public resolution before reuse. Failed delivery, missing assets, conflicting metadata or pending review must prevent unsafe reuse. Exercise selected-tag staging and binary comparison, retained delivery without a local JAR or upload, and accurate workflow reporting without registry writes.

## Outcome

[Release lookup](../../README.md#finding-release-versions) and [installation](../../tools-plugins/dashboard-test-summary/README.md#install) explain how to pin Dashboard. The first prepared candidate after a legacy origin establishes the declaration evidence required for later skips.

## Execution log

- 2026-12-21 — Following TOOL-205, RoB proposed using the release page like a BOM for version discovery, following the CLI precedent of naming and linking retained versions. Scope here is Dashboard alongside existing CLI entries.

- 2026-12-21 — The Portal rewrites marker POMs. Compare the exact implementation mapping, preserve listing inputs separately and normalize only the implementation's own version and file references. The standalone consumer used the generated retained request for 5.18.2 and reported one passing XML test. Public files at 5.13.0 and 5.18.2 produced equal payloads with a common declaration fixture.
- Independent read-only review prompted stricter marker validation, checking the candidate digest against the draft JAR and excluding the publisher graph on retained plans. Review took about a minute. Token usage unavailable.

## Component map and test walkthrough

1. The [stable graph](../../build.gradle.kts) saves [Dashboard inputs](../../tools-plugins/dashboard-test-summary/build.gradle.kts) and binds their digest to the candidate receipt. Prepared preview uses [DashboardPublication](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/DashboardPublication.kt). In [DashboardPublicationTest](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/DashboardPublicationTest.kt), `consecutiveSkipsVerifyTheOriginalSelectionUntilBinaryOrMetadataChanges` checks both origin lookups, a changed JAR and a subsequent variant-only change. `onlySuccessfulDeliveryWithMatchingPublicFilesAllowsReuse` rejects failure, pending, conflicting and missing public data. `extraMarkerDependenciesAndTestOnlyImplementationsCannotAuthorizeReuse` caught both invalid marker shapes.
2. [PublicationVersionsTest](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/PublicationVersionsTest.kt) exercises the generator with an independent retained Dashboard row in `plannedReleaseRetainsDashboardPluginAndMarkerWhileAdvancingCore`. `releasePagePreservesCliNotesAndLinksTheRecordedDashboardRequest` renders one selection and two skips from parsed TSV, checking the summary request, exact links, CLI prefix and availability warning.
3. [DistributionTest](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/DistributionTest.kt) checks selected assets in `selectedLibraryAndRetainedPluginDoNotRequireEachOthersArchives` and an empty Dashboard list in `retainedDashboardNeedsNoArchiveAtTheLaterTag`. Stable dry runs with 9.9.6 selected and a simulated retained assignment staged and verified both, selecting publishPlugins only for the former. Snapshot plugin release omitted publication. With publisher actions blocked, a staged retained fixture completed without a JAR and a selected mismatch failed the binary check.
4. [Dashboard release](../../tools-plugins/build.gradle.kts) reports a retained origin or successful submission to [Actions](../../.github/workflows/main.yml). Missing output still reports failure after GitHub publication. Reviewed the workflow conditions locally. No remote status, draft or registry writes. A live retained release requires a future origin carrying the new evidence file.
