# TOOL-290 — Declare Tagger side-effect tasks truthfully

**Work card protocol: 8**

## Goal

Tagger Gradle plugin users, including Tools' own release build, should be able to configure and reason about `tag` and `release` the same way as other Gradle tasks. That means lazy inputs, annotations that match what each task does, and one consistent rule for skipping snapshots. Observed during [TOOL-289](../work_completed/TOOL-289-main-ci-failure.md). RoB approved lazy version configuration on 2026-12-26.

Compatibility: `TagVersion` and `ReleaseVersion` are public plugin API ([supported API boundaries](../context/TOOL_DESIGN.md#supported-api-boundaries)). Any change to `version` follows [current-major incubation](../context/TOOL_DESIGN.md#designing-for-a-major-release), and removals go to [TOOL-156](../work/TOOL-156-january-major-removals.md).

## Flow

1. [TaggerExtension](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/tagger/TaggerExtension.kt) accepts `tagger { releaseVersion.set(providers.gradleProperty("candidate")) }`. Settle the provider by graph construction. The default follows `project.version`. Publication coordinates stay with the build.
2. [TaggerPlugin](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/TaggerPlugin.kt) supplies [TagVersion](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/tagger/TagVersion.kt) and [ReleaseVersion](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/tagger/ReleaseVersion.kt) with `versionProperty`. A task-specific property wins over the eager legacy field. Release follows the tag by default. A disagreement stops the release graph before any tag.
3. The plugin checks the project at application and task realization. An observed snapshot blocks publication even if later configuration changes the project version. The effective version also guards execution. The release graph fixes the inputs before selecting `publish` finalizers. GitHub creation, upload, verification and draft publication receive the tag version.

## Acceptance evidence

- [TagFunctionalTest](../../tools-tests/tagger-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/tagger/TagFunctionalTest.kt) exercises `lazySnapshotVersionSkipsTagAndReleaseWithoutPublishing` with a value supplied after realization. `snapshotAtTagRealizationCannotPublishAfterAStableVersionIsAssigned` covers the opposite transition with GitHub enabled. Both assert no tag and no scheduled publish. `conflictingReleaseVersionStopsBeforeTagging` checks that a conflicting override leaves the local Git fixture unchanged.
- `legacyVersionAssignmentsStillTagTheRequestedVersion` checks actual tag names under Kotlin DSL warnings as errors. Compiled task types retain the String field, getter and setter. [AdditionalTasksFunctionalTest](../../tools-tests/tagger-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/tagger/AdditionalTasksFunctionalTest.kt) checks exact GitHub create arguments with a separate candidate and configuration cache reuse. No live release required.
- [TaggerPluginTest](../../tools-tests/tagger-plugin-test/src/test/kotlin/com/zegreatrob/tools/tagger/TaggerPluginTest.kt) checks the enabled state on all six tasks when the project becomes a snapshot after application. Plugin validation checks the input declarations.

## Execution log

- 2026-12-23: Card written from TOOL-289 observations. No implementation yet.
- 2026-12-26 — Implementation notes before the metadata change. At `a13b4bff`, `javap -v` showed `@CacheableTask` on all six types in Flow. None declares outputs. A run with the build cache cannot demonstrate the wrong declaration because Gradle has nothing to restore. Use compiled annotation inspection before and after, plugin validation and existing functional scenarios for behavior. A new test asserting annotations would duplicate the implementation. Choose `@DisableCachingByDefault` to retain Gradle input tracking and validation. No task graph, version or snapshot changes.
- 2026-12-26 — The compiled task types now declare why caching is disabled. TagVersion pushes a tag. ReleaseVersion checks the live branch and version. CalculateVersion reports Git state and can append to GITHUB_ENV. CommitReport and PreviousVersion print reports. ValidateGithubReleaseAssets checks file existence. No output or cache hit was removed.
- Source inspection confirms a separate timing risk. [TaggerPlugin.apply](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/TaggerPlugin.kt) captures the snapshot flag immediately. If the plugin sees `unspecified` and the build then sets a snapshot version before task realization, `tag` reads the snapshot and disables itself. The other tasks still use the earlier false flag, even though GitHub arguments read the later version. [TaggerPluginTest](../../tools-tests/tagger-plugin-test/src/test/kotlin/com/zegreatrob/tools/tagger/TaggerPluginTest.kt) sets the version before applying the plugin in the snapshot examples. Cover both orders when deciding the input contract, including the reverse transition that could enable publication. No release task was invoked against a live destination.
- 2026-12-26 — Verified all six compiled declarations with `javap -v`. Tagger plugin validation, check, unit tests and 185 functional cases passed.
- **Independent review** — Reviewed. A read-only agent checked all six declarations against task effects and found no changes to inputs or execution. This review predated the version change.
- 2026-12-26 — RoB chose lazy configuration. A delegating accessor would remove the public JVM field. Compiler deprecation failed both the root build and the legacy fixture with Kotlin DSL warnings as errors. Retain the field and document migration now. Defer compiler warnings and removal to a separate decision. The provider must resolve before Gradle schedules publishers, so a task output generated during this invocation is unsuitable.
- **Independent review** — A read-only reviewer identified reverse-order snapshot publication, mutable version inputs and the warnings-as-errors break. Added the snapshot veto, froze graph inputs and kept the legacy API warning-free. The reviewer checked the revised diff and found no further blockers. Both passes took about a minute combined. Token usage unavailable.
