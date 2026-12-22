# TOOL-263 — Check Portal markers at capture and reuse

**Work card protocol: 7**

## Goal

Let a producer check whether a Portal plugin ID resolves to its intended signed implementation before trusting a uniform or mixed release. Today the [12.8.0 samples](../selective-publication-ideas.md#what-a-new-runner-actually-finds) fail even unsigned byte equality. Repeating that finding alone leaves the owner unable to diagnose the next version.

Incubate as a compatible opt-in for the [v6 transition](TOOL-156-january-major-removals.md#compatible-additions). The [hosted assessment](../selective-publication-ideas.md#hosted-selective-delivery) remains in force. Preserve ordinary releases, snapshots, approval, pause and credentials. No live writes.

## Flow

1. Configure the packaged Fingerprint plugin with staging, independent Central and Portal snapshots and a trusted keyring. Run `captureUniformRelease`. Identify the offending ID, origin, version and failed requirement even when the Portal POM differs and its signature is missing.
2. Apply the same decision when recording delivery, retrying and running `planSelectivePublication` against a retained pair. Stop before accepting unsupported evidence. Preserve signed-v1 and unsigned behavior.
3. If RoB accepts separate mapping evidence, deliver it here as an explicit versioned opt-in. Bind the observed Portal origin and bytes, marker identity and sole effective target to the exact trusted signed implementation. Explain what authenticates the mapping and what remains untrusted.

## Constraints and acceptance evidence

- Use independent offline trees with both observed marker shapes. A complete identical signed pair succeeds. Existing proof rejects either discrepancy independently. Verify the owner can distinguish missing signature, changed metadata and a different target from the task output.
- For any new mode, accept the approved mapping through capture and a fresh retained plan. Reject wrong ID, substituted version, extra dependency, changed retained bytes or unauthorized implementation signer. Never silently reinterpret an old proof.
- Close with documented packaged verification and RoB’s recorded trust decision. If strict identity stays mandatory, show the actionable refusal on the sampled shape and a usable strict success path. Keep incompatible hosted promotion blocked.

## Plan

1. Start with the two independent failures and the strict success through the existing tasks. Deliver diagnostics regardless of policy.
2. Compare what each trust rule proves, including unsigned mapping substitution, and ask RoB when the evidence is ready. Resolve feasibility here. Keep the choice active until answered and implement the chosen path before close.
