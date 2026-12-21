# TOOL-219 — Audit Maven publication coverage in Fingerprint

**Work card protocol: 7**

## Goal

Let maintainers check whether Fingerprint covers exactly the Maven files their build intends to publish as projects, classifiers and publication settings change. A complete [inventory](../../tools/fingerprint-plugin/README.md#inventory-maven-publication-files) describes the selected publications. It cannot reveal a missing project by itself. The [Jsmints rehearsal](../fingerprint-dogfooding.md#jsmints-maven-coverage) required a manual comparison even with a complete inventory.

## Flow

1. A maintainer requests an opt-in Fingerprint Gradle audit for a release entry point and Maven destination at a fixed version and target selection. Today they inspect the publish graph separately and compare it with `generatePublicationFingerprints`.
2. Derive expected files independently of Fingerprint filters from the intended publish tasks, their enablement, descriptors and attached artifacts. Compare with the selected inventory across included builds. Preserve build, project and publication ownership even when coordinates collide.
3. Report missing and extra files by owner, Maven coordinates, extension and classifier. Identify ambiguous owners and any scope the audit could not establish. Return a successful verification only for a demonstrated match. Leave selection and release decisions with the caller.

## Constraints and acceptance evidence

- Exercise the packaged plugin in a composite consumer. An omitted project, an extra disabled publication and a missing executable classifier must each produce a specific discrepancy. Include a POM-only marker and a platform sharing coordinates with a disabled publication. Correcting selection alone should clear the report.
- Use the [Jsmints inventory](../fingerprint-dogfooding.md#establish-the-expected-files) as a cross-check at `afb9729d`, version 1.2.3, default targets, explicit libraries and plugins publish entry points and Sonatype destination. The 137-file subset should identify the three missing dependency-bom files. Including the whole project should expose the 11 extra files and coordinate collision. With [bom-only selection](../work_completed/TOOL-210-select-maven-publications.md), verify all 31 publications and 140 files by identity.
- Distinguish a paused or unresolved release graph from verified coverage. Explain limits for execution-time conditions. Dry-run SKIPPED labels alone cannot prove enablement. No credentials, signing, uploads, repository sidecars or Plugin Portal verification required.
- Keep ordinary fingerprint generation, comparisons, digests and publish graphs unchanged. Document how to run the audit and correct a discrepancy without a second hand-maintained release list.

## Plan

1. Reproduce the omitted project in a composite consumer and establish which release graph facts Gradle exposes safely without running publication. Deliver the first opt-in check for missing and extra owners with explicit diagnostics for unknown scope.
2. Compare individual file roles and colliding owners, exercise the Jsmints cases and document the supported scope and invocation in the plugin guide.
