# TOOL-342 — Produce and verify a recoverable Maven release archive

**Work card protocol: 8**

## Goal

Give release owners a supported way to recover the exact approved Maven inventory from a clean checkout [#438](https://github.com/robertfmurdock/ze-great-tools/issues/438). Preserve existing archives and incubate compatible 6.x use. Coordinate any retirement with [TOOL-345](TOOL-345-release-upgrades.md).

## Flow

A producer hands off a completed plan and signed output. Bind the release identity, assignments, origins and bytes together. A clean reader verifies the complete inventory before exposing it for delivery. The caller checks signer trust and live registry state before any retry. [TOOL-343](TOOL-343-github-evidence.md) owns GitHub evidence retrieval.

## Constraints and acceptance evidence

- Reconstruct TestMints 12.9.4 with three coordinates from 12.9.3 and 104 from 12.9.2, which predates the archives. Require explicit trust for bootstrap. A missing origin during recovery cannot enter bootstrap. Exercise existing Tools and TestMints histories including an interrupted attempt.
- Reject mismatched plans, incomplete inventories, altered bytes and conflicting origins before upload. Demonstrate that an accepted module stays accepted on retry and ambiguous delivery stops. A ZIP digest alone cannot attest signer identity or acceptance.

### Tools dogfooding

Use the supported writer and verifier in Tools’ ordinary staging and recovery paths. Replace overlapping writeArchive and readArchive logic in [MavenRecovery](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/MavenRecovery.kt). Identify remaining legacy reads, trust checks and registry decisions. Show the caller diff and recover a mixed Tools inventory from clean local inputs. Swap one origin and show where recovery stops before a submission can be prepared. If callers must manually align files with assignments, revisit the API.

If Tools cannot use part of the API, document the concrete mismatch, show equivalent evidence from another consumer and assess whether changing Tools or simplifying the public API would remove the mismatch safely.

## Plan

1. Compare a self-contained archive and references to original bytes on storage, clean recovery, missing history and caller mistakes. Show the smallest safe writer and reader calls. Choose one supported creation path where possible. Keep migration reads separate from creation.
2. Deliver round-trip recovery with local evidence, then exercise the contract in Tools release preparation. Measure removed caller code and remaining trust decisions. Use [TOOL-338](TOOL-338-testmints-archive-producer.md) for layout constraints without requiring a layout switch.
3. Seek independent review of bootstrap, partial delivery and tampering before recommending adoption.

## Execution log

- 2027-01-01 — Tools and TestMints use different ZIP inventories. Neither existing format is a requirement for new writes.
