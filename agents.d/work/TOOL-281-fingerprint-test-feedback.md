# TOOL-281 — Give Fingerprint maintainers faster, more diagnostic publication and build tests

**Work card protocol: 7**

## Goal

Fingerprint maintainers can run a single example to understand why delivery was refused, which inputs changed a fingerprint, or what a cache hit restored. Reduce repeated Gradle builds across these examples while preserving evidence of real plugin behavior. Keep production behavior, supported APIs and defaults unchanged.

## Flow

1. A release owner captures a signed uniform release, plans against it and retries delivery. The failure identifies the affected artifact and reason. A refusal leaves no new upload or premature proof. Restoring trusted evidence permits replay.
2. A build author runs `generateFingerprint` after changing a dependency. The root hash and manifest reflect selected production inputs. With configuration cache reuse the result survives regeneration. With a build cache hit the original manifest returns after local outputs are removed.
3. The author runs `aggregateFingerprints`. Gradle runs the selected producers. The digest and merged manifest account for local and included contributions, including under project isolation.

## Constraints and acceptance evidence

Follow the [Testmints review](../context/TESTING.md#test-review) for every changed example and caller of a changed helper. Read the name, then recover the decisive setup, caller action and expected outcome from the body. Give independent refusals fresh mutable state. Keep attempts together when an earlier result is the evidence for a retry. Snapshot mutable outputs before the next action and release acquired resources in teardown.

For every assertion moved or removed, name a plausible regression and the observation that would catch it afterward. Capture failures from the intended call. Prove suppressed writes were otherwise eligible. A direct check can establish a refusal reason. Only the surrounding operation can demonstrate that it stopped an upload or invalidated a receipt. Preserve those effects at their owner.

### Feedback time

Starting evidence at `226617b0` from local functional test XML and counting TestKit calls on passing paths, including setup and retries.

| Scope | Examples | Nested builds | XML time |
| --- | ---: | ---: | ---: |
| Portal marker capture and retained signed JAR replay | 2 | 15 | 3.964s |
| Dependency suite | 8 | 27 | 7.212s |
| Aggregate suite | 7 | 12 | 6.134s |
| Core build-cache restoration only | 1 | 2 | 0.461s |

Target fewer than 56 nested builds across the same behaviors, including replacements. Save current XML before rerunning. Compare equivalent uncached test executions, preserving the caches exercised inside each scenario. Count repeated key generation and signing as well as builds. Include new suites, slowest cases and all affected helper callers. Repeat noisy comparisons and distinguish startup, parallelism and cache effects from removed work. These timings are observations, not a wall-time budget. [TOOL-280](../work_completed/TOOL-280-root-selective-publication-tests.md) saw substantial startup variation.

Run focused `:tools:fingerprint-plugin:test` and `:tools:fingerprint-plugin:functionalTest` filters as applicable, then `./gradlew check -q --console=plain`. Resolve material slowdowns before committing. Explain the evidence bought by expensive retained cases. No external publishing, additional rehearsal or benchmark harness.

## Plan

1. **Diagnose signed delivery failures independently.** Start with the two [root examples](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/RootSelectivePublicationFunctionalTest.kt) named above. Trace [checkDelivery](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/DeliveryEvidence.kt), [verifiedSigner](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/StagingSignatures.kt) and [markerMismatch](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationReferences.kt). Distinguish missing, swapped and untrusted signatures, changed metadata with and without a signature, and a redirected marker with the actual and expected target. Keep a valid signature on the metadata-only case. Preserve TestKit evidence for keyring forwarding, failed capture cleanup, refusal before uploads, successful trusted replay and proof removal after a staged signature disappears.
2. **Prove cache restoration in the existing two runs.** In [FingerprintCoreFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/FingerprintCoreFunctionalTest.kt), keep a meaningful nonempty original manifest, remove local outputs, require `FROM_CACHE` and compare the restored manifest with the original. A different nonempty manifest currently passes. Show that substitution fails the revised assertion.
3. **Separate dependency selection from cache reuse where safe.** In [FingerprintDependencyFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/FingerprintDependencyFunctionalTest.kt), [cachedFingerprint](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/FingerprintFunctionalTestBase.kt) runs twice per state. Trace what each repeat proves before removing any. Contrast the same dependency edit in excluded and selected children. Preserve common and JS production changes, test-only stability, generated sources on a clean isolated build, and real cache storage and regeneration with isolation on and off. A filter that ignores every child must fail.
4. **Verify aggregate contributions with fewer composite setups.** In [FingerprintAggregateFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/FingerprintAggregateFunctionalTest.kt), check whether the included-task outcome can be observed during an existing aggregate run. Use distinguishable local and included inputs so dropping or duplicating either fails the digest or manifest assertion. Preserve early realization, excluded versus selected edits, isolation, cache reuse, plugin-free and unconfigured builds. Keep distinct fixtures where merging would hide a different Gradle path.

## Execution log

- RoB requested one follow-up card for the four opportunities identified after TOOL-280. The real Portal publisher retry and KMP buildSrc manifest test remain outside this scope. Neither has a demonstrated cheaper substitute for its integration evidence.
