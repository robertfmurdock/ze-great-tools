# TOOL-101 — Publish live Gradle activity through GitHub Checks

**Work card protocol: 5**

## Goal

Deliver a standalone Gradle plugin that gives GitHub observers useful live activity and a final outcome for each Gradle invocation. Support GitHub Actions detection and explicit configuration outside Actions, using native GitHub Checks semantics without coupling to a dashboard. Preserve build behavior, configuration cache compatibility, parallel execution, and multi-project and composite builds. Public release is separate work in [TOOL-102](TOOL-102-publish-gradle-github-checks-plugin.md).

## Flow

1. A build owner applies the plugin and supplies credentials and any overrides; in GitHub Actions the plugin detects the repository and commit from the environment. Explicit configuration supports other environments.
2. Supported Gradle lifecycle and event sources feed build activity to an aggregator. It records recent completions, outcomes, elapsed reporting time and completion count. Task starts, configuration and resolution phases are unavailable through this listener.
3. A throttled GitHub client creates and updates an independently owned check run for this invocation. Concurrent invocations on the same commit retain separate identities. Reporting errors are visible to the build owner but do not fail an otherwise successful build by default.
4. On normal completion the plugin publishes the actual outcome and a useful execution summary. Interrupted or abruptly terminated processes may not get a final callback; the design provides feasible mitigation and documents remaining limitations.
5. A consumer applies the locally built plugin and sees the check on the intended commit. The root project applies the [local plugin](../../tools/github-checks-plugin/README.md) once. Public installation is covered by TOOL-102.

## Constraints and acceptance evidence

- Investigate supported Gradle APIs before choosing the plugin type or promising individual events. Establish what can be observed during configuration, dependency resolution, task starts and completions, and build completion with configuration cache enabled, including cache reuse, parallelism, multi-project and composite builds. Document unsupported or approximate observations and omit misleading percentages or totals. Use representative executable probes where documentation alone does not establish behavior.
- Establish GitHub Checks authentication, token permissions, check ownership and identity, lifecycle and conclusion semantics, API limits, and behavior on rate limiting. Determine which Actions events and credentials can create checks; document unsupported contexts and explicit outside-Actions configuration. Never log credentials or include sensitive build data by default.
- Exercise creation, bounded periodic updates, and final success and failure summaries against a controlled API endpoint. Verify current and recent task information and outcomes where supported, aggregation and throttling, concurrent invocation isolation, actionable diagnostics, and that reporting failures do not change a successful build's outcome by default. Keep collection, aggregation, and communication independently testable; bound reporting work so slow or unavailable network calls do not materially delay a build.
- Use realistic Gradle integration tests to establish configuration cache reuse, parallel task activity, multi-project and composite behavior, failed builds, and reporting failures. Assertions must establish observable behavior and detect the intended regression; follow repository testing guidance and invoke `testmints` when writing or reviewing tests.
- Specify interruption and cancellation behavior, including when finalization cannot run, and test feasible mitigation. Do not claim abrupt termination is always recoverable.
- Document application, supported Gradle and GitHub contexts, permissions, overrides, reported data, limitations, and failure behavior for consumers. Verify documentation links and apply the repository's human-facing documentation checks.
- Verify a consumer can apply the locally built plugin. A local endpoint does not establish hosted GitHub behavior: an operator with suitable repository credentials must exercise an Actions run, concurrent invocations and a failure on GitHub to establish real authentication and check lifecycle behavior; arrange access during planning. Keep the plugin unpublished while its public surface is evaluated.

## Plan

1. Verify concurrent success and failure using the approved single push to tool-101-checks-probe. Compare live and final run IDs on GitHub.
2. Review the public surface with the maintainer and complete closeout. Keep publication in TOOL-102.

## Execution log

- Card created to investigate and deliver the requested plugin; implementation and API capabilities remain to be established.
- The maintainer requested that initial publication follow evaluation and satisfaction with the plugin's public surface.
- The maintainer separated publication into TOOL-102.

- Gradle 9.9.4 exposes only onTaskCompletion through BuildEventsListenerRegistry. The Tooling API can deliver starts to an external launcher. A plugin cannot subscribe to those starts here, and adding task actions would change the build. Configuration callbacks can be skipped on reuse. A shared service receives asynchronous completions, including included-build paths, and FlowScope.always supplies BuildWorkResult separately.
- Implemented the unpublished JVM project plugin in tools/github-checks-plugin. A serial worker sends at most six periodic writes per minute plus create and final calls. GitHub documents 1,000 requests/hour/repository for standard Actions tokens, generally 500 content writes/hour shared with other activity, and 1,000 same-name checks per suite before older runs are pruned. HTTP rejection stops reporting without retry. A fresh external ID and the returned check ID isolate each invocation.
- TestKit exercises the local HTTP contract, cache reuse, parallel composite activity, explicit failure, cancellation cause, rate limiting and timeout. A synthetic BuildCancelledException verifies the mapping only. A killed process cannot guarantee a callback. IDEA formatted and inspected the consumer guide.
- The maintainer authorized one branch push for a two-job hosted probe. Keep its workflow and consumer off main.
