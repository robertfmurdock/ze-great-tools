# TOOL-165 — Verify the calculated version and commit automatically at tag time

**Work card protocol: 6**

## Goal

Let a maintainer keep passing the version through any build they choose. Tagger remembers which commit justified that version and checks it before tagging. In one checkout the caller coordinates no extra value. Across transient runners the caller transfers one inspectable file.

[TOOL-157](../work_completed/TOOL-157-assess-tagger.md) reproduced the risk. Two successive commits both calculated 1.3.0. Tagging the first result after HEAD advanced tagged the second commit. Recalculating and comparing version strings misses this.

## Flow

1. **Calculate.** With verification enabled, resolve the full Git object ID used for history. Detect movement during calculation. Record the successful decision in a portable scratch file containing at least the exact version and commit. Report where it was saved without changing version-only stdout. Keep snapshot reasons and warnings visible.
2. **Build.** The caller still passes an ordinary version to the build. For example, with policy configured once in the repository, the same checkout can run:

   ```sh
   set -e
   version=$(tagger calculate-version)
   ./gradlew clean build -Pversion="$version"
   case "$version" in
     *SNAPSHOT*) exit 0 ;;
     *) tagger tag --version="$version" ;;
   esac
   ```

   Run each step only after success and tag only stable releases. Prefer a worktree-specific Git metadata path that survives clean, leaves Git status clean and isolates linked worktrees. Allow an explicit file path for CI artifacts and concurrent release attempts.
3. **Transfer when needed.** The calculation job uploads the file from its reported path with the build artifacts. The tagging job checks out the intended revision, restores that same run's file and points Tagger at it. Expose the path as an Action output and accept it as an input. A fresh calculation on the receiving runner would erase the evidence of drift.
4. **Tag.** Automatically read the record. Compare the requested version and current HEAD with the recorded pair before same-commit shortcuts or writes. On mismatch show expected and actual values and stop regardless of warning policy. Restore the tested checkout and matching record or calculate and rebuild. Create the annotated tag against the verified object ID even if HEAD moves after validation.
5. **After tagging.** Git retains the durable boundary that Digger can interpret as a completed contribution. Keep contribution analysis out of Tagger. Neither tool needs to run the other. The file checks source identity only. It cannot prove clean build inputs, artifact contents, trusted origin or successful remote delivery.

## Policy and recovery

Disabled remains the current default. Any switch requires a separate decision through [TOOL-156](../work/TOOL-156-january-major-removals.md).

| Mode | Missing file | Wrong version, wrong commit or invalid file |
| --- | --- | --- |
| Disabled | Proceed without provenance | Ignore the file |
| Required, proposed next-major default | Stop with transfer instructions | Stop |

All modes retain existing branch, snapshot, collision and Git failure rules. Keep an explicit opt-out for externally managed versions. Distinguish an absent file from an unreadable or malformed one. Example recovery guidance:

```text
Cannot verify 1.3.0. No calculation record found at <resolved path>.
If calculation ran on another runner, upload the file reported by that step
and restore it here from the same build. Use --provenance-file=<path>
to select the restored file. Do not recalculate just to recreate it.
For an intentionally independent version, use --provenance=disabled.
```

## Constraints and acceptance evidence

- Resolve file lifetime before implementation. A second calculation at B for the same version must not silently authorize tagging B for a build of A. Compare refusing replacement with explicit per-attempt paths. Show how to start over, retry after a failed push and recover from interrupted writes. Keep exploratory queries and previews from replacing active evidence. Test this repository's forced snapshot Action smoke step between Gradle calculation and release.
- Extend [shared scenarios](../../tools-tests/tagger-test/src/commonMain/kotlin/com/zegreatrob/tools/tagger/TagTestSpec.kt). Calculate at A, advance a clean tracking branch to B with identical version, then request the first tag. Require failure with neither ref created and no publication, including Gradle finalizers. Also cover an existing tag at B and movement after validation. On unchanged A verify the build version and peeled local and bare origin IDs. A local ref after push failure cannot prove remote success.
- Repeat across fresh checkouts with missing, restored, mismatched and corrupt records. Verify the diagnostic gives the actual lookup path and actionable transfer steps. Exercise disabled behavior with an externally supplied version and stale file. Retain detached, warning, snapshot and conflict scenarios.
- Share record interpretation and validation in common Kotlin. Exercise CLI flags and settings, Gradle tasks and extension queries, and the Action with a compatible npm build. Keep plain output, JSON consumers and public Gradle signatures compatible. Verify common JVM and Node specs, TestKit with simulated GitHub, JVM and Linux x64 archives and local macOS ARM64. Coordinate with [TOOL-164](../work_completed/TOOL-164-tagger-action-policy.md) without requiring its policy changes.

