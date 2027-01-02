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

## Outcome

Tools now hands the verified generation to [prepareMavenArchive](../../tools/build.gradle.kts). The [recovery path](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/MavenRecovery.kt) supplies authenticated origin files instead of extracting archives and reconstructing dependencies. Use the [coordinated reader](../../tools/fingerprint-plugin/README.md#recover-a-coordinated-release) when every release carries all assigned bytes. The owner authenticates release digests and signers and reconciles registry acceptance before retry.

**Independent review** — The npm agent challenged producer and checksum binding, bootstrap reads and marker ownership, then reran the historical recovery checks. The layout agent reproduced a parent POM masking the project. The lead reviewed the generation handoff and requested parity for comparison after that run. Permanent comparison tests cover the final shared validation. No live signing or delivery was attempted.

## Execution log

- 2027-01-01 — Tools and TestMints use different ZIP inventories. Neither existing format is a requirement for new writes.

- 2027-01-01 — [TestMints seal](https://github.com/robertfmurdock/testmints/blob/2b0539e2/gradle/publication_release.py#L40-L81) stores every selected payload and signature, even when nothing advances. One download recovers the bytes. Its bootstrap pins both the reviewed report and reconstructed record. [Tools staging](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/MavenAssets.kt) only has newly signed files. References avoid copying every retained file on every tag but require each distinct original archive to remain available. TestMints 12.9.2 has no such archive. A reference-only writer cannot recover that history without first importing trusted bytes. Keep approval of the whole inventory independent of Gradle build count. In both formats verify the approved assignments before exposing files, including retained coordinates outside a traversal from the BOM.

- 2027-01-01 — Checked downloaded assets against published SHA-256 digests. TestMints publications.zip was 2,639,971 bytes at 12.9.3 and 2,639,918 at 12.9.4. Both list 474 payloads and the concatenated repository entries have the same SHA-256. The 12.9.4 index groups into 104 coordinates from 12.9.2 and three from 12.9.3. Tools 6.1.1 has no central.zip and its publication-versions.tsv points 53 Central rows to six origins. A self-contained copy trades repeated storage for recovery without six older downloads. These checks establish inventory shape, not signer trust or registry acceptance.

- [Archive an assigned release](../../tools/fingerprint-plugin/README.md#archive-an-assigned-maven-release) keeps Central-v1 for Tools. [PrepareMavenArchive](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/MavenAssets.kt) now consumes the generation verified against the applied assignment. The writer checks generated roles, versions, staged paths, descriptor references and byte digests before installing the ZIP. The public reader verifies origin archives in memory, retaining no caller-writable payload array. GitHub digest and source verification, trusted keys, registry access, pending status clearance and authorization remain separate. Retain the original signed archives.
- [Recovery tests](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/MavenRecoveryTest.kt) combined a newly written 2.0.0 archive and a historical 1.0.0 origin after deleting both repositories. A 3.0.0 record selecting a real but wrong 2.0.0 side publication instead of approved 1.0.0 once reached delivery preparation via catch-up. The common full-record check now stops it before writing status. Existing interrupted delivery, missing origin and [altered payload](../../tools/fingerprint-plugin/src/test/kotlin/com/zegreatrob/tools/archive/GitHubCentralTest.kt) checks use the shared verification boundary.
- Independent review found that replacing the final inventory and mirror together could defeat role-only checking. The producer verification task now returns a generation containing the final inventory. Three failures turned into focused checks for stale inventory plus repository, wrong managed group and inconsistent checksum sidecars. Archive source and manifest audit matched all 53 retained Central rows in 6.1.1 to one deployed POM each across six ZIPs.
- The [coordinated reader and writer](../../tools/fingerprint-plugin/README.md#recover-a-coordinated-release) replace custom restoration and sealing of TestMints-shaped publications.zip. A verified release carries the full origin history and supplies PublishedDelivery modules. Bootstrap requires a separately approved uniform capture. The writer derives the three indexes and checks native candidate receipts or original retained bytes. Tools stages only advances and uses the reference-based writer. No TestMints checkout or hosted release was modified.
- [Coordinated examples](../../tools/fingerprint-plugin/src/test/kotlin/com/zegreatrob/tools/archive/SelectiveArchiveTest.kt) model pre-archive bootstrap, a signed advance and a later release carrying both origins. The marker regression initially returned no failure when its POM named no implementation. Recovery now requires the producer's same-version plugin implementation and rejects changed signatures, missing origins and mixed-record bootstrap. Keyring trust, hosted delivery and live registry acceptance were not exercised.
- Further review exposed both readers accepting an incorrect project when a parent POM had the expected coordinates. Two executable examples reproduced it. New recovery paths require unique direct project fields. The bootstrap reader also uses the same captured bytes for authentication and parsing.
- An authorized read-only compatibility run recovered Tools 6.1.1 from six original archives, loaded once each. All 53 modules matched publication-versions.tsv. TestMints 12.9.3 and 12.9.4 each recovered 107 modules (104 from 12.9.2 and three from 12.9.3), including 474 payloads and signatures. All recovered file hashes still matched after deleting the local archive copies and extracted repositories. The historical inputs and one-time probe are outside the permanent suite.
- The GitHub comparison boundary also accepted a misconfigured group hiding a conflicting managed dependency and a stale SHA-1 sidecar. Both regressions reproduced before sharing the direct POM, managed group and checksum checks with recovery. The comparison retains streaming validation and does not keep payload bytes.
