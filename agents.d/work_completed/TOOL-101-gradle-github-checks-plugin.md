# TOOL-101 — Publish live Gradle activity through GitHub Checks

**Work card protocol: 5**

## Goal

Deliver a standalone Gradle plugin that gives GitHub observers the names of tasks running right now and a final outcome for each Gradle invocation. Support GitHub Actions detection and explicit configuration outside Actions, using native GitHub Checks semantics without coupling to a dashboard. Preserve build behavior, configuration cache compatibility, parallel execution, and multi-project and composite builds. Public release is separate work in [TOOL-102](../work/TOOL-102-publish-gradle-github-checks-plugin.md).

## Flow

1. A build owner applies the plugin and supplies credentials and any overrides; in GitHub Actions the plugin detects the repository and commit from the environment. Explicit configuration supports other environments.
2. Supported Gradle lifecycle and event sources feed build activity to an aggregator. The check leads with active task paths and removes them as they finish. Recent completions and elapsed time provide context. The main build reports task processing from its late eligibility predicate to asynchronous completion. Included builds contribute completions only.
3. A throttled GitHub client creates and updates an independently owned check run for this invocation. Concurrent invocations on the same commit retain separate identities. Reporting errors are visible to the build owner but do not fail an otherwise successful build by default.
4. On normal completion the plugin publishes the actual outcome and a useful execution summary. Interrupted or abruptly terminated processes may not get a final callback; the design provides feasible mitigation and documents remaining limitations.
5. A consumer applies the locally built plugin and sees the check on the intended commit. The root project applies the [local plugin](../../tools/github-checks-plugin/README.md) once. Public installation is covered by TOOL-102.

## Constraints and acceptance evidence

- During a long first task, observe its path on the check before any task finishes. During overlapping tasks see both paths, then only the remaining one when its peer finishes. Keep finished tasks out of the active list, including on failure and cache reuse. Verify skipped, no-action and up-to-date tasks retain their behavior. Require a hosted observation of a running task before closing.

- Investigate supported Gradle APIs before choosing the plugin type or promising individual events. Establish what can be observed during configuration, dependency resolution, task starts and completions, and build completion with configuration cache enabled, including cache reuse, parallelism, multi-project and composite builds. Document unsupported or approximate observations and omit misleading percentages or totals. Use representative executable probes where documentation alone does not establish behavior.
- Establish GitHub Checks authentication, token permissions, check ownership and identity, lifecycle and conclusion semantics, API limits, and behavior on rate limiting. Determine which Actions events and credentials can create checks; document unsupported contexts and explicit outside-Actions configuration. Never log credentials or include sensitive build data by default.
- Exercise creation, bounded periodic updates, and final success and failure summaries against a controlled API endpoint. Verify current and recent task information and outcomes where supported, aggregation and throttling, concurrent invocation isolation, actionable diagnostics, and that reporting failures do not change a successful build's outcome by default. Keep collection, aggregation, and communication independently testable; bound reporting work so slow or unavailable network calls do not materially delay a build.
- Use realistic Gradle integration tests to establish configuration cache reuse, parallel task activity, multi-project and composite behavior, failed builds, and reporting failures. Assertions must establish observable behavior and detect the intended regression; follow repository testing guidance and invoke `testmints` when writing or reviewing tests.
- Specify interruption and cancellation behavior, including when finalization cannot run, and test feasible mitigation. Do not claim abrupt termination is always recoverable.
- Document application, supported Gradle and GitHub contexts, permissions, overrides, reported data, limitations, and failure behavior for consumers. Verify documentation links and apply the repository's human-facing documentation checks.
- Verify a consumer can apply the locally built plugin. A local endpoint does not establish hosted GitHub behavior: an operator with suitable repository credentials must exercise an Actions run, concurrent invocations and a failure on GitHub to establish real authentication and check lifecycle behavior; arrange access during planning. Keep the plugin unpublished while its public surface is evaluated.

## Outcome

The root plugin reports active tasks and elapsed seconds in the main build and its subprojects. Included builds contribute completions only. The maintainer accepted this scope after reviewing the hosted snapshots. The plugin remains unpublished pending TOOL-102.

## Execution log

- Card created to investigate and deliver the requested plugin; implementation and API capabilities remain to be established.
- The maintainer requested that initial publication follow evaluation and satisfaction with the plugin's public surface.
- The maintainer separated publication into TOOL-102.
- Gradle 9.9.4 exposes only onTaskCompletion through BuildEventsListenerRegistry. The Tooling API can deliver starts to an external launcher. A plugin cannot subscribe to those starts here, and adding task actions would change the build. Configuration callbacks can be skipped on reuse. A shared service receives asynchronous completions, including included-build paths, and FlowScope.always supplies BuildWorkResult separately.
- Implemented the unpublished JVM project plugin in tools/github-checks-plugin. A serial worker sends at most six periodic writes per minute plus create and final calls. GitHub documents 1,000 requests/hour/repository for standard Actions tokens, generally 500 content writes/hour shared with other activity, and 1,000 same-name checks per suite before older runs are pruned. HTTP rejection stops reporting without retry. A fresh external ID and the returned check ID isolate each invocation.
- TestKit exercises the local HTTP contract, cache reuse, parallel composite activity, explicit failure, cancellation cause, rate limiting and timeout. A synthetic BuildCancelledException verifies the mapping only. A killed process cannot guarantee a callback. IDEA formatted and inspected the consumer guide.
- The maintainer authorized one branch push for a two-job hosted probe. Keep its workflow and consumer off main.

