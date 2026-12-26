# TOOL-296 — Fail the release when HEAD carries a different tag

**Work card protocol: 8**

## Goal

A CI job requesting `1.0.9` on a commit tagged `1.0.3` must stop before it publishes artifacts for a version Tagger never created. Give [#428](https://github.com/robertfmurdock/ze-great-tools/issues/428) callers a way to fail on that conflict while still allowing ordinary policy skips. Without the opt-in, `warningsAsErrors` makes both fatal together.

## Flow

1. On `main` with only `1.0.3` on HEAD, run `tagger tag --version 1.0.9 --release-branch main --push-scope requested --format=json --warnings-as-errors=false`. By default the [CLI](../../command-line-tools/tagger-cli/src/commonMain/kotlin/com/zegreatrob/tools/tagger/cli/Tag.kt) prints `TAG_ERROR` and exits 0. A shell running with `set -e` continues.
2. With `--fail-on-tag-conflict=true`, [Tagger core](../../tools/tagger-core/src/commonMain/kotlin/com/zegreatrob/tools/tagger/core/Tag.kt) identifies the conflict before preview, creation or push. The CLI names both versions, reports `TAG_ERROR` and exits 1. The same job now stops. The Gradle `tag` task fails for the same reason.
3. A job that also runs on feature branches can distinguish a harmless skip from work completed. It checks for `success` before publishing. Exit 0 alone permits a skip.

## Constraints and acceptance evidence

Behavior for opted-in release callers running `tagger tag` without a dry run

| Starting condition | JSON status | Exit | Git result |
| --- | --- | --- | --- |
| Eligible commit, new version | `success` | 0 | Create and push the requested tag |
| Requested tag already on this commit | `success` | 0 | Leave it in place and skip push |
| Different tag on HEAD, requested tag absent | `error` | 1 | Neither create nor push |
| Wrong branch alone, warnings allowed | `skipped` with reason | 0 | Neither create nor push |
| Same skip with strict warnings | `error` | 1 | Neither create nor push |
| Creation or push fails | `error` | 1 | Report the failed operation |

- A conflict fails with either warning setting. Preserve the conflict when another skip reason also applies. Use the core outcome in text, JSON and Gradle so adapters never infer policy from message text.
- Keep the [shipped warning contract](../context/TOOL_DESIGN.md) for unchanged callers. Use one compatible opt-in across adapters. Close on current-major evidence. [TOOL-156](../work/TOOL-156-january-major-removals.md) owns any approved default switch.
- Reuse existing Git coverage for creation, push failure and retries. For the conflict, verify the requested ref stays absent locally and at the receiver on a real tagging attempt. A preview cannot prove this. A successful local retry still says nothing about remote presence.

## Defect escape

[TOOL-61](../work_completed/TOOL-61-fix-tagger-operation-failure-exit-code.md) preserved both the warning exit policy and the JSON envelope when it fixed Git failures. The conflict reaches the warning handler before Git attempts creation. No passing run establishing agreement between the two signals is known.


## Execution log

- 2026-12-25 — The reporter observed the mismatch on npm 5.25.2. Source inspection confirms the warning path precedes the dry-run decision. The proposed policy distinguishes conflicts from skips without requiring every release job to parse diagnostic text.
- 2026-12-25 — In the prior passing 37-case JVM [TagCommandTest](../../command-line-tools/tagger-cli/src/commonTest/kotlin/com/zegreatrob/tools/tagger/cli/TagCommandTest.kt) report, `dryRunReportsSkippedPushWhenTagAlreadyExistsLocally` requested the existing tag and `withFormatJsonPushFailureReturnsTagError` reached Git. Neither had a conflicting HEAD. No matching prior passing case was found. The new control uses the fixture's master as the eligible branch, requests 1.0.9 on a single commit tagged 1.0.3 and explicitly permits warnings. The JSON error and tag assertions passed, then expecting exit 1 failed with actual 0. Retained the observed 0 for unchanged callers. This dry run establishes no remote guarantee.
- The opt-in needs coordinated delivery. `buildValidationErrors` currently keys a map by Boolean, so a later true wrong-branch condition replaces the true conflict. Decide the opted-in conflict from tag state before combining warnings. Today's Action publishes `skipped` for exit-zero `TAG_ERROR` but throws on an unrecognized non-success status. An older Action invoking a newer CLI could reject a new `skipped` response if a shared setting activates it. Verify the old wrapper path before exposing the setting through shared configuration. No production policy or default changed.
- **Independent review** — The Checks implementer reviewed the control and confirmed both the fixture's eligible branch and the overlapping-condition risk. The eventual opt-in still needs the example review above.
- 2026-12-25 — The configured dry run still exited 0 before the fix. The real Gradle attempt succeeded with a skip. A second failure on Node exposed a retry with two tags on HEAD. The legacy lookup missed the lightweight requested tag. The opt-in now uses GitAdapter.releaseTags to resolve both kinds in one listing. Snapshot versions retain their early skip. No default switch.
- The Action initially returned a skip for a conflict without forwarding the input, then rejected the new skip status. Its true-only Boolean helper also dropped explicit false. The packaged tests exposed each failure. Forwarding the option only when supplied supports older pinned CLIs on unchanged calls.

## Outcome

The [CLI example](../../command-line-tools/tagger-cli/README.md#stop-publication-on-a-conflicting-tag), [JSON contract](../../docs/cli-json-schemas.md#tag), [Action migration](../../examples/github-actions-action/README.md) and [Gradle guide](../../tools/tagger-plugin/README.md#release) show how to adopt the release check. Local refs determine conflicts. A matching requested tag wins even beside another tag. A wrong branch alone follows warning policy. Configuration errors and strict configuration warnings can stop a command before tag validation.

**Independent review** — The settings implementer independently traced the Bash example, CLI, core, Action and tests. A conflicting tag stops the assignment under `set -e`. On a wrong branch the status guard bypasses publishing. The same guard rejects the legacy exit-zero error. Review clarified inherited strict warnings, local tag visibility, snapshots and matching-tag precedence in help and guides. The coordinator reviewed adapter wiring, settings, assertions and those refinements. The example was traced, not run against a live publisher. IDEA formatting and grammar tools were unavailable. Markdown reviewed manually.

## Component map and test walkthrough

1. [LocalTaggerActionTest](../../command-line-tools/tagger-cli/src/jvmTest/kotlin/com/zegreatrob/tools/tagger/cli/TaggerActionTest.kt) runs the [Action](../../action.yml) against the local CLI package. `conflictOptInFailsWithoutPublishingOutputsForADifferentTagOnHead` observes exit 1 and empty outputs. `conflictOptInFromSettingsReportsWrongBranchAsSkipped` checks the reason and outputs. `explicitFalseOverridesConflictOptInFromSettings` checks legacy skip handling. The three processes took about 2.8 s together in isolation. Each crosses the YAML, shell argument and response boundaries.
2. In TagCommandTest, `configuredTagConflictFailsEvenInDryRunWhenWarningsAreAllowed` and `dryRunWithAnotherTagOnHeadReportsJsonErrorAndExitsZeroWhenWarningsAreAllowed` compare the same invocation with and without the shared setting. `strictWrongBranchCannotHideAnOptedInTagConflict` checks the specific error. The two wrong-branch-only cases distinguish a reason from a strict error. [ConventionFilesTest](../../tools/tagger-json/src/commonTest/kotlin/com/zegreatrob/tools/tagger/json/ConventionFilesTest.kt) checks explicit false overriding shared true in `explicitFalseOverridesSharedTagConflictFailure`.
3. The [Gradle extension](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/tagger/TaggerExtension.kt) supplies [TagVersion](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/tagger/TagVersion.kt) via [TaggerPlugin](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/TaggerPlugin.kt). [TagTestSpec](../../tools-tests/tagger-test/src/commonMain/kotlin/com/zegreatrob/tools/tagger/TagTestSpec.kt) runs `failOnTagConflictRejectsAnotherTagOnHeadEvenWhenWarningsAreAllowed` through the DSL and file (0.48 and 0.46 s) and CLI flags and file on JVM and Node. A real attempt must fail with both names and leave only 1.0.3 locally and at a bare receiver.
4. Core returns failure before branch skips and before preview or writes. The CLI renders warnings as `skipped` only for opted-in callers allowing warnings. `conflictCheckAcceptsRequestedLightweightTagAlongsideAnotherTag` covers idempotency. `dryRunAndRequestedPushWithConflictCheckingExcludeOtherTagsAtConfiguredDestination` verifies preview immutability and exact receiver refs after success. `withFormatJsonPushFailureReturnsTagError` still covers Git failure independently.