## Outcome

Verification is opt-in on the current major. The 5.14.0 CLI and Action shipped. Gradle passed TestKit and an independent consumer build using a local Maven repository. The [publication pause](TOOL-136-pause-maven-publishing.md) withheld the public plugin. [TOOL-156](../work/TOOL-156-january-major-removals.md) tracks the first public plugin check and the separate default decision.

## Component map

1. **Calculate.** The [CLI command](../../command-line-tools/tagger-cli/src/commonMain/kotlin/com/zegreatrob/tools/tagger/cli/CalculateVersion.kt) and [Gradle task](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/tagger/CalculateVersion.kt) pass policy and path to [ChangeType](../../tools/tagger-core/src/commonMain/kotlin/com/zegreatrob/tools/tagger/core/ChangeType.kt). It pins the history read and checks HEAD before [CalculationRecord](../../tools/tagger-core/src/commonMain/kotlin/com/zegreatrob/tools/tagger/core/CalculationRecord.kt) saves or compares the pair. Platform file operations handle exclusive creation. The common parser rejects partial records.
2. **Build.** [TaggerPlugin](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/TaggerPlugin.kt) wires [TaggerExtension](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/tagger/TaggerExtension.kt) into both tasks. The build consumes the version independently of the worktree file. Queries leave that file alone.
3. **Transfer when needed.** The [Action](../../action.yml) exposes the CLI calculation path and forwards the restored path to npm Tagger. The caller transports the file.
4. **Tag.** The [CLI](../../command-line-tools/tagger-cli/src/commonMain/kotlin/com/zegreatrob/tools/tagger/cli/Tag.kt) and [TagVersion](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/tagger/TagVersion.kt) reach the [core tag operation](../../tools/tagger-core/src/commonMain/kotlin/com/zegreatrob/tools/tagger/core/Tag.kt). It verifies the pair before checking existing tags and passes the checked ID to Git.
5. **After tagging.** The annotated tag records the target. The [guide](../../tools/tagger-guide/src/commonMain/resources/help/tagger-guide.md) separates retrying a failed push from starting a new calculation.

## Test walkthrough

1. **Calculate.** [`requiredCalculationSurvivesForcedSnapshotAndTransfersToAnotherCheckout`](../../command-line-tools/tagger-cli/src/jvmTest/kotlin/com/zegreatrob/tools/tagger/cli/TaggerActionTest.kt) starts with a stable 1.0.1. In [`movementDuringHistoryReadPreventsSavingACalculation`](../../command-line-tools/tagger-cli/src/commonTest/kotlin/com/zegreatrob/tools/tagger/cli/TagCommandTest.kt) a moving HEAD prevents saving evidence.
2. **Build.** [`requiredCalculationSurvivesCleanInLinkedWorktreeWithoutTouchingPrimaryRecord`](../../tools-tests/tagger-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/tagger/AdditionalTasksFunctionalTest.kt) keeps the linked checkout’s evidence through clean and protects the primary checkout.
3. **Transfer when needed.** The Action scenario above gets no file output from the forced snapshot, restores the stable record in another checkout and checks both peeled tags. [`freshCheckoutRejectsMissingIncompleteAndWrongVersionRecordsBeforeTagging`](../../command-line-tools/tagger-cli/src/jvmTest/kotlin/com/zegreatrob/tools/tagger/cli/TaggerActionTest.kt) covers failed transfers. [`disabledOverrideIgnoresStaleSettingsRecordForExternalVersion`](../../command-line-tools/tagger-cli/src/jvmTest/kotlin/com/zegreatrob/tools/tagger/cli/TaggerActionTest.kt) preserves independent versioning.
4. **Tag.** In [`requiredVerificationKeepsFirstCalculationWhenAnotherCommitYieldsSameVersion`](../../tools-tests/tagger-test/src/commonMain/kotlin/com/zegreatrob/tools/tagger/TagTestSpec.kt) recalculation and tagging at B both report A and B. Neither repository gains 1.3.0. [`requiredVerificationRejectsDriftEvenWhenTheNewCommitAlreadyHasTheRequestedTag`](../../tools-tests/tagger-test/src/commonMain/kotlin/com/zegreatrob/tools/tagger/TagTestSpec.kt) closes the existing-tag shortcut. In [`requiredVerificationBlocksReleaseFinalizersAfterCheckoutMoves`](../../tools-tests/tagger-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/tagger/AdditionalTasksFunctionalTest.kt) the query still returns 1.3.0 but tag fails and neither publication task runs under `--continue`.
5. **After tagging.** [`movementDuringAnnotatedTagCreationLeavesBothTagsOnVerifiedCommit`](../../command-line-tools/tagger-cli/src/commonTest/kotlin/com/zegreatrob/tools/tagger/cli/TagCommandTest.kt) checks both refs after late movement. [`nativeTagVerifiesJvmCalculationBeforePushingAnnotatedTagToLocalOrigin`](../../command-line-tools/tagger-cli/src/jvmTest/kotlin/com/zegreatrob/tools/tagger/cli/NativeDistributionTest.kt) checks that a native consumer pushes the JVM calculation’s annotated tag.

