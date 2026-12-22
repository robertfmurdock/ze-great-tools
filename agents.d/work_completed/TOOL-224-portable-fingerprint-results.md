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

## Outcome

[Portable comparison results](../selective-publication-ideas.md#portable-comparison-results) gives both caller examples and the measured tradeoffs. For both audiences I recommend one optional file with a fresh caller-owned path. Adoption and API shape remain open. [TOOL-225](./TOOL-225-fingerprint-consumer-review.md) can use the findings.

## Execution log

- Local comparison already worked without gh in the post-TOOL-223 rehearsal. The remaining question is how automation can consume all three outcomes independently of the human-readable log.
- 2026-12-21 — At `ad93324c` all control outcomes exited zero. A disposable plugin copy exposed one decision through a build service and a file. Both retained a difference without the optional log and reported unavailable after failed production. Configuration failure left prior matches untouched.

## Component map and evidence walkthrough

1. To automate the version decision without parsing logs, compare the local control in Flow with the [worked callers and observed reads](../selective-publication-ideas.md#portable-comparison-results). The request selects the saved source, preparation supplies current paths and the independent report owns the digest decision. Both probes forwarded that decision after normal reporting. Only an opted-in match changed the scratch Actions flag.
2. The Gradle reader and post-exit shell agreed on all three tokens in one invocation. The native value required a customer writer to cross the process boundary. Running only the reader with stale bytes accepted a match at exit zero. Fresh paths distinguished absence from reported unavailable even when configuration failed before cleanup.
3. Whole-change review checked finalizer ordering, example bindings, failure propagation, links and decision ownership. No maintained build, test or plugin change. Atomic writes, cache reuse and hosted behavior remain unverified.
