# TOOL-247 — Plan from a verified GitHub release baseline

**Work card protocol: 7**

## Goal

Let a release owner select GitHub releases as the baseline source without downloading per-build files or assuming every tagged version reached its destination.

Design for v6. Incubate as a compatible opt-in under [TOOL-156](../work/TOOL-156-january-major-removals.md#compatible-additions). No change to ordinary publication defaults.

## Flow and component map

1. [Root selectivePublication](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/RootSelectivePublication.kt) accepts either a local record or a trusted GitHub tag plus named file-backed Maven destinations. Existing directory, record and explicit uniform bootstrap calls remain available under [TOOL-156](../work/TOOL-156-january-major-removals.md#compatible-additions).
2. [planSelectivePublication](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/SelectivePublication.kt) clears the old plan. For GitHub, [GitHubRelease](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/GitHubRelease.kt) checks publication status and reuses [compareRelease](../../tools/fingerprint-plugin/README.md#compare-a-release) transfers for the [portable record](TOOL-243-selective-release-record.md) and delivery.tsv. The tag must equal the candidate. No fallback search.
3. [PublicationEvidence](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationEvidence.kt) calls [DeliveryEvidence](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/DeliveryEvidence.kt) before comparison. The complete receipt binds the record digest to each destination and Maven path. Verify each assigned version using the [streaming file digest](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/StagedCandidate.kt). The staging receipt binds the source and proof. Root staging rechecks the files.
4. [Release gates](../selective-publication-ideas.md#keep-the-release-gates) stay with the caller. [TOOL-248](../work/TOOL-248-selective-release-delivery.md) owns producing destination results and Portal delivery. [TOOL-249](../work/TOOL-249-selective-release-workflow.md) owns release policy integration and TestMints replay.

## Outcome and test walkthrough

[Setup and recovery](../../docs/fingerprint-plugin-bom.md#verify-a-github-release-before-planning) cover the compatible opt-in. Trust the release owner and local snapshots. No live account, registry reads or writes.

- [RootSelectivePublicationFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/RootSelectivePublicationFunctionalTest.kt) — `GitHub planning accepts published evidence and invalidates the plan on draft or failed download` uses authenticated simulated gh and the packaged plugin. Tag 1 retains sample:other, an abbreviated request for draft 2 removes the plan and two failed transfers for 3 leave no plan. `local verification rejects a retained artifact replaced between planning and staging` adds a valid XML comment and observes the named POM mismatch before any tasks run.
- [PublicationEvidenceTest](../../tools/fingerprint-plugin/src/test/kotlin/com/zegreatrob/tools/PublicationEvidenceTest.kt) — `tag 2 cannot retain substituted bytes at version 1` and `tag 2 cannot retain a missing version 1 JAR` require the original coordinate and role in the failure. `a populated mirror still needs its own proof of delivery` catches missing destination rows. `destinations must agree on the retained JAR even with individually matching receipts` rejects contradictory evidence.

## Execution log

- 2026-12-22 — RoB requested delivery cards for the [root release workflow](../work/TOOL-249-selective-release-workflow.md). Use small permanent examples for known behavior before experiments. The full TestMints rehearsal belongs to TOOL-249.
- 2026-12-22 — Delivery evidence uses a separate receipt because comparison inventories can differ from delivered bytes. Added local and GitHub overloads without changing ordinary publishing. TestMints and Gradle review moved source selection into the existing planning registration. Independent review (about a minute, tokens unavailable) exposed conflicting mirror receipts and stale plans after indirect requests. Reproduced both and fixed them. The packaged GitHub sequence and local staging check took 1.02s and 0.63s in a focused run. They exercise cross-request state that direct verifier tests cannot observe. IDEA formatting and inspections passed for the guide.
