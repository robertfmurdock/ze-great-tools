# TOOL-270 — Align Tools plugin implementations in the BOM

**Work card protocol: 7**

## Goal

Let build logic authors import the [Tools BOM](../../tools/tools-bom/build.gradle.kts) and omit versions for every Tools plugin implementation published to Maven Central. Keep plugin requests and standalone library support unchanged.

## Flow

Local publication tasks → platform constraints → generated POM and Gradle variants → versionless implementation dependencies in consumer build logic.

## Constraints and acceptance evidence

Compare both formats against all six plugin projects and the four existing library constraints. Check whether the plugin metadata supplies required internal versions. Keep markers out. Local generation cannot establish registry availability.

## Outcome

The BOM now covers all six implementations. The [Gradle playbook](../context/GRADLE_PLAYBOOK.md#tools-bom-maintenance) records the default for future plugins.

## Execution log

- 2026-12-22 — RoB chose consistent plugin coverage after [TOOL-143](../work_completed/TOOL-143-release-publication-versions.md) checked documented direct library use. The baseline POM and both variants omit these two plugins.

- 2026-12-22 — RoB raised whether plugins need internal constraints to work. Both added implementations supply their own runtime dependencies, so no additional library constraints were needed.

## Component map and verification walkthrough

1. **Local publication tasks and platform constraints.** Ran the playbook's BOM generation tasks with a local version of 5.22.3. The two new project constraints use the same Java platform as the original eight. Gradle review found no additional wiring needed.
2. **Generated POM and Gradle variants.** Dependency management, apiElements and runtimeElements each gained exactly github-checks-plugin and work-cards-plugin at 5.22.3. All eight previous entries remained and no markers appeared.
3. **Versionless implementation dependencies.** Build logic importing the platform can omit both implementation versions. Generated [Work Cards](../../tools/work-cards-plugin/build.gradle.kts) runtime metadata requests work-cards-core at 5.22.3 in Gradle and work-cards-core-jvm at 5.22.3 in Maven. The [GitHub Checks](../../tools/github-checks-plugin/build.gradle.kts) POM has no internal Tools dependency. Verification stopped at metadata and did not run an external consumer.

## Implementation notes

Use the existing Gradle publication tasks to compare the actual outputs before and after. A separate TestKit build would duplicate platform generation and require a second project inventory for this declarative change.
