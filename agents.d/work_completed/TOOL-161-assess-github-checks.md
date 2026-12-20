# TOOL-161 — Assess GitHub Checks for the January major release

**Work card protocol: 6**

## Goal

A developer waiting for an automated build wants to know whether to keep waiting, intervene or move on.
Give RoB ranked advice for January 2027. Keeping current behavior is a valid finding.

## Outcome and uncertainties

Advice for RoB, pending his decision. Keep live qualified paths and the independent Gradle verdict. No January removal or deprecation. The biggest unknown is whether people act on a long-running path. We have one hosted visibility gap and a reproducible distinction between two builds, no usage study, outside consumer inventory or frequency of stale checks. If observers only need a verdict, the job alone wins. If strict isolation becomes essential, revisit that trade with affected consumers. If the host already correlates every job to its check ID, lower the priority of the warning.

| Rank | Immediate user benefit and risk reduced | Complexity removed | Effort and migration |
| --- | --- | --- | --- |
| 1. [Identify rejected updates](../work/TOOL-173-identify-rejected-check-updates.md) | High consequence when recovering. Avoid closing a live sibling after a rejected PATCH. | Removes manual matching when the ID is known. Same reporting machinery. | Small warning change and HTTP scenarios. No caller changes. |
| 2. [Document released coverage](../work/TOOL-174-document-released-check-coverage.md) | Composite owners can select a release without mistaking a missing path for inactivity. | Avoids a local tools checkout for this feature. | Small guide and published consumer check. Optional version bump from 5.8.0. |

Neither gain depends on removal. Deleting traversal would save graph access and foreign task mutation only by dropping supported visibility. No candidate for [TOOL-156](../work/TOOL-156-january-major-removals.md). Any future replacement needs both paths tested and a shipped migration before deprecation.

## Flow and component map

