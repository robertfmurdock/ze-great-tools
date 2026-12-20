# TOOL-145 — Deploy a validated selective Maven release plan

**Work card protocol: 6**

## Goal

Let the maintainer opt into selective publication through the existing stable release entry point and return to full publication at a fresh version. Keep full publication as the default pending a maintainer decision.

## Flow

1. By default the [Tools release](../../tools/build.gradle.kts) selects all Maven publish tasks. In selective mode the [root release](../../build.gradle.kts) requires the [preview plan](../work_completed/TOOL-144-preview-selective-publication.md) for the current inputs and Tagger version. Accept selective and full recovery plans through the same preflight. Reject missing, stale or incompatible plans before any writes. Deployment never chooses recovery independently.
2. Reuse the [rehearsed version assignment and metadata checks](../work_completed/TOOL-148-rehearse-selective-publication.md). Map the plan's additions to publication tasks, keeping Portal and Central distinct. Skip Central staging when there are no Central additions.
3. Use the same plan for the [release version record](../work_completed/TOOL-143-release-publication-versions.md). Deployment cannot add, drop or reassign a coordinate independently. Report a mismatch and stop.

## Constraints and acceptance evidence

- Compare the stable release task graph, staged files and version record with one plan containing both advanced and retained versions. Exercise marker and implementation selection, zero additions and a stale input. Verify no retained coordinate is uploaded again.
- Exercise the ordinary CI inputs and release graph with isolated destinations. Verify snapshots, aggregate Tagger behavior, GitHub downloads, npm and Dashboard remain unaffected.
- Rehearse the planner’s full recovery plan at a fresh stable version. Check the task graph, staged files and version record against every planned publication. Feed the resulting assets back to the planner and verify an unchanged module can be retained. Withhold the plan after a retrieval failure and verify zero publication writes.
- Document activation and rollback. No live upload as a test. Local evidence cannot establish remote acceptance. [TOOL-141](../work/TOOL-141-retry-maven-publication.md) owns prior deployment repair.

## Outcome and component map

Production activation stays with the maintainer. See [activation, local dry run and rollback](../context/GITHUB_ACTIONS_PLAYBOOK.md#planned-tools-publication).

1. [Workflow](../../.github/workflows/main.yml) → [root](../../build.gradle.kts). Stable opt-in preserves the uniform candidate fingerprints for Tagger and the next comparison. [PreviewPublication](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PreviewPublication.kt) saves the comparison inventory and binds the plan to the listing, baseline assets, candidate fingerprints and checkout inputs. An uncertain retrieval stops this path. Default preview remains diagnostic.
2. [Tools](../../tools/build.gradle.kts) applies [assignments](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PublicationAssignment.kt) before project evaluation. [VerifyPublication](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/RehearsePublication.kt) shares rehearsal's role and metadata checks. [PlannedPublication](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PlannedPublication.kt) checks the whole Sonatype and Portal task inventory against those assignments before selecting additions. The verifier gates staging and uploads.
3. [GeneratePublicationVersions](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/GeneratePublicationVersions.kt) records the plan plus Dashboard. Root release checks this preflight record and the mixed descriptors during configuration, before independent publication tasks can start.

## Test walkthrough

1. **Workflow and root.** Stable dry runs kept Tagger, all three CLI zip checksum and npm tasks, and Dashboard. The workflow still stages native downloads and computes the aggregate before choosing a version. Snapshot selected 50 Maven tasks and no Portal tasks. The real pause rejected opt-in. A disposable checkout based on 1b97ab66 moved the pause date into the past for the remaining stable probes. Changing Work Cards core after preview, overriding absence, invoking standalone Tools, and altering the generated version record each failed. A missing listing withheld the plan and root release stopped before any publication.
2. **Tools selection and staging.** Compared real Nexus dry runs with isolated root releases using a file repository named sonatype, unsigned artifacts, Portal task stand-ins and unrelated side effects disabled. Matched task names, coordinates, every payload path and SHA-256 against generated manifests, excluding repository indexes and checksums. From 88.145.1 the unchanged plan selected zero uploads and no staging. Changing the Work Cards next-ID calculation advanced three core publications, implementation and marker at 88.145.2 (22 files and one Tools Portal task). No retained payload appeared. Confirmed absence of a published release selected all 50 coordinates and six plugins at 88.145.3 (228 files). Feeding those assets to preview at 88.145.4 retained everything. Disabling opt-in restored full selection at 88.145.5. [stagesOnlyCandidatePomAlongsideRetainedPom](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/RehearsePublicationTest.kt) still checks both bodies through the shared validator.
3. **Version record.** Compared all 57 entries with each plan plus Dashboard. [plannedReleaseRetainsPluginAndMarkerWhileAdvancingCoreAndDashboard](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/PublicationVersionsTest.kt) checks the exact file with retained versions older than the comparison tag and no fallback record. Advancing either marker or plugin, or losing the origin, fails the assertion. The paused scenario still checks carry-forward separately.

Local evidence covers graph selection and unsigned files. No hosted workflow, live signing, upload, registry acceptance or repair.

## Execution log

- 2026-12-19 — The local consumer trial required retained versions before project evaluation. Merely filtering upload tasks left references to nonexistent versions.
- 2026-12-19 — Moved metadata generation and consumer verification to TOOL-148. Deployment owns the final preflight and task wiring.
- 2026-12-19 — The maintainer agreed that TOOL-144 selects full recovery. Deployment consumes that decision unchanged and preserves the existing release gates.

- 2026-12-19 — Preserved uniform fingerprints separately because the comparator requires matching publication versions. Filtering uploads alone would leave invalid references. Kotlin, Gradle and TestMints review checked ownership, graph reachability, configuration-cache serialization and exact record assertions. Independent review (about 30 seconds, token usage unavailable) prompted the root invocation and evidence override guards and inclusion of Javadoc inputs.
