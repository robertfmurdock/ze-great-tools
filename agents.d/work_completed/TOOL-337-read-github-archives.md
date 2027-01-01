# TOOL-337 — Read published GitHub archives for Fingerprint planning

**Work card protocol: 8**

## Goal

Let a release owner supply read-only GitHub evidence to archivePublication. RoB chose reader incubation in [TOOL-277](TOOL-277-fingerprint-github-delivery-adapter.md). Keep existing callbacks, offline operation and caller-owned status writes. RoB approved the GitHubComparison overload to avoid binding a reader twice.

## Flow

1. A caller binds the trusted repository, confirmed baseline and comparison directory. Validate the published listing and staged aggregate, manifests and version record. Expose the verified listing before Tools CLI selection.
2. Follow each retained entry back to its original published tag, commit and Central archive. Resolve exact version contexts across status pages on that SHA and return ArchiveEvidence.
3. Bind the initial identities to the receipt. Revalidate mutable facts before approval without overwriting the original. Reject drift before tagging. Publishers still own credentials, reconciliation and clearance.

## Constraints and acceptance evidence

- Cover first release and legacy absence only on explicit trusted evidence. Stop on partial visibility, moved refs, draft, duplicate or missing assets, bad bytes or missing proof. Keep diagnostic preview separate.
- Use ordinary local fixtures for A retained through B into C, two tags at one SHA, interrupted pagination, per-item overrides, legacy deferral, pending and consumed clearance. Compare assignments, reasons, byte totals, marker and BOM dependencies with the callback path. No writes.
- Keep Tools at one root opt-in and two selective requests. Preserve CLI, Dashboard and npm. Measure actual caller edits and request counts against TOOL-277.

## Outcome

[GitHubComparison](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/archive/GitHubComparison.kt) is an incubating input to the existing [archivePublication lifecycle](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/archive/ArchiveRelease.kt). The caller supplies a trusted peeled commit, a previous tag, a repository and the fresh directory populated by compareRelease --github --reports=all --stage-asset=publication-versions.tsv. Keep the directory through approval. The existing evidence callback remains available offline and for an explicitly confirmed first release.

```kotlin
archivePublication(
    policy, sources,
    github = GitHubComparison(repository, tag, commit, directory),
    accompanyingFiles = uniformFingerprints,
)
```

### Component map and test walkthrough

1. [ReleaseComparisonFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/ReleaseComparisonFunctionalTest.kt) compiles the consumer DSL and runs planPublication. interruptedAssetPaginationCannotLeaveAnApprovedPlan lets local gh return parseable output and fail after one page. The consumer must see the specific failure and lose the old receipt. No network reads occur in configuration.
2. [GitHubArchivesTest](../../tools/fingerprint-plugin/src/test/kotlin/com/zegreatrob/tools/archive/GitHubArchivesTest.kt) exercises the same reader against published listings. movedComparisonTagCannotAuthorizeReuse originally passed an unverified missing-record decision. The reader now checks the exact Git ref and peels annotated tags before accepting a known legacy gap. Drafts, duplicate records, missing files and same-length changed bytes fail. confirmedFirstReleaseNeedsNoGitHubHistory uses the existing explicit first-release path.
3. [GitHubCentral](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/archive/GitHubCentral.kt) streams ZIP entries and uses the managed POM and module parsers. [GitHubCentralTest](../../tools/fingerprint-plugin/src/test/kotlin/com/zegreatrob/tools/archive/GitHubCentralTest.kt) catches a stale dependency that passed a header-only check, another SHA, changed payload, absent publication and empty signature. The comparison inventory must match deployed roles. The marker must point to one implementation in the same project and deployment. Signature presence and file digests do not authenticate a PGP signer.
4. [GitHubStatuses](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/archive/GitHubStatuses.kt) reads every page per distinct commit. [GitHubStatusesTest](../../tools/fingerprint-plugin/src/test/kotlin/com/zegreatrob/tools/archive/GitHubStatusesTest.kt) distinguishes 1.0.1 from 1.0.10, pending after clearance from old permission, overrides from channel defaults and Tools deferral from an error. Oldest-wins failed the example. A pending item blocks reuse even when another tag at that SHA succeeded.
5. retainedMarkerAndBomUseTheirOriginalReleaseAndMatchOfflinePlanning compares the complete preview and explicit assignments for C using A's plugin and B's BOM. The reader saves release.json before independent selection. [ArchiveEvidence](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/archive/ReleaseEvidence.kt) includes repository and canonical release identities in the existing plan digest. approvalRejectsReplacedOriginEvenWhenItsBytesAndDeliveryStatesMatch reopens the comparison, changes only A's asset ID and observes rejection with the original listing intact.

### Caller cost and boundaries

The compiled example replaces one evidence argument with one github argument. It adds no reader callbacks, shared adapter or CI listing script against TOOL-277's estimate of 157 shared and 11 workflow lines for a port. The caller still supplies trusted baseline inputs and runs comparison. A first release needs an explicit branch. No migration diff or hosted timing is claimed. Tools and TestMints production callers have zero changed lines. A future Tools switch must remove its prewritten listing and planning dependency on stageDistributionHistory, retain diagnostic preview, CLI, Dashboard and npm wiring, and supply the trusted SHA. Root and producer task requests remain unchanged.

The two-origin fixture uses two ref reads, two release lookups, two paginated asset listings, two downloads and one paginated status read on a shared SHA. A repeat rechecks local ZIPs and refreshes the other seven calls. Each additional page or annotated tag adds a request. The existing planner reads twice and preview verification reads again. No new Gradle invocation, remote write or publisher authority. Hosted adoption, access, throughput and release timing were outside scope.

**Independent review** — A fresh reviewer traced the origin, approval, CLI handoff and tests in about a minute. The foreign marker and missing JAR examples both passed incorrectly before fixes. Also changed whole-ZIP hashing to streaming and froze fixture listings before tampering. The reviewer checked these changes again in about 15 seconds with no outstanding blocker. Token counts unavailable. Subsequent edits were formatting, equivalent Boolean grouping and KDoc.

## Execution log

- 2027-01-01 — RoB selected reader incubation with writes retained by the caller. The [producer topology](../work/TOOL-338-testmints-archive-producer.md) is a separate migration question.
- 2027-01-01 — RoB selected the GitHubComparison overload over exposing a reader and its file inputs separately. Integrated check passed in 5m29s with Kotlin/Native cache warnings. The 19 unit cases took 0.826 s combined. The one new TestKit case took 0.558 s in the 2.332 s ReleaseComparisonFunctionalTest suite (2.695 s in isolation with startup). It buys actual Gradle overload resolution, gh pagination and invalidation of a previous receipt. The cheaper reader tests cannot see those handoffs. The main maintenance cost is compatibility with Central-v1 and the status vocabulary. No rehearsal, release or hosted adoption.