1. **Job** — Apply the [plugin once at root](../../tools/github-checks-plugin/README.md) and run `./gradlew check --configuration-cache`. The [actual workflow](../../.github/workflows/main.yml#L117-L120) gives the trusted verification step GRADLE_CHECKS_TOKEN with checks write permission and runs check plus dashboardTestSummary with caching disabled. Later release steps can still fail. Keep write credentials away from untrusted code.
2. **Target and run** — [ChecksService](../../tools/github-checks-plugin/src/main/kotlin/com/zegreatrob/tools/checks/GitHubChecksPlugin.kt) creates its [client](../../tools/github-checks-plugin/src/main/kotlin/com/zegreatrob/tools/checks/ChecksClient.kt) at execution, including reuse. Missing or blank token disables it. Explicit GRADLE_CHECKS_REPOSITORY and GRADLE_CHECKS_SHA independently override GITHUB_REPOSITORY and GITHUB_SHA under GITHUB_ACTIONS=true. Check the actual SHA, possibly a merge. Invalid owner/name, 40-hex SHA or API warns and disables reporting. Use only trusted HTTPS or dummy loopback. [Reporter](../../tools/github-checks-plugin/src/main/kotlin/com/zegreatrob/tools/checks/Reporter.kt) serializes a bearer-authenticated POST to /repos/owner/name/check-runs (Gradle, random external_id, head_sha, in_progress), then PATCHes only the returned ID.
3. **Activity** — Graph readiness visits dependency-connected graphs once, even without credentials. Action-bearing tasks use an always-true late onlyIf to record build path plus task path. This times processing including cache checks. Asynchronous TaskFinishEvent removes that key and records outcome in [Activity](../../tools/github-checks-plugin/src/main/kotlin/com/zegreatrob/tools/checks/Activity.kt). Every ten seconds after the prior send, output.summary shows up to 40 oldest active paths with age and overflow, count and ten recent outcomes. Names remain potentially sensitive despite sanitizing and clipping at 240 characters.
4. **Verdict** — FinishCheck uses BuildWorkResult even if events lag. Final PATCH clears the running list and sends completed with success, failure or cancelled. Two-second requests and a three-second final wait bound reporting. A missing or stale check cannot override the Gradle step.

## Execution log

Independent first pass, before checking feasibility. Assume switching costs focus and the developer has other work.

- Simplest — promise to interrupt. Leave immediately, receive “Signing needs your approval. Everything else passed” and approve inline. No dashboard.
- Departure board — see “Likely done in 2–4 min. Last movement 8 seconds ago”, then open a step quiet for three minutes against a usual 40 seconds.
- Rehearse the next move — ask what is safe now, preview while two checks still block publishing and catch a mistake.
- Most exciting — make moving on reversible. Start the next change in its own workspace, jump back to fix a failed build without disturbing current work.

### Evidence and test walkthrough · 2026-12-20

- **Job** — [TOOL-118](TOOL-118-dogfood-gradle-github-checks.md) saw one hosted check finish with the step. [TOOL-123](TOOL-123-included-build-task-visibility.md) saw 1,106 finishes at both 299 and 340 seconds with no active path. That establishes ambiguity only. [5.8.0](TOOL-102-publish-gradle-github-checks-plugin.md) covers root and subproject starts and included finishes. Verified Maven Central 5.9.0 applies with Gradle 9.9.4 and configuration cache. Its GitHubChecksPluginKt.class matched checkout byte for byte, and tagged production sources match 4f1c64cd. Connected traversal therefore ships. Disconnected CLI-only builds still supply finishes alone. Live tests here used checkout code.
- **Target and run** — Disposable TestKit root, dummy Actions example/project, SHA of forty a characters, loopback only. A 12-second check without token succeeded silently with zero requests. Reusing the cache with a token created run 1. Its live PATCH showed `:check` at 10s with zero finishes. Rejecting it with 429 and a token-bearing body produced rate advice without the token or ID. No final request, green build. The existing [ChecksTest](../../tools/github-checks-plugin/src/test/kotlin/com/zegreatrob/tools/checks/ChecksTest.kt) rateLimitStopsRequestsAndWarnsWithoutLeakingCredentials rejects POST, so it cannot expose this ambiguity. eachInvocationOwnsItsCheckEvenOnCacheReuse checks distinct external IDs and routes on sequential reuse, without simultaneous job evidence.
- **Activity** — Reran includedWorkSharesOneCheckWithSameNamedRootWorkOnFreshAndReusedGraphs. Testmints review confirmed its name and result agree. The root aggregate runs 22.5s root and 12.5s included work in parallel twice. Independent action timestamps bracket receipt of the first live update inside both and the second inside root alone. Exact sets require `:work` and `:other:work`, then only `:work` with included completion. Dropping foreign starts loses the first set. Keying by local path also risks clearing the survivor. Each graph gets its own POST and three matching PATCHes, ending empty with three finishes and success. Four-request chunks assume timing and fixture ID arithmetic. Reading “one creation and updates to its returned ID” would explain ownership more directly. The timing checks supply independent evidence even if the displayed summary is wrong.
- **Verdict** — Requesting missing161 after plugin registration failed task selection. Run 3 completed with failure and zero finishes. A count-based verdict would miss it. Earlier failure or process death can still prevent reporting. No live GitHub writes or abandoned-run cleanup performed.

### What to do while waiting

If only one Gradle detail fits, show the oldest qualified active path with age. Open that build's log to investigate. A quiet path can still be healthy. During the measured overlap, hiding recent outcomes leaves both paths visible but loses the explanation when one disappears. Removing periodic updates entirely hides both until completion. Keeping only completions cannot distinguish two active tasks from one before either finishes. Root-only hooks show just the survivor even during overlap. These are projections of the captured sequence. No CPU or rate-limit savings measured.

For verdict-only use, omit the plugin and token, follow the job step and open its log on failure. This removes check cleanup and write access for this purpose. The fixture log can reconstruct overlap because tasks print starts and ends. Ordinary quiet tasks need someone to add those signals. [Dashboard](../../tools-plugins/dashboard-test-summary/README.md) aggregates JUnit XML after tests, so neither a still-running task nor a non-test failure follows from its totals. A job-level alert could remove polling if the host knows the recipient and required action. Inline approval needs authorization. Predicting delay needs comparable histories and freshness signals. Safe previews require dependency and permission knowledge. Reversible switching needs workspace isolation and revision routing. None follows from task duration.

Today, when a job ends but Gradle still says in progress, check the job verdict and permission or quota warning. Match repository, SHA, owning app and exact run ID against the finished invocation. Never infer identity from name or newest timestamp. If uncertain, leave it alone. Only the owning app should complete a confirmed abandoned ID. Retrying after fixing the cause creates a new run. With TOOL-173 the warning could say “GitHub Checks stopped (HTTP 429), run 1” and eliminate guessing for known IDs. A lost create response remains ambiguous.

### Closeout review

[TOOL-125](../work/TOOL-125-github-checks-isolation.md) remains separate. Strict isolation rejects foreign graph access. [Explicit participation](TOOL-128-investigate-explicit-github-checks-instrumentation.md) missed included-only work before reporter startup. No evidence that copying Dashboard's per-project setup solves that timing problem or that the design originated from copied precedent.

Common Kotlin could reduce qualified start/finish values and supplied timestamps into bounded snapshots, validate target strings and test overlap, truncation and final clearing. Gradle owns graph access, service lifetime, task outcomes and cancellation extraction. JVM transport owns environment, scheduling, HTTP and timeouts. GitHub owns IDs and permissions. One supported Gradle interface warrants keeping these decisions local until another consumer exists.

Reviewed the assessment from fbb8db10 through both proposals against [TOOL-155](TOOL-155-plan-january-major-release-assessments.md#constraints-and-acceptance-evidence). Release comparison changed the guide advice. No shared recovery card found. Only investigation records changed. Temporary probe removed.
