# TOOL-296 — Fail the release when HEAD carries a different tag

**Work card protocol: 8**

## Goal

A CI job requesting `1.0.9` on a commit tagged `1.0.3` must stop before it publishes artifacts for a version Tagger never created. Give [#428](https://github.com/robertfmurdock/ze-great-tools/issues/428) callers a way to fail on that conflict while still allowing ordinary policy skips. Today `warningsAsErrors` makes both fatal together.

## Flow

1. On `main` with only `1.0.3` on HEAD, run `tagger tag --version 1.0.9 --release-branch main --push-scope requested --format=json --warnings-as-errors=false`. Today the [CLI](../../command-line-tools/tagger-cli/src/commonMain/kotlin/com/zegreatrob/tools/tagger/cli/Tag.kt) prints `TAG_ERROR` and exits 0. A shell running with `set -e` continues.
2. With the proposed current-major opt-in, [Tagger core](../../tools/tagger-core/src/commonMain/kotlin/com/zegreatrob/tools/tagger/core/Tag.kt) identifies the conflict before preview, creation or push. The CLI names both versions, reports `TAG_ERROR` and exits 1. The same job now stops. The Gradle `tag` task fails for the same reason.
3. A job that also runs on feature branches can distinguish a harmless skip from work completed. It checks for `success` before publishing. Exit 0 alone permits a skip.

## Constraints and acceptance evidence

Proposed behavior for opted-in callers running `tagger tag` without a dry run

| Starting condition | JSON status | Exit | Git result |
| --- | --- | --- | --- |
| Eligible commit, new version | `success` | 0 | Create and push the requested tag |
| Requested tag already on this commit | `success` | 0 | Leave it in place and skip push |
| Different tag on HEAD, requested tag absent | `error` | 1 | Neither create nor push |
| Wrong branch alone, warnings allowed | `skipped` with reason | 0 | Neither create nor push |
| Same skip with strict warnings | `error` | 1 | Neither create nor push |
| Creation or push fails | `error` | 1 | Report the failed operation |

- A conflict fails with either warning setting. Preserve the conflict when another skip reason also applies. Use the core outcome in text, JSON and Gradle so adapters never infer policy from message text.
- Keep the [shipped warning contract](../context/TOOL_DESIGN.md) for unchanged callers. Use one compatible opt-in across adapters. Close on current-major evidence. [TOOL-156](TOOL-156-january-major-removals.md) owns any approved default switch.
- Reuse existing Git coverage for creation, push failure and retries. For the conflict, verify the requested ref stays absent locally and at the receiver on a real tagging attempt. A preview cannot prove this. A successful local retry still says nothing about remote presence.

## Defect escape

[TOOL-61](../work_completed/TOOL-61-fix-tagger-operation-failure-exit-code.md) preserved both the warning exit policy and the JSON envelope when it fixed Git failures. The conflict reaches the warning handler before Git attempts creation. No passing run establishing agreement between the two signals is known. Check the last comparable run when extending the CLI scenario and record what it observed.

## Plan

1. Keep the unchanged invocation as a compatibility control. Add a separate opted-in example expecting exit 1 with both versions. Verify the combined wrong-branch and conflict case before changing core. Include the [Action](../../action.yml) and shared configuration in adapter coverage.
2. Ship the opt-in and outcomes above together. Exercise the shared policy through the Tagger specs and check JSON and exit together at the CLI boundary. Reuse the conflict fixture for the ref check. Update the [CLI guide](../../command-line-tools/tagger-cli/README.md), [JSON contract](../../docs/cli-json-schemas.md) and [Gradle guide](../../tools/tagger-plugin/README.md) with the exact migration and a CI example that only publishes on success. Carry that example to TOOL-156.
3. Have an independent reviewer follow the example with a conflicting tag and a wrong branch. Verify which step stops the job in each case and that an unchanged caller keeps the shipped behavior.

## Execution log

- 2026-12-25 — The reporter observed the mismatch on npm 5.25.2. Source inspection confirms the warning path precedes the dry-run decision. The proposed policy distinguishes conflicts from skips without requiring every release job to parse diagnostic text.
- 2026-12-25 — In the prior passing 37-case JVM [TagCommandTest](../../command-line-tools/tagger-cli/src/commonTest/kotlin/com/zegreatrob/tools/tagger/cli/TagCommandTest.kt) report, `dryRunReportsSkippedPushWhenTagAlreadyExistsLocally` requested the existing tag and `withFormatJsonPushFailureReturnsTagError` reached Git. Neither had a conflicting HEAD. No matching prior passing case was found. The new control uses the fixture's master as the eligible branch, requests 1.0.9 on a single commit tagged 1.0.3 and explicitly permits warnings. The JSON error and tag assertions passed, then expecting exit 1 failed with actual 0. Retained the observed 0 for unchanged callers. This dry run establishes no remote guarantee.
- The opt-in needs coordinated delivery. `buildValidationErrors` currently keys a map by Boolean, so a later true wrong-branch condition replaces the true conflict. Decide the opted-in conflict from tag state before combining warnings. Today's Action publishes `skipped` for exit-zero `TAG_ERROR` but throws on an unrecognized non-success status. An older Action invoking a newer CLI could reject a new `skipped` response if a shared setting activates it. Verify the old wrapper path before exposing the setting through shared configuration. No production policy or default changed.
- **Independent review** — The Checks implementer reviewed the control and confirmed both the fixture's eligible branch and the overlapping-condition risk. The eventual opt-in still needs the example review above.
