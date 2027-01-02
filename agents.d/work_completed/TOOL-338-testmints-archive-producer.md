# TOOL-338 — Choose a Maven producer layout for TestMints archive releases

**Work card protocol: 8**

## Goal

Give RoB a costed choice for publishing a coherent TestMints inventory. Preserve consumer coordinates, generated requests and recovery. Compare consolidation and coordinated builds first for a new caller, then for migration. Prefer a design that prevents inconsistent releases even when it requires changing the current layout.

## Flow

Trace the original cc80370e case through the [deployed plan](https://github.com/robertfmurdock/testmints/blob/2b0539e2/build.gradle.kts#L94-L119). From that same deployed revision, sketch both caller diffs through settings, catalogs, compiler requirements, reporting, copyTemplates, plugin metadata, BOM and archive approval. Show a clean consumer obtaining an advanced processor after a library-only successor.

## Constraints and acceptance evidence

Use [the common migration model](TOOL-277-fingerprint-github-delivery-adapter.md) and the [retained processor case](TOOL-336-retained-processor.md). Include the first trusted archive, existing protected attempts, npm promotion dependency and quota policy. Show caller diffs and ongoing responsibilities, including any public contracts required. A GitHub reader alone cannot assign two producers.

### Tools dogfooding

Use [Tools’ root build](../../build.gradle.kts) as a second caller. Trace archivePublication through planPublication with existing local evidence. For each proposed layout, show the equivalent public call, which custom wiring disappears and which decisions remain. Label hypothetical calls and identify what Tools cannot exercise, especially cross-build generated requests. Use TestMints evidence for those gaps. Show where an ordinary edit could silently split a plan and how the design prevents it. Record the comparison before recommending adoption. This investigation authorizes no migration.

## Outcome

RoB chose coordinated builds with one complete plan for API design. No migration authorized. Before adoption, require a clean consumer and recovery check against the selected layout. Keep [archive recovery](../work/TOOL-342-release-archives.md) and [GitHub evidence](../work/TOOL-343-github-evidence.md) independent of producer count.

## Findings

### What must move together

At `cc80370e` TestMints passed `builds = mavenBuilds` to `planSelectivePublication` and fingerprinted JavaScript alongside Maven. At [2b0539e2](https://github.com/robertfmurdock/testmints/blob/2b0539e2/build.gradle.kts#L94-L119) the root does this instead (paths abbreviated).

```kotlin
fingerprintConfig { includedBuilds = listOf("libraries", "plugins") }
selectivePublication(previous = record, repository = repository)
fingerprintConfig.includedBuilds.add("javascript")
```

[Registration](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/RootSelectivePublication.kt#L58) takes a snapshot. Moving the last line earlier makes JavaScript a Maven producer. The [BOM](https://github.com/robertfmurdock/testmints/blob/2b0539e2/libraries/testmints-bom/build.gradle.kts) constrains eleven library projects and both plugin implementations. In the other direction [Action](https://github.com/robertfmurdock/testmints/blob/2b0539e2/plugins/action-mint-plugin/build.gradle.kts#L37-L55) generates requests from four managed runtime constraints including the processor. Logs does the same for mint-logs. An advancing plugin also advances its BOM, so the shared template uses the plugin project's version for its BOM token. A retained binary keeps its original token. Ordering whole builds against each other would create a cycle. [PublicationEvidence](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationEvidence.kt) computes prerequisites per publication, allowing a constraint to wait until staging.

[Reported delivery](https://github.com/robertfmurdock/ze-great-tools/issues/439) advanced Logs implementation, marker and BOM to 12.9.3. Action 12.9.2 ran against that BOM and Logs resolved 12.9.2 runtime and JS hooks. The [12.9.4 inventory](https://github.com/robertfmurdock/ze-great-tools/issues/438) retained those three and 104 from 12.9.2, with 474 signed Central payloads verified. These are consumer reports. A separate local TestMints `build/selection-check/plan.tsv` shows the processor JVM JAR → processor → Action implementation → marker path and BOM advancement on a snapshot fixture.

### Caller choices

Both sketches below are **proposed**, including the named producer argument. Keep one root operation. Give the planner the full trusted baseline once. Let it bind the producer set to the receipt and supply aggregate inputs independent of registration order. Keep the separate JavaScript comparison.

```kotlin
// TestMints, coordinated
archivePublication(producers = setOf("libraries", "plugins"), sources = releaseSources, github = baseline)
// TestMints, consolidated
archivePublication(producers = setOf("libraries"), sources = releaseSources, github = baseline)
```

For a new caller with compatible compiler policies, start with one producer. It needs one included build, one catalog and report owner, and no cross-build staging prerequisites. A caller with separate compiler policies adds one producer entry and one producer integration. Both need one evidence source, one approval, the same managed edges and a trusted signer. Neither should write a join, choose an order or map files to assignments.

| Change from 2b0539e2 | Consolidate in libraries | Coordinate existing builds |
| --- | --- | --- |
| Settings and dependencies | Remove one includeBuild, include two plugin projects under libraries, merge plugin catalog aliases (KSP, Plugin Publish, JUnit and test dependency), replace libraryLibs fixture lookup and adjust fixture paths. Scope libraries' allprojects Kotlin 2.5.0 override away from kotlin-dsl, preserving the embedded compiler, compiler plugins and JVM 21. | No changes to either project's settings, catalog or compiler policy. |
| Reports and publication | Remove the plugins dashboard dependency and root task fan-out. Fold its report Sync into libraries and check per-project results and counts. Retarget plugin staging fixtures and registry.py's `-p plugins` request. Move submitApprovedPlugin, retaining group, IDs, marker targets, declarations and approved repository. | Keep both report variants and publisher paths. Preserve per-publication prerequisites and one shared assignment map. |
| Requests | Keep five template constraints and two managed BOM entries. Replace the two BOM entries with project constraints only after checking generated POM and module metadata. Avoid reading another project's version during configuration. | Leave all seven declarations, copyTemplates inputs and the shared BOM token unchanged. |
| History | Both the build keys and publication owners change. Require a reviewed old→new owner mapping and matching coordinate, metadata and signed byte inventory before accepting a new baseline. [Inventory verification](https://github.com/robertfmurdock/testmints/blob/2b0539e2/gradle/publication_inventory.py#L20-L61) requires two sections and classifies Portal files by build name. Replacing only the section check could silently lose Portal verification. Derive destinations from verified marker→implementation links. | Preserve both sections and owners in legacy reads. Require the same verified marker links in new archives. |

The existing [archive assignment](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/archive/internal/Assignments.kt#L14-L16) sets project versions only. [publicationDependency](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/StageSelectivePublication.kt#L11-L17) falls back to root version when its map is empty. Consolidation alone cannot guarantee correct tokens. Both proposals need the **complete** assignment installed before child configuration, with missing managed coordinates fatal. Keep existing selective staging as the working implementation until parity is demonstrated.

### Failure probes and evidence limits

- Omit plugins or pass each half the original record. The exact build-set comparison stops planning with `Release record build selection mismatch`. Restore both producers and replan. Existing PublicationEvidenceTest exercises an extra build, omission follows from the same equality check. A better diagnostic would name missing and unexpected builds.
- Split the baseline too. [Reference discovery](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationReferences.kt#L26-L32) ignores targets outside its map. A partial graph can miss propagation. TestMints' exact two-section check then rejects a half-record. Require one verified inventory at the root, reject missing owners, duplicate coordinates and unresolved managed requests before tagging. On first use there is no prior set to compare. Require explicit review of complete producer coverage, including independent modules that no edge can reveal.
- Pin only the generated processor while preserving metadata. [TOOL-336](TOOL-336-retained-processor.md) records a passing plan and wrong “original processor” output for this fault. [RetainedProcessorFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/RetainedProcessorFunctionalTest.kt) stages 1.0.1, then advances only library and umbrella to 1.0.2. Fresh consumers print “new processor” twice, library changes and Logs runs twice. This checks actual generated code in a local composite. It cannot prove the proposed consolidated caller works.

### Tools and recovery cost

Today [Tools](../../build.gradle.kts#L156-L168) calls `archivePublication(archive, releaseSources, evidence = { toolsEvidence(...) }, accompanyingFiles = ...)` with a CLI/Dashboard callback. Either layout keeps one Maven producer here. The existing overload is `archivePublication(archive, releaseSources, github = GitHubComparison(repository, tag, commit, directory), accompanyingFiles = ...)` with the same callback. [planPublication](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/archive/ArchiveRelease.kt) checks the saved comparison, writes assignments and receipt, and rechecks evidence. Producer assignment and verifyArchivePublication check regenerated metadata and the preview before version output. [Local replay](TOOL-278-fingerprint-archive-planning-api.md) matched reasons, 899,804 selected bytes, six marker targets and ten BOM constraints with alternate staged evidence. Tools cannot exercise cross-build template propagation. Neither layout alone removes Tools code. A verified reader can replace Maven evidence assembly, while CLI listings, Dashboard policy and any history those still use remain. A shared writer can replace archive packing separately.

For either layout keep the [deployed driver](https://github.com/robertfmurdock/testmints/blob/2b0539e2/gradle/stable_release.py#L48-L99) as the cost control. Eight Gradle requests inside the stable driver before per-plugin submissions (previousVersion twice, fetch, plan, stage, release, pause query, prepareDelivery), plus one per Portal submission. Both need read access to contents and statuses, signing and separate publisher credentials. No demonstrated request or timing saving. Replace manual seal/restore and evidence joins only after parity. Keep trust in the reviewed 12.9.2 manifest and reconstructed record digests plus signer and registry checks. Never bootstrap on a missing archive. Preserve old protected attempts with their original checkout, identities, storage and approval. Do not regenerate or reinterpret them. Recheck baseline and master before tagging, bind the exact archive digest, and keep npm's published candidate dependency on githubReleasePublish. Quota pause defers Maven and Portal independently of npm. Preserve accepted modules, stop on uncertain pending writes and require caller clearance for retries.

**Advice** — Keep TestMints coordinated even after migration. The independent compiler policies remain useful and consolidation would still need managed assignments and consumer checks. Prefer consolidation for a new build without that isolation need. Review if a common compiler policy becomes viable. No production changes, new rehearsals, migration timing or live registry checks. Source traces and existing local XML were checked for the scope and processor scenarios.

## Execution log

- 2027-01-01 — Proposed after TOOL-277 identified one producer per archive and separate assignment mechanisms. No adoption, rehearsal or hosted work approved.

- 2027-01-01 — RoB emphasized ease of correct use and preventing costly mistakes. The deployed plan proves feasibility. Neither its topology nor the single-producer API sets the preferred design.

- 2027-01-01 — **Independent review** — The lead checked BOM, template constraints, version fallback, out-of-inventory references and Portal classification. The review prompted an explicit check of assignment timing in the consolidation sketch. Review time and token use unavailable. RoB chose one coordinated plan for API design without authorizing a migration.
