# TOOL-290 — Declare Tagger side-effect tasks truthfully

**Work card protocol: 8**

## Goal

Tagger Gradle plugin users, including Tools' own release build, should be able to configure and reason about `tag` and `release` the same way as other Gradle tasks. That means lazy inputs, annotations that match what each task does, and one consistent rule for skipping snapshots. Observed during [TOOL-289](../work_completed/TOOL-289-main-ci-failure.md). The cache declarations are corrected. The version contract remains open.

Compatibility: `TagVersion` and `ReleaseVersion` are public plugin API ([supported API boundaries](../context/TOOL_DESIGN.md#supported-api-boundaries)). Any change to `version` follows [current-major incubation](../context/TOOL_DESIGN.md#designing-for-a-major-release), and removals go to [TOOL-156](TOOL-156-january-major-removals.md).

## Flow

1. `TaggerPlugin.registerTagTask` and `configureReleaseTask` copy `project.version` into a `lateinit var version: String` (`@Input`) when the task is realized. Today a caller can only replace it eagerly, for example `tasks.named<TagVersion>("tag") { version = "1.2.3" }`. Nothing can wire it from a provider.
2. Six outputless tasks originally declared `@CacheableTask`. `TagVersion`, `ReleaseVersion`, `CalculateVersion`, `CommitReport`, `PreviousVersion` and `ValidateGithubReleaseAssets` now declare why caching is disabled.
3. Snapshot skipping reads the version from two places. `release` and the GitHub release tasks set `enabled` from an `isSnapshot` read from `project.version` in `TaggerPlugin.apply`. Since TOOL-289, `tag` sets `enabled` at registration from its own `version`. Probe: is the value read in `apply` stale when a build sets `project.version` after applying the plugin?

## Constraints and acceptance evidence

- Existing callers that assign `version` keep working on the current major, and `TaggerPluginTest` or `TagFunctionalTest` shows that.
- A caller can wire the version lazily through the new input, and a functional test configures it from a provider.
- No Tagger task claims cacheability it cannot provide, and plugin validation (`validatePlugins`) stays clean.
- Snapshot skipping for `tag`, `release` and the GitHub tasks reads one version source. The existing tests that assert `enabled == false` for snapshots, plus `TagFunctionalTest.snapshotTagTaskIsSkippedEvenWhenWarningsAreErrors`, cover it.

## Plan

1. Decision for RoB: add a `Property<String>` input under a new name and keep `version` as a deprecated delegating accessor, or leave `version` until the major.
2. Implement the chosen input and the snapshot rule in one slice across both tasks, with tests.

## Execution log

- 2026-12-23: Card written from TOOL-289 observations. No implementation yet.
- 2026-12-26 — Implementation notes before the metadata change. At `a13b4bff`, `javap -v` showed `@CacheableTask` on all six types in Flow. None declares outputs. A run with the build cache cannot demonstrate the wrong declaration because Gradle has nothing to restore. Use compiled annotation inspection before and after, plugin validation and existing functional scenarios for behavior. A new test asserting annotations would duplicate the implementation. Choose `@DisableCachingByDefault` to retain Gradle input tracking and validation. No task graph, version or snapshot changes.
- 2026-12-26 — The compiled task types now declare why caching is disabled. TagVersion pushes a tag. ReleaseVersion checks the live branch and version. CalculateVersion reports Git state and can append to GITHUB_ENV. CommitReport and PreviousVersion print reports. ValidateGithubReleaseAssets checks file existence. No output or cache hit was removed.
- Source inspection confirms a separate timing risk. [TaggerPlugin.apply](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/TaggerPlugin.kt) captures the snapshot flag immediately. If the plugin sees `unspecified` and the build then sets a snapshot version before task realization, `tag` reads the snapshot and disables itself. The other tasks still use the earlier false flag, even though GitHub arguments read the later version. [TaggerPluginTest](../../tools-tests/tagger-plugin-test/src/test/kotlin/com/zegreatrob/tools/tagger/TaggerPluginTest.kt) sets the version before applying the plugin in the snapshot examples. Cover both orders when deciding the input contract, including the reverse transition that could enable publication. No release task was invoked against a live destination.
- 2026-12-26 — Verified all six compiled declarations with `javap -v`. Tagger plugin validation, check, unit tests and 185 functional cases passed.
- **Independent review** — Reviewed. A read-only agent checked all six declarations against task effects and found no changes to inputs or execution. The snapshot timing issue remains open.
