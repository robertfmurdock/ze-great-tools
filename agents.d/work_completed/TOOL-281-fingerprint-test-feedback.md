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

## Outcome

Maintainers can filter individual [delivery refusals](../../tools/fingerprint-plugin/src/test/kotlin/com/zegreatrob/tools/DeliveryEvidenceTest.kt) with `:tools:fingerprint-plugin:test --tests '*DeliveryEvidenceTest'` and exercise the Gradle handoffs with `:tools:fingerprint-plugin:functionalTest`. The four areas use 45 nested builds, down from 56. No production changes.

## Execution log

- RoB requested one follow-up card for the four opportunities identified after TOOL-280. The real Portal publisher retry and KMP buildSrc manifest test remain outside this scope. Neither has a demonstrated cheaper substitute for its integration evidence.
- Saved the existing XML and repeated the same focused functional filters twice with task-level `--rerun` at c6eedfb6 and after the changes. This kept nested caches enabled as specified by each fixture.

| Scope | Builds before → after | XML seconds before | XML seconds after |
| --- | --- | --- | --- |
| Signed TestKit pair | 15 → 12 | 4.243, 4.478 | 4.159, 4.415 |
| Four direct refusals | 0 → 0 | — | 0.296 |
| Dependency | 27 → 21 | 7.437, 7.883 | 6.556, 6.613 |
| Aggregate | 12 → 10 | 8.484, 8.393 | 7.627, 7.622 |
| Core restoration | 2 → 2 | 1.501, 1.157 | 1.192, 1.193 |

- Functional XML sums were 21.665/21.911s and 19.534/19.843s. Startup moved from combining hashes (5.19–5.39s) to the plugin-free case (4.13–4.22s). In an earlier run dependency selection went first and took 4.92s versus 1.42s or less in the paired runs. The separate unit task can overlap. These are local observations, not a CI wall time estimate.
- Both versions generate three RSA keys and sign two uniform releases. Explicit detached signing went from two calls to three (other signer, swapped POM, changed marker). The direct tests add three independent Ed25519 keys. The slowest direct case took 0.131s. Trusted recovery now signs a real library advance. Its 3.37–3.65s chain buys evidence that an otherwise eligible publication was withheld and replayed safely. No consistent signed-suite speedup.
- Whole-change Testmints review kept retries sharing evidence together and checked all cache helper callers. Independent review (~20s, tokens unavailable) prompted separate snapshots after failed planning and before the final failed replay. Rechecked both against subsequent writes. No incoming card links.

## Component map and test walkthrough

1. Signed capture, planning and retry. In [RootSelectivePublicationFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/RootSelectivePublicationFunctionalTest.kt), `Portal marker capture reports missing signature and changed metadata and clears prior proof` starts with a real receipt. Ignoring the forwarded keyring loses the second diagnostic. Leaving stale proof fails immediately after capture. `signed delivery blocks the library upload until the retained jar is trusted and revokes replay proof without the staged marker signature` verifies the substitute against its own key. Release and replan must each reject it by name with no upload, POM or receipt. Restoring the signature enables exactly the other library upload. Replay skips uploads and yields signed headers bound to the record and ring. Removing the staged signature then invalidates local proof while preserving the draft.
   - [DeliveryEvidenceTest](../../tools/fingerprint-plugin/src/test/kotlin/com/zegreatrob/tools/DeliveryEvidenceTest.kt) calls [checkDelivery](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/DeliveryEvidence.kt) in fresh temporary directories. `a retained jar with matching bytes still needs its own signature` and `a trusted POM signature cannot authenticate the retained jar` catch skipping [verifiedSigner](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/StagingSignatures.kt) or accepting another payload's signature by requiring distinct errors with the JAR path. `a valid signature leaves only the marker metadata mismatch for the same target` verifies the signature independently and rejects a spurious missing-signature suffix. `a redirected Portal marker reports the observed and expected plugin coordinates` catches reversing or collapsing [markerMismatch](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationReferences.kt) targets. These direct checks establish reasons only.
2. Generation. [FingerprintDependencyFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/FingerprintDependencyFunctionalTest.kt) retains common and JS production edits, test-only stability and clean isolated generated sources. `root includes the same dependency edit only in the selected child` compares both hash and manifest across the excluded edit and requires coroutines and a changed hash after the selected edit. Selecting no children failed the hash comparison in both modes. `root fingerprint includes KMP child dependency changes after configuration cache reuse` keeps the default KMP selection path. Baseline and excluded states now run once. Both edited paths still require [cachedFingerprint](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/FingerprintFunctionalTestBase.kt) to store configuration, delete the digest, reuse configuration and regenerate identical content in both modes. The separate [early task realization preserves later Java and POM-only publications](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/PublicationFingerprintFunctionalTest.kt) caller still regenerates the exact publication rows (two builds, 0.877 → 0.894s).
   - [FingerprintCoreFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/FingerprintCoreFunctionalTest.kt) `build cache restores the original fingerprint manifest after local outputs are removed` requires a classpath row, successful deletion, FROM_CACHE and identical text. Substituting `pluginVersion|substitute|` failed at character 14. Restoring the actual read passed.
3. Aggregation. [FingerprintAggregateFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/FingerprintAggregateFunctionalTest.kt) `aggregation runs both producers and combines their hashes and manifests once` checks both first-run task outcomes in each isolation mode. Distinct hashes determine the expected digest. Sorted rows retain duplicates and exact version and marker lists distinguish producer substitutions. The same included-file wiring serves both cache modes. `early aggregate realization keeps only selected production changes in the digest without Maven` retains four runs for ordinary, early, excluded and selected inputs with cache reuse. Plugin-free and unconfigured cases keep their distinct uncached paths.
