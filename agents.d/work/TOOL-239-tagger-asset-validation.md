# TOOL-239 — Catch missing required GitHub assets before Tagger creates a tag or draft

**Work card protocol: 7**

## Goal

Give Gradle release owners a verified way to catch missing required GitHub assets before remote writes when the assets can be built before tagging. Deliver the working configuration and recovery steps in the [Tagger guide](../../tools/tagger-plugin/README.md). If supported use exposes an avoidable late failure that existing wiring cannot prevent, deliver a compatible remedy here. Preserve ordinary successful releases, snapshots and caller-owned best-effort uploads.

## Flow

1. Trace a clean tracking checkout through `calculateVersion`, the ordinary build and `release`. Compare [Tagger's task wiring](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/TaggerPlugin.kt) and [validation](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/tagger/ValidateGithubReleaseAssets.kt) with [Tools’ explicit dependency](../../build.gradle.kts#L342-L353) and TestMints' draft setup at `af213ca5`.
2. In a disposable Gradle consumer, use a local bare remote and recording gh stand-in. Configure a real producer and a required path. Run with complete outputs, a producer that fails and a successful build that omits a declared asset. Check which cases an ordinary workflow can reach. Keep normal calculation, tag and finalizers enabled.
3. Record task results, exit status, remote refs and gh calls through create, upload and publish. Repeat calculation in a fresh checkout after failure. If a late failure occurs, compare the existing dependency workaround and the smallest candidate plugin change using the same observations.
4. Follow the guide with a packaged plugin in a fresh consumer. Run the missing-asset case, restore the required file through its producer and retry through ordinary version calculation. Trace the resulting remote state and document any assets that genuinely require a later stage.

## Constraints and acceptance evidence

- Use the current plugin. Distinguish version differences from TestMints’ pinned Tagger 5.11.0. No live credentials, external writes or edits to clients. Dry-run ordering is a clue. A case for changing behavior requires an observed avoidable side effect in supported use.
- Check producer dependencies, assets built during release, direct tag usage, disabled GitHub releases, empty assets and snapshots before recommending earlier validation. Identify cycles or added work. Separate draft and direct publication where consequences differ. Keep uploads outside Tagger outside its gate.
- For a missing required file available to validate before tagging, show a failed invocation naming the missing asset, no new remote tag and no draft, upload or publish calls. After repair verify the intended tag and release exactly once. If existing behavior already protects the caller, show the minimal working setup and explain which ordering guarantees it.
- Keep any change compatible and opt-in where needed. For assets produced only after tagging, show the earliest safe check, remaining side effects and recovery without creating a second release. Record evidence in the [handoff notes](../selective-publication-ideas.md#required-draft). Leave any breaking switch to [TOOL-156](TOOL-156-january-major-removals.md).

## Plan

1. Run the normal controls and reproduce any reachable late failure. Compare the existing wiring with the smallest compatible remedy and resolve ordering questions here.
2. Deliver the working path and recovery instructions. For a plugin fix, guard the observed failure at the release boundary. Verify the documented failure and retry with the packaged plugin.

## Execution log

- 2026-12-21 — TestMints' stable dry run placed validation after tag and draft creation. Its four generated assets validated successfully. No missing-asset failure was observed.
- 2026-12-22 — The dry run alone cannot establish harm. Close on a usable release path with observed remote state and recovery.
