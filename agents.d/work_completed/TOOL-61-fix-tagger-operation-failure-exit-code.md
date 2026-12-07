# TOOL-61 — Fix Tagger Operation Failure Exit Code

## Goal
Ensure `tagger tag` and the Gradle `tag` task fail whenever annotated-tag creation or pushing fails, independently of warning strictness.

## Constraints
- Preserve policy-warning behavior: warnings exit successfully by default and fail only when `warningsAsErrors` is enabled
- Preserve current CLI text and JSON output contracts, including the `TAG_ERROR` code
- Represent expected Git operation failures explicitly as `TagResult.Failure`; unexpected programming failures continue to propagate
- Keep CLI and Gradle plugin behavior aligned through the shared tag specification
- Preserve the existing same-commit idempotency shortcut; remote reconciliation after a prior partial failure is out of scope
- Scope changes to tagger core, its CLI/plugin adapters, shared tests, and directly affected documentation
- Semver intent: `[patch]` - correct false-success behavior without changing supported stdout schemas
- Related issue: https://github.com/robertfmurdock/ze-great-tools/issues/353

## Checklist
- [x] Review this work card for compliance with template and update to conform
- [x] If this card plans subagent delegation, ask user to explicitly authorize subagents for this card and record the response in Implementation Notes
- [x] Add shared failing coverage for tag creation without a configured committer identity when `warningsAsErrors=false`
  - Verify both CLI and Gradle plugin report failure and no tag is created
  - Agent cycle: write one test -> verify expected failure -> implement minimum result-model behavior -> refactor-light -> verify pushable
  - Update plan if guidelines reveal new constraints
- [x] Add `TagResult.Failure` and distinguish policy warnings from Git operation failures
  - Catch `ProcessError` across both annotated-tag creation and tag pushing
  - Return `Failure(error.toUserMessage())` for expected subprocess failures
  - Return `Success` only after both operations complete
  - Allow unexpected exceptions to propagate
  - Agent cycle: test -> implement -> refactor-light -> verify pushable
  - Update plan if guidelines reveal new constraints
- [x] Make CLI and Gradle execution boundaries fail unconditionally for `TagResult.Failure`
  - CLI text output remains actionable and exits nonzero
  - CLI JSON output remains `status: "error"` with `code: "TAG_ERROR"` and exits nonzero
  - Gradle task throws `GradleException` with the failure message
  - `TagResult.Warning` remains controlled only by `warningsAsErrors`
  - Agent cycle: write one test -> verify expected failure -> implement -> refactor-light -> verify pushable
  - Update plan if guidelines reveal new constraints
- [x] Add regression coverage for push failure and output contracts
  - Prove a rejected or unavailable push fails with `warningsAsErrors=false` across CLI and Gradle plugin
  - Add CLI-specific JSON coverage for the stable error payload and nonzero status
  - Retain coverage for non-strict and strict policy warnings, successful tagging, and idempotent tagging
  - Agent cycle: write one test at a time -> verify expected failure -> implement if needed -> refactor-light -> verify pushable
  - Update plan if guidelines reveal new constraints
- [x] Clarify user-facing documentation that operational failures always fail while strict mode controls warnings
  - Preserve existing examples and JSON schema
  - Verify links, grammar, and formatting according to `DOCUMENTATION.md`
  - Agent cycle: verify current behavior coverage -> update documentation -> verify pushable
- [x] Final refactor pass via authorized subagent (MANDATORY - see REFACTOR_AGENT.md)
- [x] Review all changes against applicable playbooks and run full validation
- [x] Move this file to `agents.d/work_completed/`

## Current State
- **Commit SHA**: fc4945e0
- **Uncommitted work**: Work card completion and move only
- **Blockers**: IDEA grammar and reformat integrations unavailable; documented validation could not be run
- **Status**: Complete; all available validation passes and no actionable audit findings remain
- **Date**: 2026-08-18

## Implementation Notes
_(newest first)_

