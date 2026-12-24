# TOOL-290 — Declare Tagger side-effect tasks truthfully

**Work card protocol: 7**

## Goal

Tagger Gradle plugin users, including Tools' own release build, should be able to configure and reason about `tag` and `release` the same way as other Gradle tasks. That means lazy inputs, annotations that match what each task does, and one consistent rule for skipping snapshots. Observed during [TOOL-289](../work_completed/TOOL-289-main-ci-failure.md); not yet requested as delivery.

Compatibility: `TagVersion` and `ReleaseVersion` are public plugin API ([supported API boundaries](../context/TOOL_DESIGN.md#supported-api-boundaries)). Any change to `version` follows [current-major incubation](../context/TOOL_DESIGN.md#designing-for-a-major-release), and removals go to [TOOL-156](TOOL-156-january-major-removals.md).

## Flow

1. `TaggerPlugin.registerTagTask` and `configureReleaseTask` copy `project.version` into a `lateinit var version: String` (`@Input`) when the task is realized. Today a caller can only replace it eagerly, for example `tasks.named<TagVersion>("tag") { version = "1.2.3" }`. Nothing can wire it from a provider.
2. `TagVersion` and `ReleaseVersion` are `@CacheableTask` but declare no outputs. `TagVersion` creates and pushes a Git tag. With no outputs Gradle never caches either task, so the annotation is a no-op that misdescribes them. Other Tagger tasks (`CalculateVersion`, `CommitReport`, `PreviousVersion`, `ValidateGithubReleaseAssets`) carry the same annotation. Check each against its outputs.
3. Snapshot skipping reads the version from two places. `release` and the GitHub release tasks set `enabled` from an `isSnapshot` read from `project.version` in `TaggerPlugin.apply`. Since TOOL-289, `tag` sets `enabled` at registration from its own `version`. Probe: is the value read in `apply` stale when a build sets `project.version` after applying the plugin?

## Constraints and acceptance evidence

- Existing callers that assign `version` keep working on the current major, and `TaggerPluginTest` or `TagFunctionalTest` shows that.
- A caller can wire the version lazily through the new input, and a functional test configures it from a provider.
- No Tagger task claims cacheability it cannot provide, and plugin validation (`validatePlugins`) stays clean.
- Snapshot skipping for `tag`, `release` and the GitHub tasks reads one version source. The existing tests that assert `enabled == false` for snapshots, plus `TagFunctionalTest.snapshotTagTaskIsSkippedEvenWhenWarningsAreErrors`, cover it.

## Plan

1. Decision for RoB: add a `Property<String>` input under a new name and keep `version` as a deprecated delegating accessor, or leave `version` until the major.
2. Replace `@CacheableTask` on side-effect and output-less tasks with `@DisableCachingByDefault(because = …)` or `@UntrackedTask`, whichever matches.
3. Implement the chosen input and the snapshot rule in one slice across both tasks, with tests.

## Execution log

- 2026-12-23: Card written from TOOL-289 observations. No implementation yet.
