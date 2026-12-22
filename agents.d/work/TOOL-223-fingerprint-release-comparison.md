# TOOL-223 — Compare release fingerprints through one Gradle entry point

**Work card protocol: 7**

## Goal

Let a build using [Fingerprint](../../tools/fingerprint-plugin/README.md) compare the checkout with a trusted saved baseline or an exact GitHub release and explain a non-match in one Gradle invocation. Implement an opt-in entry point in the existing plugin. Preserve existing tasks, output formats and digest defaults. A digest-and-log consumer needs neither Tagger nor a Maven producer.

## Flow

1. The caller resolves the previous version before configuration, selects matching targets and initializes any snapshot override to false. With no known tag it skips comparison and handles first-release or unknown history itself.
2. Request one public task. Proposed calls are `./gradlew -Pversion=1.2.3 compareRelease --directory=/absolute/saved --reports=log` and `./gradlew -Pversion=1.2.3 compareRelease --github --reports=all --export-match`. In local mode read the saved directory without modifying it. In GitHub mode use the configured version as the exact tag, authenticated gh in the checkout and fresh staging. Allow a caller-supplied fresh directory for Tools planning.
3. Use the configured aggregate outputs and selected Maven producer. Check the digest first. Report match, difference or unavailable. On difference or unavailable, request the log and, for all reports, both inventories independently. Reuse the existing comparisons and explain missing or incompatible inputs per file.
4. Only an explicit export request and verified equality can append `FINGERPRINT_MATCHES_PREVIOUS=true` to `GITHUB_ENV`. The caller owns tolerant comparison, required version calculation, candidate regeneration and upload. Leave a successfully staged Maven baseline available to [Tools preview](../../build.gradle.kts#L176-L192).

## Constraints and acceptance evidence

- Start with [TOOL-221's failure evidence](../selective-publication-ideas.md#comparison-execution). Its two explicit task names and temporary helper are experimental. Demonstrate one public task with a real failed producer and matching stale outputs present. Preserve the Gradle failure, retrieve independent siblings at a known tag and suppress stale explanations and true export. Distinguish execution failures from failures before the graph runs. No nested Gradle launches.
- Exercise the [worked cases and transfer rules](../selective-publication-ideas.md#worked-consumer-flow) with saved files and simulated gh. Observe requests, staged bytes, diagnostics, task outcome and exported values. A match requests no reports. Reject malformed digests, interrupted transfers and stale files. Bound retries per name, keep completed siblings, sanitize failures and keep credentials out of arguments, task inputs, caches and results. Repeat remote reads on a second invocation.
- Show the [sample resource and POM edits](../selective-publication-ideas.md#start-with-a-saved-digest) through the new entry point. Check log-only use without Maven and four-file use with a relocated output and an included-build Maven provider. Explain that equality covers selected inputs only. Keep the [coverage audit](../../tools/fingerprint-plugin/README.md#audit-maven-publication-coverage) independent.
- Document supported commands, failure and exit behavior, staging lifetime and caller responsibilities. Rehearse the [consumer patches](../selective-publication-ideas.md#consumer-patches) in disposable copies. Compare retained, added and deleted lines including helpers at equivalent behavior against the [trial counts](../selective-publication-ideas.md#what-the-customer-maintains). Verify Tools can read the staged inventory and still retry publication versions. Preserve Jsmints' separate best-effort upload.
- Scope ends at the version decision. No live releases, real credentials, client migrations or distribution changes. [TOOL-220](TOOL-220-fingerprint-pipeline-coverage.md) investigates coverage feedback and [TOOL-222](TOOL-222-fingerprint-release-assets-trial.md) investigates attachment independently.

## Plan

1. Establish the task graph with a failed-producer rehearsal first. Deliver local saved-file comparison and explanations through one public task, with documented outcomes and focused functional coverage.
2. Add opt-in GitHub retrieval and match export through the same entry point. Verify deferred requests, failure isolation and the two consumer handoffs. Document the measured patches and any remaining limits.

## Execution log

- [TOOL-221](../work_completed/TOOL-221-fingerprint-release-consumer-trial.md) found that local comparison helpers increased customer code. The maintainer requested follow-up cards after reviewing the shared comparison proposal. Task spelling and internal graph remain design choices.
