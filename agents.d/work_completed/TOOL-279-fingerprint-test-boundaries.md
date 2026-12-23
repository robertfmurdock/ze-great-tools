# TOOL-279 — Make fingerprint rules readable without repeated Gradle builds

**Work card protocol: 7**

## Goal

Fingerprint maintainers can run individual examples of publication identity, comparison failures and signed replay decisions close to their owners. Keep real build coverage for the handoffs that can fail independently. Preserve plugin behavior and supported APIs.

## Flow

- Caller runs aggregateFingerprints or comparePublicationFingerprints. The task reads saved manifests, checks compatibility and contributes Maven files to the digest or reports differences.
- Caller changes a buildSrc convention. Generated Java and KMP artifacts feed the fingerprint and project comparison.
- Caller retries a signed release. Staging checks producer inputs and saved evidence before allowing delivery.

## Constraints and acceptance evidence

Keep task-level checks for digest inclusion, rejected input, stale report replacement, generation bypass, cache reuse, artifact selection and suppression of uploads. Direct examples must distinguish each reason for rejection. Compare Gradle XML durations and repeated work, allowing for startup and cache noise. No rehearsal or public API change.

## Outcome

Maintainers can run `:tools:fingerprint-plugin:test --tests '*PublicationManifestTest' --tests '*SignedReplayTest'` without TestKit builds. Signed replay uses local gpg and gpgv. The regular functional suite still exercises Gradle and release wiring.

## Component map and test walkthrough

- Aggregate and comparison callers. [FingerprintAggregateCompareFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/FingerprintAggregateCompareFunctionalTest.kt) checks the exact shell indicator and task outcome for a configured match, a mismatch and a property-supplied match. A mismatch now requires comparison to produce the current aggregate itself. In [PublicationComparisonFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/PublicationComparisonFunctionalTest.kt), `changed marker POM changes the aggregate digest` catches an ignored contribution. A different target fails aggregation. Missing and incomplete candidates each replace a complete report and print the reason without regeneration.
  - [Manifest.publicationContribution](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/ComparePublicationFingerprintsTask.kt) owns compatibility and ordered Maven file identity. Gradle still reads the file. [PublicationManifestTest](../../tools/fingerprint-plugin/src/test/kotlin/com/zegreatrob/tools/PublicationManifestTest.kt) exercises `aggregate distinguishes changes to Maven files` with isolated content, coordinate, membership and classifier changes. `aggregate rejects incompatible or ambiguous current publications` and `saved comparison explains why a candidate is unusable` require specific reasons from the real parser and comparison.
- Artifact callers. [FingerprintArtifactFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/FingerprintArtifactFunctionalTest.kt) uses a shared Java buildSrc convention. `changing only the Java JAR manifest through buildSrc changes the fingerprint` reads both built versions and compares hashes. `a buildSrc manifest edit changes the KMP fingerprint and identifies only the JVM JAR` checks both manifests, the baseline artifact set, hash change and exact project report. Direct digest tests would miss broken producer selection.
- Signed release callers. [RootSelectivePublicationFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/RootSelectivePublicationFunctionalTest.kt) checks `the staging keyring blocks replay uploads from an untrusted producer even without delivery verification`. A dropped staging keyring loses the trust diagnostic. Successful uploads also fail the test.
  - [SignedReplayTest](../../tools/fingerprint-plugin/src/test/kotlin/com/zegreatrob/tools/SignedReplayTest.kt) stages a signed POM via [StagedCandidate](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/StagedCandidate.kt) and reopens it. `the trusted producer cannot replace an already staged POM` requires a producer mismatch and unchanged staged bytes. `replay rejects an edited staged signature even when it still verifies` checks gpgv accepts the edit before requiring an evidence mismatch and preservation of that signature. These direct cases do not independently exercise remote upload suppression.

## Execution log

- Baseline local reports summed to 138.74s functional and 2.59s unit. Artifact tests took 23.40s, publication comparison 2.94s and root selective publication 41.85s. The first aggregate comparison alone took 19.19s, so suite totals are sensitive to startup.
- Temporarily removing duplicate-role rejection failed only the corresponding candidate example. Restored the guard. The contribution extraction keeps the same encoded fields and sorting.
- Whole-change Testmints and production review retained an actual invalid file alongside the absent file, covering errors after reading. Independent replay review (about 20s, token count unavailable) changed which rejection stays in TestKit. A staged edit alone would fail even if Gradle dropped the staging keyring.
- Saved 25 nested Gradle calls per run (18 publication, four artifact, two replay, one shell comparison). Final local XML summed to 101.66s functional and 3.27s unit. Artifact and publication comparison took 11.61s and 1.18s, direct manifest and replay examples 0.72s together. Startup, concurrent work and cache state varied. Remaining real builds cover producer wiring, release sequencing and actual upload effects.
- Repository check passed with a fresh Gradle process, configuration cache disabled and npm_config_cache in temporary storage. Cached Tagger test configuration had used an unwritable npm cache.
