# TOOL-264 — Restore selective release state on a clean runner

**Work card protocol: 7**

## Goal

Let a CI owner use protected storage to start the next plan or resume one approved staged attempt after losing the checkout. Today [local replay](../../docs/fingerprint-plugin-bom.md#retry-after-gradle-signs-again) assumes intact paths and workspace state.

Incubate as a compatible opt-in for the [v6 transition](TOOL-156-january-major-removals.md#compatible-additions). The [hosted assessment](../selective-publication-ideas.md#hosted-selective-delivery) remains in force. Preserve ordinary releases, snapshots, approval, pause and credentials. No live writes.

## Flow

1. From signed uniform staging and independent file destinations run `captureUniformRelease`. Show how the owner saves the original stage and four assets before publication. Configure the protected location once. Keep credentials and signing keys out.
2. In a new checkout use the published tag, trusted configuration and storage through the packaged root workflow. Restore assigned versions and verify independent snapshots. Export comparison during stable verification and plan the processor change.
3. Preserve the approved attempt before tagging. Interrupt after staging. On a different runner recover the frozen candidate, aggregate pair, decision, plan, receipts and source SHA. Revalidate approval, paths, toolchain, inputs and remote ref before any effect. Reuse completed work. A normal new version calculation remains separate from explicit recovery.

## Constraints and acceptance evidence

- Use local Git, file destinations and simulated release assets. Remove the producer workspace. Run the documented restore under a different parent. Compare approved bytes and assignments, exercise missing push despite a matching local tag, and verify no duplicate tag or completed upload.
- Change the remote SHA, one retained file, signer, source input or approval independently. Missing protected evidence or a pause must also block publication. Never modify a stale receipt to pass its absolute-path check.
- Complete local delivery, then plan Minspy from the mixed tag with both plugin versions retained. Document storage layout, retention, cleanup and request counts. No copying hidden Gradle state by hand.

## Plan

1. Deliver save and restore through capture and the next plan using a caller-owned directory and current signed file contracts.
2. Extend the same workflow to interrupted staging and tag reconciliation. Demonstrate recovery with just the documented inputs. Remote service status belongs to the destination adapters.
