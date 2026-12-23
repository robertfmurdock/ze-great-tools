# TOOL-289 — Explain and fix the failing main CI run

**Work card protocol: 7**

## Goal

RoB reports that GitHub Actions on `main` is failing and suspects a bug in a recently landed feature. Find the failing workflow, establish the cause and, if it is a defect, fix it so `main` is green again and contributors can trust CI and release output.

Answer: latent defects in [TOOL-165](../work_completed/TOOL-165-tagger-revision.md) provenance verification (2026-12-20) were activated by [TOOL-271](../work_completed/TOOL-271-dogfood-major-defaults.md) (`0ee1bd9d`, 2026-12-22). TOOL-271 added a root `.tagger` with `releaseBranch: main` and `provenance: required`. The first forced-snapshot build after that, `c6eedfb6` (run 51252379502 onward), failed. Forced-snapshot runs before `.tagger` existed passed, for example 50900699434. There the CLI smoke check had no config and calculated a snapshot, so it wrote no record. `:tag` still ran, and core only warned.

This card was first written from RoB's description alone and then updated from evidence.

## Flow

1. Push to `main` → `main.yml` Build job. *Compare release fingerprints* matches the previous release, so *Version* runs `calculateVersion -PtaggerForceSnapshot=true` → `TAGGER_VERSION=5.24.2-SNAPSHOT`. Snapshot calculations save no record (`ChangeType.kt` `calculateNextVersion`).
2. *Build* runs `checkRelease` → `check` → `:command-line-tools:tagger-cli:confirmJsTaggerCanRun`, which runs the real `tagger calculate-version` in the repository. `.tagger` sets `provenance: required` and the smoke check does not force a snapshot, so it writes `version=5.24.2` to `.git/tagger-calculation`.
3. *Release snapshot* runs `release` → `:tag` with `5.24.2-SNAPSHOT`. `TagVersion` overrode `getEnabled()` to skip snapshots, but Gradle does not consult that override, so the task ran. Core `tag` verified provenance before applying its own snapshot rule, so the stale record failed the build: `Expected 5.24.2 at <sha> … got 5.24.2-SNAPSHOT`.

After the fix: `confirmJsTaggerCanRun` runs with `--provenance=disabled` and writes no record. `registerTagTask` sets `enabled = false` for snapshot versions, the same rule `release` and the GitHub release tasks use. Core `tag` returns the `being snapshot` warning before reading any record, so the CLI exits cleanly.

## Constraints and acceptance evidence

- The failing job on `main` passes after the fix (CI run on the fix commit).
- `./gradlew check -q --console=plain` passes locally.
- Keep the recent feature's intended behavior intact.

## Defect escape

`TagTestSpec` covered required provenance only for release versions. TOOL-271 checked the new settings with a local calculation and a tag dry run on a release version. It ran no hosted build, so the forced-snapshot path went unexercised. That path runs only when the fingerprint matches the previous release. The new `TagTestSpec.snapshotVersionIsLeftUntaggedWithoutCheckingAnEarlierReleaseCalculation` runs against both the CLI and the plugin. It reproduced the CI message on both before the fix. `TagFunctionalTest.snapshotTagTaskIsSkippedEvenWhenWarningsAreErrors` asserts that the `:tag` outcome is `SKIPPED` under `--configuration-cache`. It fails with the old `getEnabled()` override, or with the `enabled` assignment removed, even with the core fix in place. So it guards the Gradle skip on its own. `TaggerPluginTest` "tag task disabled for SNAPSHOT versions" pins `enabled == false`, matching the GitHub release task tests.

## Plan

1. Push the fix commit (needs RoB's go-ahead) and confirm that the next `main` Build run passes the *Release snapshot* step. Then archive.

## Execution log
- 2026-12-23: Failing runs 51252379502 and 51259744805 both fail at `:tag` with the stale-record message. The record comes from `confirmJsTaggerCanRun` (the log shows `Calculation record: …/.git/tagger-calculation` during `check`). The last forced-snapshot-free success was `5a9b7ae4`, which was tagged 5.24.1.
- 2026-12-23: Fix landed locally in one `[patch]` commit covering core, plugin, the smoke task and the tests. `./gradlew check` passes. The record fix alone would have hidden the plugin skip bug. The core reorder alone would still fail any build with `warningsAsErrors`. That is why all three changes ship together.
- 2026-12-23: Follow-up review. Correction: TOOL-271's `.tagger` triggered the failure, not a fingerprint change. A scan of `main` runs shows the smoke check calculated a snapshot on every run until `0ee1bd9d`. The plugin test now asserts on the task outcome instead of console text and runs with the configuration cache. Gradle review left two existing `TagVersion` issues out of scope: it is marked `@CacheableTask` despite having no outputs, and `version` is a `lateinit var` rather than a `Property`.
- 2026-12-23: Aligned with the plugin convention at RoB's request. The first fix used `onlyIf` inside `TagVersion`, which left `tasks.tag.enabled` reporting `true` for snapshots, unlike the sibling tasks. The skip now sets `enabled` at registration.
