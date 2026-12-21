# TOOL-182 — Let Digger callers require up-to-date release tags

**Work card protocol: 6**

## Goal

Protect release credit in current and all reports. [TOOL-181](TOOL-181-digger-missing-release-tags.md) demonstrated silent misattribution when full history lacked a release tag. Its manual workflow advice is superseded.

## Flow

1. CLI and Gradle callers select a trusted publisher by configured remote name or rely on the sole remote. Flags and extension values override the target repository’s file settings. Enable verification with --require-fresh-tags or requireFreshTags=true. Otherwise reports use local tags.
2. When enabled, DiggerCore compares matching tag names and object IDs before selecting credit windows. GitAdapter lists publisher refs once per report without fetching, using noninteractive Git and SSH settings and a 30-second deadline.
3. On agreement the caller gets ordinary credits. Otherwise CLI JSON carries an error without data and Gradle fails before writing or exporting credits. The [guide](../../tools/digger-guide/src/commonMain/resources/help/digger-guide.md) covers migration and recovery.

## Outcome

Opt-in implementation ecf7968b followed by bounded publisher queries and diagnostics. Omission and false preserve local reports. One advertisement per verified report keeps separate calls independent. Changing the default and deciding future opt-out behavior remain with RoB. See the [January register](../work/TOOL-156-january-major-removals.md#digger-release-tag-verification). Tag object differences can reflect reannotation alone. Agreement cannot establish completeness of history, hidden refs or stability during concurrent changes.

## Component map and test walkthrough

### CLI and Gradle

- [Current](../../command-line-tools/digger-cli/src/commonTest/kotlin/com/zegreatrob/tools/digger/cli/CurrentContributionDataTest.kt) and [all](../../command-line-tools/digger-cli/src/commonTest/kotlin/com/zegreatrob/tools/digger/cli/AllContributionDataTest.kt) exercise [DiggerConfig](../../tools/digger-json/src/commonMain/kotlin/com/zegreatrob/tools/digger/json/DiggerConfig.kt) and [CLI translation](../../command-line-tools/digger-cli/src/commonMain/kotlin/com/zegreatrob/tools/digger/cli/DiggerCoreFactory.kt). explicitFalseKeepsAllCreditsLocalWithAnUnavailablePublisher and disablingConfiguredVerificationAvoidsRemoteAccess verify that false and the negative flag keep reports local. Shared command traces check that omission skips ls-remote. reannotatedAndLocalOnlyTagsFailAsJsonEvenAtSameCommit overrides both file settings, then checks both differences in the failure. multipleRemotesRequirePublisherSelectionBeforeContact rejects ambiguity. untaggedPublisherAllowsAllCreditsAfterOneQuery covers empty inventories.
- [DiggerExtension](../../tools/digger-plugin/src/main/kotlin/com/zegreatrob/tools/digger/DiggerExtension.kt) supplies the same settings to tasks and direct calls. [extensionRequiresPublisherBeforeEitherTaskExportsCredits](../../tools-tests/digger-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/digger/ContributionFreshnessFunctionalTest.kt) selects an unavailable publisher and checks both failed tasks and unchanged GitHub environment.

### DiggerCore and GitAdapter

- [DiggerCore](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/DiggerCore.kt) uses [verifiedTags](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/VerifiedTags.kt) before computing credits. [missingReleaseBlocksCurrentUntilRestoringOnlyV1](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/CurrentContributionTestSpec.kt) and [missingReleaseBlocksAllUntilRestoringOnlyV1](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/AllContributionTestSpec.kt) expose the original escape. A depth check could not see missing tags. At fixed HEAD both adapters reject missing v1, then recover the exact author and story rows after fetching just v1 despite an excluded local tag. The shallow fixture checks the existing local warning and recovery path.
- [GitAdapter](../../tools/git-adapter/src/commonMain/kotlin/com/zegreatrob/tools/adapter/git/GitAdapter.kt) reads local objects and boundaries together. [stalledPublisherStopsBeforeItsTransportCompletes](../../tools/git-adapter/src/commonTest/kotlin/com/zegreatrob/tools/adapter/git/GitAdapterTest.kt) checks a 200 ms deadline against a three-second transport with lower and upper bounds. authenticationFailureExplainsCredentialsWithoutEchoingSensitiveGitOutput and unavailablePublisherFailsAsJsonWithoutCredits check sanitized codes through the CLI.

## Review

Testmints review and a focused independent review strengthened the deadline assertion, closed macOS query stdin and clarified how OpenSSH configuration replaces custom SSH commands. The review took about a minute, token usage unavailable. Separate platform runners keep existing local Git operations unchanged. A transport-specific timeout alone would leave helper waits unbounded. Linux x64 was cross-compiled only. The deterministic tests do not cover every helper, live authentication failure or host key change.

## Execution log

- 2026-12-20 — RoB prioritized attribution integrity and proposed the staged default. A successful report can silently assign earlier work to the wrong release. Requiring analysts to supply both boundaries assumes they already know what may be missing.
- 2026-12-20 — RoB questioned demand for offline reports. We identified no concrete caller. Compatibility explains the current default. Whether to support a permanent opt-out remains open.
- 2026-12-20 — Opt-in slice. GitAdapter reads ordered local boundaries and object IDs together. DiggerCore checks them against one read-only advertisement per enabled report. Mismatch blocks credit even when a reannotation leaves the commit unchanged. CLI JSON distinguishes TAG_MISMATCH from TAG_VERIFICATION_FAILED. The shared missingRelease scenarios restore only v1 at fixed HEAD and check exact credits. TestKit also exercises both exports with an unavailable publisher. The Digger guide covers recovery and limits. Local bare remotes establish behavior, not network latency or helper interaction. Git terminal prompts are disabled, but external helpers and SSH can still wait. No cross-report cache or process deadline this slice.
- 2026-12-20 — RoB requested operational safeguards. Added bounded publisher queries and distinct failure guidance. RoB clarified that the major change was not authorized and approved replacing the unpushed commit to retain opt-in behavior. See the [failure log](../failure-log.md#tool-182).
- 2026-12-20 — [Live checkout recovery](../digger-dogfooding.md#release-boundary-verification) found nine commits already released under a missing tag. Both reports agreed after fetching that tag alone.
