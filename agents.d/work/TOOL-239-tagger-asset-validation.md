# TOOL-239 — When can a missing release asset first stop Tagger?

**Work card protocol: 7**

## Goal

Determine whether Gradle callers need custom wiring to catch missing required GitHub assets before creating a tag or draft. Give RoB a recommendation and runnable local example in the [release handoff notes](../selective-publication-ideas.md#required-draft). Preserve ordinary successful releases, snapshots and caller-owned best-effort uploads.

## Flow

1. Trace a clean tracking checkout through `calculateVersion`, the ordinary build and `release`. Compare [Tagger's task wiring](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/TaggerPlugin.kt) and [validation](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/tagger/ValidateGithubReleaseAssets.kt) with [Tools’ explicit dependency](../../build.gradle.kts#L342-L353) and TestMints' draft setup at `af213ca5`.
2. In a disposable Gradle consumer, use a local bare remote and recording gh stand-in. Configure a real producer and a required path. Run with complete outputs, a producer that fails and a successful build that omits a declared asset. Check which cases an ordinary workflow can reach. Keep normal calculation, tag and finalizers enabled.
3. Record task results, exit status, remote refs and gh calls through create, upload and publish. Repeat calculation in a fresh checkout after failure. If a late failure occurs, compare the existing dependency workaround and the smallest candidate plugin change using the same observations.

## Constraints and acceptance evidence

- Use the current plugin. Distinguish version differences from TestMints’ pinned Tagger 5.11.0. No live credentials, external writes or edits to clients. Dry-run ordering is a clue. A case for changing behavior requires an observed avoidable side effect in supported use.
- Check producer dependencies, assets built during release, direct tag usage, disabled GitHub releases, empty assets and snapshots before recommending earlier validation. Identify cycles or added work. Separate draft and direct publication where consequences differ. Keep uploads outside Tagger outside its gate.
- Show exact customer wiring, what it prevents and what still runs. If ordinary generation already stops the failure or existing wiring suffices, explain that result and stop. Otherwise specify the safe task boundary, compatibility impact and a regression scenario. No behavior switch approved.

## Plan

1. Run the normal release controls first. Follow any reachable late failure through recovery and compare remedies before writing the decision.

## Execution log

- 2026-12-21 — TestMints' stable dry run placed validation after tag and draft creation. Its four generated assets validated successfully. No missing-asset failure was observed.

## Cards to write

- Only for demonstrated harm, write a Tagger implementation or focused wiring guide with the actual failing trace, preserved task paths and expected remote state. For a breaking default, include a current-major migration path and link the proposal to [TOOL-156](TOOL-156-january-major-removals.md).
