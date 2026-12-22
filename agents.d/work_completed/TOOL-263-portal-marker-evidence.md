# TOOL-263 — Check Portal markers at capture and reuse

**Work card protocol: 7**

## Goal

Let a producer check whether a Portal plugin ID resolves to its intended signed implementation before trusting a uniform or mixed release. Today the [12.8.0 samples](../selective-publication-ideas.md#what-a-new-runner-actually-finds) fail even unsigned byte equality. Repeating that finding alone leaves the owner unable to diagnose the next version.

Keep the existing signed opt-in for the [v6 transition](../work/TOOL-156-january-major-removals.md#compatible-additions). The [hosted assessment](../selective-publication-ideas.md#hosted-selective-delivery) remains in force. Preserve ordinary releases, snapshots, approval, pause and credentials. No live writes.

## Flow and component map

1. [Signed capture](../../docs/fingerprint-plugin-bom.md#verify-signed-delivery) uses the packaged plugin with staging, independent Central and Portal snapshots and a trusted keyring. [captureUniformRelease](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/SelectivePublication.kt) clears the old proof and calls [recordDelivery](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/DeliveryEvidence.kt) just as approved delivery does. Only a complete pass writes the proof.
2. [Retained planning](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationEvidence.kt) checks the saved pair through verifyDelivery. [Retry](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/SelectiveDelivery.kt) checks existing files through needsDelivery before skipping uploads.
3. All paths pass the staged marker to checkDelivery. On rejected bytes with a matching staged digest, [markerMismatch](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationReferences.kt) compares declared dependency coordinates for diagnosis only. Signed verification also reports an absent signature. No new proof format, origin authentication or effective resolution claim.

## Outcome

Keep strict identity. The sampled Portal shape remains incompatible with hosted promotion. No live writes. Signed-v1 and unsigned acceptance, approval, pause, credentials and ordinary releases are unchanged.

## Execution log

- 2026-12-22 — Packaged capture refused missing signatures and changed bytes independently. The combined case hid the missing signature behind a generic mismatch. RoB chose strict identity and signatures in the TOOL-263 conversation. An unsigned mapping could be compared with a signed Central target and pinned for later checks, but would still depend on snapshot provenance at capture and would lack publisher authentication of Portal bytes.
- Extended the shared refusal path and documented strict capture and reuse. Review retained a single packaged fixture for the distinct task failures. A parser-only test would miss proof invalidation, signature handling and task output.

## Test walkthrough

Run `./gradlew :tools:fingerprint-plugin:functionalTest --tests '*RootSelectivePublicationFunctionalTest.Portal marker*'` with GPG and gpgv. [RootSelectivePublicationFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/RootSelectivePublicationFunctionalTest.kt) uses the plugin JAR and separate local trees.

1. Capture — “Portal marker capture distinguishes absent signatures and metadata changes from a redirected replay” saves a successful signed pair, removes only the Portal signature, then omits producer metadata too. Both messages must identify @portal, ID and version. Re-signing the changed POM with a trusted key still fails metadata identity without reporting a missing signature or leaving proof.
2. Retained planning and retry — the same test redirects the retained marker and requires the observed and expected targets. “signed delivery requires a trusted signature on the retained plugin jar before replay” restores trusted bytes, plans and replays without uploads, then loses the staged marker signature and must fail without proof.
3. Shared check — “plugin delivery waits for approval and retries only the failed Portal request before replay” covers unsigned retry and replay. The offline fixture models omitted metadata, not a live Portal fetch.
