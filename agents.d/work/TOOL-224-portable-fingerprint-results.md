# TOOL-224 — Investigate portable Fingerprint comparison results

**Work card protocol: 7**

## Goal

How can a Gradle build or external pipeline distinguish match, difference and unavailable without parsing console text or depending on GitHub Actions? Add worked examples, tradeoffs and a recommendation to the [release design notes](../selective-publication-ideas.md#single-task-rehearsal). The maintainer decides whether to adopt a public contract and what form it should take.

## Flow

1. A caller resolves a trusted baseline and runs [`compareRelease --directory=/absolute/saved`](../../tools/fingerprint-plugin/README.md#compare-a-release) at the same version and targets. Today all three comparison outcomes can exit successfully. Only an opted-in match appends true to `GITHUB_ENV`.
2. Trace the [digest decision](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/ReleaseComparison.kt) through the report finalizer. Rehearse exposing that same decision to a downstream Gradle task and to a separate process after Gradle exits.
3. Each consumer starts with a false override and can enable it only for a verified match from this invocation. Show how it distinguishes a reported unavailable outcome from a build that never produced a result. The caller owns version and release policy.

## Constraints and acceptance evidence

- Start with the current interface as a control. Compare a small machine-readable file with a Gradle-native handoff, including whether one mechanism can serve both consumers. Measure caller wiring, extra invocations, ordering constraints and the compatibility cost of each proposed contract. Consider retaining the current interface.
- Use a disposable local consumer with no gh, GitHub variables, Tagger or Maven plugin. Show the values each consumer actually reads for equality, a valid difference and a missing or malformed digest. A missing optional report must leave the digest decision intact.
- Repeat after a match with stale result bytes present. Exercise a failed producer with `--continue` and a configuration failure before task execution. Preserve Gradle failures and demonstrate how a caller avoids accepting yesterday's match even when no cleanup task can run. Identify which guarantees require caller cooperation.
- Preserve existing console output, exit behavior, deferred retrieval and opt-in export. Check agreement with the Actions flag using a scratch environment file. Keep credentials and raw transport errors out of results. No live services, client migrations or permanent prototype.

## Plan

1. Trace task completion and result availability in [TOOL-223](../work_completed/TOOL-223-fingerprint-release-comparison.md), then demonstrate the control with a saved baseline.
2. Rehearse the smallest viable alternatives against both callers and the failure cases. Document what each caller must do, any unverified guarantees and the recommendation.

## Execution log

- Local comparison already worked without gh in the post-TOOL-223 rehearsal. The remaining question is how automation can consume all three outcomes independently of the human-readable log.