### 2026-08-18: Final re-audit and validation
The authorized subagent re-audited all nine modified files across `99e9c83a..fc4945e0`. It confirmed the production function-length and test-fixture duplication findings were resolved, accepted the documented TestMints scenario-length exception, and reported zero critical, major, minor, or otherwise actionable issues. The complete `./gradlew check -q --console=plain` validation passes. The IDEA grammar/reformat tooling blocker remains accurately recorded.

### 2026-08-18: Adversarial refactor findings addressed
The authorized subagent reviewed all nine files across `99e9c83a..30f00c0a` and found no functional defects. It identified oversized production execution-boundary functions and duplicated new failure fixtures. Extracted focused CLI rendering, Gradle result handling, and core validation helpers, and consolidated identityless/unavailable-remote fixtures. The TestMints scenario functions remain structurally longer than ten lines because each intentionally presents one complete setup/exercise/verify behavior; their reusable fixture mechanics are now extracted. `./gradlew formatKotlin check -q --console=plain` passes after the refactor.

### 2026-08-18: Strict-mode documentation slice
Clarified the CLI and Gradle plugin READMEs that `warningsAsErrors` governs policy warnings while annotated-tag creation and push failures always fail. Verified all five concrete external links returned HTTP 200, all four relative links exist, and the strict-mode anchor resolves. The required IDEA grammar and reformat integrations are unavailable in this environment, so those checks remain an explicit tooling blocker rather than being reported as passed. No new behavior was introduced by this documentation-only slice; the preceding shared and CLI-specific tests cover the documented behavior.

### 2026-08-18: Push-failure regression slice
Added a shared non-strict push-failure scenario using a formerly valid remote changed to an unavailable path. CLI and Gradle adapters fail with an actionable `git push --tags` message while retaining the local tag and leaving the remote untagged. Added CLI JSON coverage for exit status 1, `status: "error"`, `code: "TAG_ERROR"`, and the Git failure message. These regression tests were green immediately because the preceding typed-failure slice covered both Git operations.

### 2026-08-18: Missing-identity failure slice
Added the shared non-strict missing-committer-identity scenario. The red run failed on JVM and JS because each CLI adapter returned `TestResult.Success`; after adding `TagResult.Failure` and unconditional CLI/Gradle failure handling, the CLI and Gradle plugin module checks passed. Core tagging now catches only `ProcessError`, after tag creation or pushing, and allows unexpected exceptions to propagate.

### 2026-08-18: Plan captured
Issue #353 reports that `git tag` exits 128 when committer identity is unavailable, but Tagger converts the subprocess failure to `TagResult.Warning`. The CLI then applies `warningsAsErrors=false` and exits 0 even though no tag exists.

The agreed result semantics are:
- `TagResult.Success`: the requested tag operation completed
- `TagResult.Warning`: tagging was intentionally skipped because of a policy condition; strictness remains configurable
- `TagResult.Failure`: annotated-tag creation or pushing failed; execution adapters must always fail

`TagResult` is not an externally supported Kotlin API for these systems, so adding a sealed subtype is an acceptable internal change. The core will translate known `ProcessError` instances into typed failures and will not convert unexpected programming errors into domain results.

The existing same-commit early success remains unchanged for this issue. Whether retries should reconcile a local tag missing from the remote is a separate behavior decision and should not expand this patch without new evidence.

### 2026-08-18: Subagent authorization
The user explicitly authorized the repository-required subagent for the final refactor review in this thread.

## Validation
- [x] Focused shared test demonstrates the original false-success behavior before implementation
- [x] `./gradlew :command-line-tools:tagger-cli:check -q --console=plain`
- [x] `./gradlew :tools-tests:tagger-plugin-test:check -q --console=plain`
- [ ] Modified user-facing documentation passes link, grammar, and formatting checks from `DOCUMENTATION.md` (links passed; IDEA grammar/format integrations unavailable)
- [x] `./gradlew check -q --console=plain`
- **Status**: All available checks pass; IDEA grammar/reformat integrations unavailable and explicitly blocked