## Execution log

- 2026-12-20 — RoB proposed a scratch file automatically consumed at tag time to avoid coordinating a second value throughout the build. He favors validation by default in the next major, an explicit opt-out and clear guidance for transient runners. Required mode on missing evidence is proposed for review. No breaking change approved.

- 2026-12-20 — RoB chose disabled and required only. Keep one record per worktree by default, reuse an identical pair, refuse replacement, and keep it through retries. Choose a new path for an independent attempt or discard the old record explicitly and rebuild. Snapshots, previews and extension queries leave it alone. Missing evidence cannot safely distinguish a transfer failure from an independent version.
- Local implementation — [CalculationRecord](../../tools/tagger-core/src/commonMain/kotlin/com/zegreatrob/tools/tagger/core/CalculationRecord.kt) uses exclusive creation and validates the complete pair on reuse. Partial files fail closed. [Calculation](../../tools/tagger-core/src/commonMain/kotlin/com/zegreatrob/tools/tagger/core/ChangeType.kt) pins describe and log and checks HEAD again. [Tag](../../tools/tagger-core/src/commonMain/kotlin/com/zegreatrob/tools/tagger/core/Tag.kt) verifies before the same-commit shortcut and passes the object ID to Git. The [guide](../../tools/tagger-guide/src/commonMain/resources/help/tagger-guide.md) covers transfer, abandoned attempts and explicit push recovery.
- [Shared tests](../../tools-tests/tagger-test/src/commonMain/kotlin/com/zegreatrob/tools/tagger/TagTestSpec.kt) reproduce identical 1.3.0 decisions on a tracking branch, including a pre-existing local tag. Both IDs must appear on failure. [Timing tests](../../command-line-tools/tagger-cli/src/commonTest/kotlin/com/zegreatrob/tools/tagger/cli/TagCommandTest.kt) move HEAD during history reading or immediately before tag creation. [TestKit](../../tools-tests/tagger-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/tagger/AdditionalTasksFunctionalTest.kt) caught Gradle treating a linked worktree’s .git file as a directory. The resolved directory survives clean. A moved checkout blocks simulated GitHub and publish finalizers under --continue.
- [Action tests](../../command-line-tools/tagger-cli/src/jvmTest/kotlin/com/zegreatrob/tools/tagger/cli/TaggerActionTest.kt) used the local npm tarball, a fresh clone and an explicit restored path. A separate isolated Gradle calculation at 89c11d9b produced 5.14.0, the actual Action step returned 5.14.0-SNAPSHOT (FORCED), and Gradle release built 5.14.0. Local and bare origin tags peeled to 89c11d9b. The extracted Linux x64 command repeated calculation and tagging in network-disabled Docker. The [macOS ARM64 comparison](../../command-line-tools/tagger-cli/src/jvmTest/kotlin/com/zegreatrob/tools/tagger/cli/NativeDistributionTest.kt) consumed a JVM calculation and checked the annotated origin tag. Versions used for local builds are fixtures.
- 2026-12-20 — [TOOL-179](../work_completed/TOOL-179-release-manifest-wait.md) unblocked [5.14.0](https://github.com/robertfmurdock/ze-great-tools/releases/tag/5.14.0) at 2d42499e. The released JVM ZIP calculated 5.14.0 and recorded that commit in an isolated clone. The tagged Action step with the GitHub release npm tarball verified the pair and pushed to a local bare origin. Its tag peeled to 2d42499e. npm reported matching SHA-512 integrity. The release record lists the Tools plugin as unknown during the pause, so 5.14.0 cannot establish Gradle plugin availability.
- 2026-12-20 — An independent Gradle build resolved the plugin marker and implementation built from 2d42499e in an isolated Maven repository. Repeating calculateVersion returned 5.14.0. A fresh clone received only the record from the calculating checkout. The released Action with npm 5.14.0 tagged 2d42499e on the local bare origin. Gradle rejected a missing record with its resolved path and transfer guidance and rejected 5.14.1 against 5.14.0. This tests packaging and interoperability locally. Public resolution remains unverified.
