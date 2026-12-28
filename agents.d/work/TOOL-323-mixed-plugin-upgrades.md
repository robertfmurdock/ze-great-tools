# TOOL-323 — Verify independent upgrades of published Gradle plugins

**Work card protocol: 8**

## Goal

Let a Gradle consumer upgrade one of Tagger, Digger or Work Cards within the current major and keep using tasks from an older companion plugin. Establish which published combinations exercise the two linkage risks found during review and fix any reproducible incompatibility at its owner.

## Flow

1. Start from the published plugin IDs and versions in the release records. Choose the last published callers of the affected signatures and a newer companion that brings in the changed shared library. Record the resolved plugin and core versions. A retained plugin may have a different version from the release tag.
2. Upgrade Tagger alongside older Digger. Run `currentContributionData` against known history and check the report against the expected release and authors.
3. Upgrade Digger or Tagger alongside older Work Cards. Run `listWorkCards` with its original defaults and `showWorkCardsSkill`. Check that the complete list and skill still render. Only plugins that supply skills to the shared installer should contribute one.

## Constraints and acceptance evidence

- Compare each affected task with its pre-upgrade result. Show that the older plugin actually executed against the newer core. A successful plugin application, same-version TestKit classpath or method lookup alone leaves that question open.
- Use existing consumer builds or permanent integration coverage and actual published artifacts. Record the release record, dependency selection and observable result for each path. If publication or registry access is missing, identify the unverified path. Follow [experiment rules](../context/TESTING.md#tests-and-temporary-experiments) before any disposable consumer rehearsal.
- Keep the normal feedback loop fast. Reuse existing JVM checks for known signatures. For a newly demonstrated gap, use the smallest failing TestMints example that catches it and report its runtime. Avoid a cross-product of versions or registry downloads on every check.

## Plan

1. Inspect published metadata and existing consumer coverage. Select one upgrade per distinct resolution path and verify the tasks above.
2. Repair any demonstrated break while preserving older callers. Record supported combinations, evidence and limits. If everything works, close with the evidence.
3. Have a second reviewer check that local substitutions or a shared test classpath could not have masked the published versions.

## Execution log

- 2026-12-28 — [Digger constructor](../work_completed/TOOL-318-digger-commit-evidence.md) and [Work Cards entry points](../work_completed/TOOL-316-bounded-work-card-list.md) were restored before release. [Project skill integration](../work_completed/TOOL-312-project-skills.md) covered plugin order and local edits. Published mixed versions remain unverified.