- [Hosted probe](https://github.com/robertfmurdock/ze-great-tools/actions/runs/50087090760) on 7a025a7f used the same plugin as ebc1c711 with a branch-only consumer and workflow. The local consumer ran passProbe successfully. The worktree check needed origin/main as Tagger's comparison branch for that command.
- The hosted one-task snapshot exposed plural wording missed by the five-task assertion. Extended the cache-reuse case to require singular wording, reproduced the failure and fixed Activity.summary locally. No second push. The maintainer approved closeout on hosted success.

- Reopened after reviewing the hosted result with the maintainer. During a minute of work the only visible task was :prepare, which had already finished. The previous test proved update timing but explicitly expected the long task to be absent. Current work is the primary requirement.
- A disposable Gradle 9.9.4 probe with two parallel subprojects observed both tasks via an always-true onlyIf predicate before their actions on cache store and reuse. It also observed skipped and empty tasks. This is an eligibility check, insufficient alone to prove action execution. No production change.

- The late predicate runs after ordinary skip conditions on scheduled tasks with actions. Paired with completion events it observes processing, including up-to-date and cache checks, without changing actions or requiring a Tooling API launcher. TaskStartEvent would require changing how builds are invoked. The root graph cannot install predicates in other builds.
- TestKit observed two live snapshots during overlapping task actions and after the first finished. A separate cache-reuse test observes the first task with zero completions. The first fixture allowed independent tasks to finish early, so mustRunAfter now enforces the intended order. Removing the first task signal made the assertion fail.

- The maintainer authorized the tool-101-live-tasks branch. The [hosted consumer](https://github.com/robertfmurdock/ze-great-tools/actions/runs/50090676344) on 4fcfeb05 used the plugin from a470bc57 and the same parallel Gradle command as the local run. Both succeeded. The maintainer approved closeout after the final check.

## Component map and test walkthrough

Reviewed the initial change in ebc1c711 and the current-task update in a470bc57 with Testmints, Gradle best practices and the code style and documentation guidance. The [module](../../tools/github-checks-plugin/build.gradle.kts) uses the JVM and lint conventions plus java-gradle-plugin, with no publication plugin. The [consumer guide](../../tools/github-checks-plugin/README.md) passed IDEA formatting and inspections. All cases below are in [ChecksTest](../../tools/github-checks-plugin/src/test/kotlin/com/zegreatrob/tools/checks/ChecksTest.kt).

1. **Application** — [GitHubChecksPlugin](../../tools/github-checks-plugin/src/main/kotlin/com/zegreatrob/tools/checks/GitHubChecksPlugin.kt) registers the build service directly with the listener registry and passes it and the work result to FinishCheck. `eachInvocationOwnsItsCheckEvenOnCacheReuse` applies the plugin by ID in a fresh consumer, requires actual reuse, checks bearer authentication and SHA, and pairs each creation with a different external ID and its own PATCH route.
2. **Activity** — The plugin installs an always-true onlyIf when the graph is ready. ChecksService passes paths and finish events to [Activity](../../tools/github-checks-plugin/src/main/kotlin/com/zegreatrob/tools/checks/Activity.kt), which counts observations and retains ten sanitized paths and outcomes. `parallelCompositeShowsOnlyTasksStillRunning` checks active membership against action timestamps at both PATCHes, plus recent subproject and included-build outcomes. `firstTaskIsVisibleOnCacheReuseWithoutChangingOtherOutcomes` checks visibility before any finish and the actual skipped, no-action and up-to-date outcomes. The final snapshot includes both long tasks and excludes console output.
3. **Delivery** — [Reporter](../../tools/github-checks-plugin/src/main/kotlin/com/zegreatrob/tools/checks/Reporter.kt) serializes creation, periodic updates and finalization through [ChecksClient](../../tools/github-checks-plugin/src/main/kotlin/com/zegreatrob/tools/checks/ChecksClient.kt). `rateLimitStopsRequestsAndWarnsWithoutLeakingCredentials` observes one rejected POST, a safe 429 diagnostic and a successful build. `slowEndpointTimesOutWithoutFailingTheBuild` observes the timeout warning and successful return before the server releases its response.
4. **Completion** — FinishCheck forwards Gradle's failure to ChecksService. `explicitTargetReceivesFailureWithoutBuildSecrets` verifies the explicit SHA and repository win, the failed task and conclusion appear, and exception text stays local. `cancellationInGradleFailureChainCompletesAsCancelled` exercises a wrapped cancellation through a real task. The cache case covers success.
5. **Consumer** — The push matrix applied the local included build with checks:write and github.token. GitHub returned two in-progress Gradle runs with distinct external IDs, both showing :prepare, overlapping 15:23:24–15:23:53 UTC on 2026-12-17. Run 154424497447 completed with failure and :failProbe failed. Run 154424903536 completed with success and :passProbe executed. The job conclusions agree. The intentional failure makes the workflow red. Hosted evidence covers a trusted push only.

The second [Gradle check](https://github.com/robertfmurdock/ze-great-tools/runs/154437134718) exercised two timed tasks in separate subprojects without a preparation task. GitHub replaces the output on each PATCH. These samples came from the Checks API for the same run ID on 2026-12-17.

| Elapsed | Running now | Finished |
| --- | --- | --- |
| 10s | `:web:bundle` 10s, `:api:integrationTest` 10s | 0 |
| 40s | `:api:integrationTest` 40s | 1, `:web:bundle` executed |
| 80s | Section absent | 2, both executed, success |

The final review retained the existing command, serial worker and completion stream. The active map uses full task paths for removal and sanitizes only for display. Final summaries omit active rows even if a completion event arrives late. No launcher, additional dependencies or release wiring were needed.
