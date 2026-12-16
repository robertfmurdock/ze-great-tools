# TOOL-116 — Make Work Cards test inputs explicit and lazy

**Work card protocol: 5**

## Goal

Resolve a JVM runtime for TestKit and defer CLI launcher path resolution until the test needs it.

## Flow

Gradle resolves testedPlugin into pluginUnderTestMetadata for functionalTest. Separately, installNodeCli provides the installed executable to jsNodeTest.

## Constraints and acceptance evidence

Inspect resolvableConfigurations and dependencyInsight for JVM runtime selection. Run TestKit against that classpath. Confirm the installed Node executable runs with configuration cache reuse and a real path. Keep task dependencies inferred from inputs.

## Plan

1. Declare runtime attributes on the test consumer and use configureEach for Test tasks.
2. Defer launcher resolution using an execution-time API supported by the Kotlin JS runner. Verify both test paths and repository check.

## Execution log

- [TOOL-112](../work_completed/TOOL-112-review-work-cards.md) confirmed missing attributes in Gradle's report. Current tests pass.
