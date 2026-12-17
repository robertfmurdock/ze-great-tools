# TOOL-119 — Confirm GitHub release status after a Tagger publish error

**Work card protocol: 5**

## Goal

Let a Gradle release finish successfully when GitHub publishes the draft but reports an error to Tagger. Preserve the failure whenever publication cannot be confirmed.

## Flow

1. A build owner runs `./gradlew release` with draft publication enabled. After asset upload, [Tagger](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/TaggerPlugin.kt) runs `githubReleasePublish`.
2. Keep the existing check that skips an already published release. For a draft, run `gh release edit <version> --draft=false` once. Today a nonzero exit fails the task immediately.
3. On that error, query the same release once with `gh release view <version> --json isDraft --jq .isDraft`. Succeed only if the query succeeds and explicitly returns `false`. Log that GitHub confirmed publication after the error. Otherwise retain the original edit failure and diagnostic.

## Constraints and acceptance evidence

- Exercise the real Gradle task with a local fake `gh`. Record the ordered calls and target version. A draft followed by a failed edit and confirmed publication must succeed with exactly one edit.
- A release still in draft or a failed status lookup must leave the task failed. Empty or unexpected output cannot establish publication.
- Preserve the already-published skip and ordinary successful edit paths. Neither needs a follow-up lookup. Leave asset upload, other publication channels and workflow retries unchanged.
- Run `./gradlew :tools-tests:tagger-plugin-test:functionalTest -q --console=plain` and the root check. No live publication is required.

## Defect escape

[AdditionalTasksFunctionalTest](../../tools-tests/tagger-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/tagger/AdditionalTasksFunctionalTest.kt) verifies the generated draft setting and edit arguments. Its fake always reports a draft and the edit succeeds. Extend that fixture to reproduce a failed edit followed by a published release, asserting the task outcome and call history.

## Plan

1. Reproduce the false failure in TestKit, implement the follow-up read in Tagger's publish script, and verify both confirmed and unconfirmed outcomes in one slice.

## Execution log

- 2026-12-17 — The [Build job at 44050e1d](https://github.com/robertfmurdock/ze-great-tools/actions/runs/50093531754/job/154445833060) failed in `githubReleasePublish` with HTTP 500 for release 486636811. GitHub recorded [5.7.0](https://github.com/robertfmurdock/ze-great-tools/releases/tag/5.7.0) as published at 15:58:30 UTC, two seconds before the logged failure. A later read confirmed an immutable release with 11 uploaded assets and the tag pointing to that commit. The incident leaves immediate read visibility unverified.
