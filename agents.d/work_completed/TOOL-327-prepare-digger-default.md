# TOOL-327 — Prepare publisher verification for Digger reports

**Work card protocol: 8**

## Goal

Give CLI and Gradle callers a verified migration to fresh tags while keeping 5.x reports local by default. Follow the [preparation handoff](TOOL-156-january-major-removals.md#preparation-handoff).

## Flow

CLI options and the Gradle extension override `.digger`. CLI `ContributionCommand` passes the merged nullable setting through `DiggerCoreFactory`. Gradle `DiggerExtension.requireFreshTags` supplies a lazy convention. Current, all and compact release queries (`release` / `diggerRelease`) all reach `DiggerCore.matchingTags`. Keep omission false on 5.x.

## Constraints and acceptance evidence

Compare missing, restored and unreachable publisher cases below on both reports. Preserve explicit false, precedence, failure diagnostics and older JSON. Make local-only histories explicit before cutover.

## Outcome and component map

2027-01-01 — CLI and Gradle take the verified default from [DiggerCore](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/DiggerCore.kt). Explicit false keeps local reporting. Contribution loses the singular getter while the JSON bridge keeps both keys and old input.

### Test walkthrough

[CurrentContributionTestSpec](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/CurrentContributionTestSpec.kt) missingReleaseBlocksCurrentUntilRestoringOnlyV1 and its all-report counterpart reject missing v1 with omission and explicit true, then restore credit. unavailablePublisherBlocksBothExportsByDefault covers failed access. The compact query counts a single publisher read. The local 6.0.0 compact query with explicit false returned 5.31.1 as predecessor. No private publisher access tested.

See the [6.0.0 release evidence](TOOL-156-january-major-removals.md#release-evidence) and [migration steps](../../docs/upgrading-to-v6.md).

**Independent review** — See [cutover reviews](TOOL-156-january-major-removals.md#execution-log) and the preparation reviews below. The coordinator reconciled the final tag diff and guide after fixes. No second registry inspection or independent review of this closeout text.

## Execution log

- 2026-12-30 — RoB approved retiring the Kotlin `Contribution.storyId` getter at v6. Keep the JSON contract and explicit local mode.
- Pinned local mode in twelve regex examples, both shallow recovery examples and the CLI synthetic warning fixture. Forcing verification in the current major-regex example produced “Choose a configured publisher” on JVM CLI and TestKit. The CLI warning fixture failed for the same reason, and both shallow reports stopped on “missing locally: v1”. Dedicated default and publisher examples retain their own setup.
- Scoped JVM and Node CLI and Gradle TestKit checks passed, including the compact named query. No new invocations per check. The 12 regex cases previously summed to 2.53 s JVM, 2.01 s Node and 7.31 s TestKit. A focused run took 3.20 s, 1.84 s and 13.32 s respectively, including 8.21 s in the first TestKit case. Concurrent builds and startup make these unsuitable as a speedup estimate. Another agent reviewed the fixture changes alongside TOOL-328 in 56 s, no findings, token count unavailable.
- 2027-01-01 — [TOOL-325](../work_completed/TOOL-325-verify-5x-delivery.md) confirmed the 5.31.0 migration pin.

## Cutover handoff

- Set [DiggerCore.Defaults.REQUIRE_FRESH_TAGS](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/DiggerCore.kt) to true. Rebuild [DiggerExtension](../../tools/digger-plugin/src/main/kotlin/com/zegreatrob/tools/digger/DiggerExtension.kt) with that constant because Kotlin inlines it. Keep the file convention, explicit overrides, remote selection and publisher diagnostics.
- Remove the omitted-setting warning from core and the extension, its `ConventionUse` tracker, `FreshTagsDefaultChange.kt`, the dedicated warning examples in both shared specs and `FreshTagsDefaultChangeFunctionalTest`. Keep general warning escalation, injected task warnings, and shallow and explicit-local coverage. In the missing-v1 and unavailable-publisher examples exercise omission as well as explicit verification. Update the guide and help for the new default.
- Delete only the deprecated Kotlin getter in [Contribution.kt](../../tools/digger-model/src/commonMain/kotlin/com/zegreatrob/tools/digger/model/Contribution.kt) and `deprecatedStoryIdJoinsTheStoryIds`. Use `storyIds` or `storyIds.ifEmpty { null }?.joinToString(", ")` for the old display. Preserve [JSON](../../tools/digger-json/src/commonMain/kotlin/com/zegreatrob/tools/digger/json/ContributionDataJson.kt) output of both keys and input fallback for older files.

## Prior evidence and decision history

- [Digger assessment](../work_completed/TOOL-158-assess-digger.md) and [TOOL-91](../work_completed/TOOL-91-digger-multiple-story-ids-per-commit.md) explain the original deprecation.

[TOOL-182 implementation](../work_completed/TOOL-182-digger-tag-freshness.md) · [TOOL-190 consumer trial](../work_completed/TOOL-190-digger-rollout-evidence.md) · [Recovery guide](../../tools/digger-guide/src/commonMain/resources/help/digger-guide.md)

**Approved for the January 2027 major release.** When verification is unspecified, both CLI and Gradle must verify release tags for current and all reports. On major candidates, check that omission matches the Required column below in all three cases. Preserve local reporting for omission and explicit false throughout the current major. RoB left permanent opt-out support open. No concrete offline caller was identified. Retain explicit settings and their coverage unless RoB separately approves removal.

When changing the default, keep the twelve [TOOL-285](../work_completed/TOOL-285-git-fixture-cost.md#outcome) `canReplace*Regex` cases local. Supply `requireFreshTags = false` for those histories so publisher lookup cannot preempt the regex assertions. Keep the omitted-setting and verified publisher cases separate.

**Earliest verified consumers (2026-12-21).** Ran `@continuous-excellence/digger@5.16.0` from npm on Node 26 and the [5.16.0 JVM and Linux x64 downloads](https://github.com/robertfmurdock/ze-great-tools/releases/tag/5.16.0) (Linux under Docker). The Gradle consumer loaded local plugin classes at 5a8c7d53. The [Plugin Portal](https://plugins.gradle.org/plugin/com.zegreatrob.tools.digger) lists 5.11.1, predating verification. After the [publishing pause](../work_completed/TOOL-136-pause-maven-publishing.md), install the first public plugin supporting verification and record its version. Skipped releases will not be backfilled. Repeat the comparison on that plugin and all major candidates before switching.

**Try both reports** in a full checkout. Confirm that origin publishes releases with `git remote -v`. Only a sole remote can be inferred. Start without file overrides.

- Run `digger current-contribution-data . --format=json` and `digger all-contribution-data . --format=json`. Repeat with `--no-require-fresh-tags`, then with `--require-fresh-tags --tag-remote=origin`.
- With the Gradle plugin applied, run `./gradlew currentContributionData allContributionData --continue` unconfigured, then with `digger { requireFreshTags.set(false) }`, then with `digger { requireFreshTags.set(true); tagRemote.set("origin") }`. Read fresh successes in `build/digger/current.json` and `all.json`. Discard stale files on failure.
- Both adapters accept `{"requireFreshTags":true,"tagRemote":"origin"}` in the target repository’s `.digger`. Flags and extension values override the file. On the current major, naming a remote alone leaves verification off by default.

**Observed at fixed v2 HEAD** across all four consumers. The publisher had v0, v1 and v2. Each of the last two releases added one commit.

| Checkout | Omitted and explicit false, each run separately | Required |
| --- | --- | --- |
| Only v1 missing | Current and all assigned TOOL-198 and TOOL-191 to v2. All omitted v1. | Both blocked credit and identified v1. CLI returned `TAG_MISMATCH`. |
| After `git fetch --no-tags origin tag v1` | Current showed only TOOL-191 for v2. All also showed TOOL-198 for v1. | Same split. |
| Tags restored, origin points to absent directory | Same split using local tags. | Both blocked credit. CLI returned `TAG_PUBLISHER_UNAVAILABLE`. |

CLI failures exited 1 with no data. Both Gradle tasks failed with the corresponding diagnostic. A [live recovery](../digger-dogfooding.md#release-boundary-verification) also separated nine released commits from eight pending ones.

**Connectivity cost.** Each verified report adds one read-only publisher query with a 30-second deadline. In one npm current report against GitHub over HTTPS, Git traced 313 ms for `ls-remote` and no such query with omission or false. This single mismatch sample cannot predict CI latency or private authentication costs. Prepare unattended credentials and trusted SSH host keys. Verification compares filtered names and tag object IDs, so reannotation can block reports. Agreement cannot establish complete history or reveal hidden tags.
