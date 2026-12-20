# TOOL-173 — Identify the Gradle check left open by a rejected update

**Work card protocol: 6**

## Goal

Proposed by [TOOL-161](../work_completed/TOOL-161-assess-github-checks.md). RoB decides whether the run ID belongs in the job warning. Let a maintainer distinguish a stale check from other Gradle runs on the same commit. Keep reporting advisory and leave cleanup with the owning app.

## Flow

After creation, [Reporter](../../tools/github-checks-plugin/src/main/kotlin/com/zegreatrob/tools/checks/Reporter.kt) knows the returned numeric ID. If a live or final PATCH is rejected, identify that run in the existing warning before discarding the ID. Keep status-specific advice. A rejected POST has no known ID. In the [guide](../../tools/github-checks-plugin/README.md), show how to match the ID to the target commit and finished invocation, check for abandonment and complete only that run. A rerun creates another ID.

## Constraints and acceptance evidence

- Extend [ChecksTest](../../tools/github-checks-plugin/src/test/kotlin/com/zegreatrob/tools/checks/ChecksTest.kt) on loopback. Accept creation, reject a live PATCH with 429 and a secret-bearing body. Require the returned ID and rate advice in Gradle output, no token or response text, no further requests and successful Gradle exit. Repeat with another ID on cache reuse and ensure the warning selects only its own run.
- Reject a failing build's final PATCH. Require its ID and the original build failure. Keep the rejected-create case free of invented IDs and preserve successful payloads. No automatic retries or closure.
- Current-major diagnostic addition only. No DSL, environment, payload or caller migration. No removal for [TOOL-156](TOOL-156-january-major-removals.md).

## Plan

1. Demonstrate the missing ID following successful creation, carry it into the rejection warning and document recovery together. Run plugin tests and repository checks.
