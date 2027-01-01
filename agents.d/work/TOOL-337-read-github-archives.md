# TOOL-337 — Read published GitHub archives for Fingerprint planning

**Work card protocol: 8**

## Goal

Let a release owner supply read-only GitHub evidence to archivePublication. RoB chose reader incubation in [TOOL-277](../work_completed/TOOL-277-fingerprint-github-delivery-adapter.md). Keep existing callbacks, offline operation and caller-owned status writes. The name and API shape remain proposals.

## Flow

1. A caller binds the trusted repository, confirmed baseline and comparison directory. Validate the published listing and staged aggregate, manifests and version record. Expose the verified listing before Tools CLI selection.
2. Follow each retained entry back to its original published tag, commit and Central archive. Resolve exact version contexts across status pages on that SHA and return ArchiveEvidence.
3. Bind the initial identities to the receipt. Revalidate mutable facts before approval without overwriting the original. Reject drift before tagging. Publishers still own credentials, reconciliation and clearance.

## Constraints and acceptance evidence

- Cover first release and legacy absence only on explicit trusted evidence. Stop on partial visibility, moved refs, draft, duplicate or missing assets, bad bytes or missing proof. Keep diagnostic preview separate.
- Use ordinary local fixtures for A retained through B into C, two tags at one SHA, interrupted pagination, per-item overrides, legacy deferral, pending and consumed clearance. Compare assignments, reasons, byte totals, marker and BOM dependencies with the callback path. No writes.
- Keep Tools at one root opt-in and two selective requests. Preserve CLI, Dashboard and npm. Measure actual caller edits and request counts against TOOL-277.

## Plan

1. Agree the supported caller shape with RoB before adding a public API. Show verified inputs and freshness checks with existing callback types.
2. Exercise the reader and approval through ordinary verification, then assess Tools wiring. No hosted adoption or publication authorized.
3. Request independent review of origin binding, status precedence, approval and offline compatibility.

## Execution log

- 2027-01-01 — RoB selected reader incubation with writes retained by the caller. The [producer topology](TOOL-338-testmints-archive-producer.md) is a separate migration question.
