# TOOL-219 — Audit Maven publication coverage in Fingerprint

**Work card protocol: 7**

## Goal

Let maintainers check whether Fingerprint covers exactly the Maven files their build intends to publish as projects, classifiers and publication settings change. A complete [inventory](../../tools/fingerprint-plugin/README.md#inventory-maven-publication-files) describes the selected publications. It cannot reveal a missing project by itself. The [Jsmints rehearsal](../fingerprint-dogfooding.md#jsmints-maven-coverage) required a manual comparison even with a complete inventory.

## Flow

1. A maintainer requests an opt-in Fingerprint Gradle audit for a release entry point and Maven destination at a fixed version and target selection. Run `:preparePublicationAudit` and pass its init script to the release dry run.
2. Derive expected files independently of Fingerprint filters from the intended publish tasks, their enablement, descriptors and attached artifacts. Compare with the selected inventory across included builds. Preserve build, project and publication ownership even when coordinates collide.
3. Report missing and extra files by owner, Maven coordinates, extension and classifier. Identify ambiguous owners and any scope the audit could not establish. Return a successful verification only for a demonstrated match. Leave selection and release decisions with the caller.

## Constraints and acceptance evidence

- Exercise the packaged plugin in a composite consumer. An omitted project, an extra disabled publication and a missing executable classifier must each produce a specific discrepancy. Include a POM-only marker and a platform sharing coordinates with a disabled publication. Correcting selection alone should clear the report.
- Use the [Jsmints inventory](../fingerprint-dogfooding.md#establish-the-expected-files) as a cross-check at `afb9729d`, version 1.2.3, default targets, explicit libraries and plugins publish entry points and Sonatype destination. The 137-file subset should identify the three missing dependency-bom files. Including the whole project should expose the 11 extra files and coordinate collision. With [bom-only selection](../work_completed/TOOL-210-select-maven-publications.md), verify all 31 publications and 140 files by identity.
- Distinguish a paused or unresolved release graph from verified coverage. Explain limits for execution-time conditions. Dry-run SKIPPED labels alone cannot prove enablement. No credentials, signing, uploads, repository sidecars or Plugin Portal verification required.
- Keep ordinary fingerprint generation, comparisons, digests and publish graphs unchanged. Document how to run the audit and correct a discrepancy without a second hand-maintained release list.

## Outcome

The [plugin guide](../../tools/fingerprint-plugin/README.md#audit-maven-publication-coverage) gives the two commands and selection fixes. No release wiring or inventory format changed.

## Execution log

- On Gradle 9.9.4 the Jsmints plugins build first supplied build logic. Its own graph callback saw 14 tasks. By the root callback its graph held 33 tasks including seven Maven publications. Reading only the earlier callback would lose those owners.
- Independent scope review (about 20 seconds, token count unavailable) exposed premature observation of project graph callbacks. A paused fixture initially verified. Registering after project evaluation fixed that case. Later mutations remain outside the snapshot. The script refuses execution without dry run, and the audit requires configuration cache off.
- [Packaged Jsmints evidence](../fingerprint-dogfooding.md#jsmints-coverage-audit) covers all three selections. Whole-diff review traced Gradle registration, graph timing, file identity, parser reuse and Testmints assertions. The four focused scenarios took 9.6 s including 7 s for the first composite. They exercise real Gradle scheduling and plugin wiring without sleeps. IDEA formatting and inspections were clean.

## Component map

1. Preparation — [FingerprintPlugin](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/FingerprintPlugin.kt) wires the existing manifest provider into [PreparePublicationAudit](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PreparePublicationAudit.kt), which copies the bundled script.
2. Release graph — the [init script](../../tools/fingerprint-plugin/src/main/resources/publication-audit.gradle) collects builds independently of selection. The root observer reads enabled tasks at the named repository, their descriptor dependencies and Maven artifacts.
3. Verification — `coverageFindings` compares graph identities with [validated rows](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/ComparePublicationFingerprintsTask.kt) before coordinate grouping can discard ownership. Differences, duplicate files and conflicting owners fail. An empty release cannot verify.

## Test walkthrough

[PublicationAuditFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/PublicationAuditFunctionalTest.kt) exercises the following through TestKit.

1. Preparation — `an omitted included project is missing even with a complete marker inventory` prepares only the marker and requires all three missing platform roles from the dry run.
2. Release graph — `a release paused when the graph is ready cannot verify a matching inventory` disables the only publish task in the project callback and requires unavailable coverage.
3. Verification — `selecting only bom clears the extra disabled owner at the same coordinate` requires the extra POM and both owners, then verifies two publications and four files after selection alone changes. `a missing executable fails even when both owners and descriptors match` removes just that row and requires the exact classified discrepancy. Owner-only comparison would pass incorrectly.
