# TOOL-201 — Read the draft asset inventory once per Tagger upload

**Work card protocol: 7**

## Goal

Reduce GitHub round trips for release authors. The upload loop previously performed one full listing per file. In stable #1588, #1592 and #1593 the draft URL to published URL interval was roughly 60–74 seconds including transfer and verification. Only part could be saved.

## Flow

[Tagger](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/TaggerPlugin.kt) creates a draft → [upload arguments](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/tagger/GithubReleaseUploadArguments.kt) list once and upload missing names → this repository verifies the complete set and digests before making it public.

## Constraints and acceptance evidence

Use a recording gh substitute with fresh, partially uploaded and complete drafts. Show one initial listing for multiple files, exact filename matching including dots and spaces, no overwrites and successful retry after partial failure. Listing errors, conflicting uploads and missing or corrupt assets must prevent unsafe publication. Preserve the final independent verification.

## Outcome

One successful inventory read per upload invocation, including retries. No overwrite flag. The first configured path for each basename wins. Deduplicating before the loop replaces tracking successful uploads because a failed upload stops the invocation.

## Component map and test walkthrough

- [TaggerPlugin](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/TaggerPlugin.kt) passes generated files to githubReleaseUpload and makes publication depend on upload. [AdditionalTasksFunctionalTest](../../tools-tests/tagger-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/tagger/AdditionalTasksFunctionalTest.kt) exercises the generated path with spaces and configuration cache reuse in `generatedReleaseAssetIsUploaded`. Its fake now returns a successful empty list. `failedUploadStopsBeforeTheNextAsset` checks the failed task and sole upload.
- [GithubReleaseUploadArguments](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/tagger/GithubReleaseUploadArguments.kt) selects unique basenames and checks whole lines literally. [GithubReleaseUploadCommandTest](../../tools-tests/tagger-plugin-test/src/test/kotlin/com/zegreatrob/tools/tagger/GithubReleaseUploadCommandTest.kt) runs its shell with a recording gh. `retryAfterConcurrentUploadListsOncePerRunAndSkipsOnlyExactNames` checks the call order and exit codes when another uploader wins the second name, then on retry and complete replay. A regex would mistake cli 1X2.zip for cli 1.2.zip. A stale inventory or duplicate basename would add uploads. `failedListingStopsBeforeAnyUpload` catches the old pipeline masking a listing error.
- The [root publish task](../../build.gradle.kts) still calls [verifyUploadedAssets](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/Distribution.kt) before publication. A temporary Gradle test with fake gh returned a missing file and a wrong digest separately. Each fresh API read failed verification before any edit. Matching files reached the notes edit. No live publication.

## Execution log

- 2026-12-21 — TOOL-199 identified the opportunity. Savings were unmeasured.
- 2026-12-21 — A temporary 50 ms delay per fake gh call with two CLI archives, notes and central.zip reduced fresh upload time from 631 to 369 ms and complete reruns from 276/281 to 93/93 ms. Four listings became one, saving 150 ms of simulated delay plus process overhead. Four fresh uploads and zero replay uploads in both versions. Single local comparison before simplifying duplicate handling, no byte transfer or CI speedup estimate.
