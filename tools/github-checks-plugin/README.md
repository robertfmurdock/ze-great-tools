# GitHub Checks for Gradle

This project plugin reports one **Gradle** check per invocation to GitHub.
It targets Gradle 9.9.4 and JDK 21. Use it for visibility. A green build can finish without a check.

## Install a release

Apply the plugin once in the root `build.gradle.kts`. Leave subprojects and included builds alone.

```kotlin
plugins {
    id("com.zegreatrob.tools.github-checks") version "5.9.0"
}
```

Gradle uses the Plugin Portal by default. To resolve the plugin from Maven Central,
include `mavenCentral()` in `pluginManagement.repositories` in `settings.gradle.kts`.

If you use 5.8.0, change only the version to 5.9.0 to see running tasks in included builds
connected by task dependencies. Keep 5.8.0 if you only need completion events for included work.

## Try a local checkout

Add the tools build to your consumer's `settings.gradle.kts`, adjusting the relative path.

```kotlin
pluginManagement {
    includeBuild("../ze-great-tools/tools")
    repositories {
        mavenCentral()
        gradlePluginPortal()
    }
}
```

Apply the local plugin without a version in the root `build.gradle.kts`.

```kotlin
plugins {
    id("com.zegreatrob.tools.github-checks")
}
```

## Choose the target

In a trusted GitHub Actions job, grant the job these permissions.

```yaml
permissions:
  contents: read
  checks: write
```

Pass the token only to the Gradle step.

```yaml
- run: ./gradlew check --configuration-cache
  env:
    GRADLE_CHECKS_TOKEN: ${{ github.token }}
```

Use a trusted push or manual run where repository policy permits writes. With `GITHUB_ACTIONS=true`,
the defaults are `GITHUB_REPOSITORY` and `GITHUB_SHA`. On pull requests this can select the synthetic
merge commit. Fork and Dependabot pull requests generally have read-only tokens. Never run untrusted
build logic with a write token, including through `pull_request_target`.

Outside Actions, supply all three variables through the process environment. The explicit target
variables also override Actions defaults individually.

| Variable                   | Value                                                                    |
|----------------------------|--------------------------------------------------------------------------|
| `GRADLE_CHECKS_TOKEN`      | GitHub App installation token with Checks write access to the repository |
| `GRADLE_CHECKS_REPOSITORY` | Repository in `owner/name` form                                          |
| `GRADLE_CHECKS_SHA`        | Full 40-character commit SHA in that repository                          |

Without a token the plugin stays silent. It reads the environment at execution time, including on
configuration cache reuse. The default endpoint is GitHub.com. Override `GRADLE_CHECKS_API` only
with a trusted HTTPS API base URL. It receives the token. HTTP on `127.0.0.1` is for local tests with dummy tokens.

## Treat warnings as errors

Set `GRADLE_CHECKS_WARNINGS_AS_ERRORS=true` in the same environment to make any plugin warning fail the build.
Warnings are still logged as they happen, and the build fails once its work completes. Without the variable,
warnings never fail the build. Checks only decorate the build, so a failed exchange with GitHub is logged as an
error and never fails the build, even with the variable set.

## What observers see

The service creates an in-progress run with a random external ID and updates only the returned run ID.
Concurrent invocations share a display name. Use the individual run IDs to distinguish them.
The first periodic update arrives after about ten seconds. While work continues, **Running now**
lists up to 40 task paths, oldest first, with elapsed seconds and an overflow count. Below that,
the check shows elapsed reporting time, how many tasks finished and the last ten outcomes.
Short builds may only create and finish a check.

Versions 5.8.0 and 5.9.0 both show running tasks in the root build and its subprojects.
Version 5.9.0 also follows task dependencies into included builds. For example, if a root task
depends on `:work` and the `:work` task in the included build `other`, **Running now** shows
`:work` and `:other:work` while they overlap. When the included task finishes first, it moves
to the recent outcomes and `:work` remains under **Running now**.

If you select an included build only on the command line and no task dependency connects it
to the root graph, 5.9.0 reports only its completed tasks.

Once Gradle assembles the task graphs, the plugin adds an always-true `onlyIf` predicate to
tasks with actions. It starts timing when Gradle reaches that predicate and stops when the
asynchronous completion event arrives. This measures
task processing, including input and cache checks. An up-to-date task may appear briefly.
Updates are snapshots and can lag the build. The plugin leaves task actions unchanged.

The check omits configuration and dependency resolution phases, totals and percentages.
Paths are sanitized and truncated to 240 characters. Task names can still reveal project details.
Logs, exception text, command arguments and dependency coordinates are excluded.

The final snapshot may miss late events. Gradle's build work result and any
[escalated warnings](#treat-warnings-as-errors) determine success or failure,
including failures outside tasks after registration. A reported Gradle cancellation maps to cancelled.

Requests run serially with a two-second request timeout and a three-second final wait budget.
HTTP rejection stops updates for that invocation. Check permissions and shared API limits before
retrying. Network failures produce warnings. An early configuration failure, forced termination,
expired credentials or lost response can leave a missing or open check.

## Recover an open check

In the local checkout, once GitHub returns a run ID, the plugin includes it in warnings
like these for that invocation.

- `GitHub Checks stopped (HTTP 429), check run 12345.`
- `GitHub Checks request timed out, check run 12345.`
- `GitHub Checks timed out waiting for the final result, check run 12345.`

A timeout can occur during creation, a live update or completion. If GitHub rejects creation
or the plugin never receives the run ID, the warning omits it. Even when Gradle stops waiting,
GitHub may already have applied the final update.

1. Confirm the build outcome in the finished invocation's log. Find the numeric run ID in a
   rejection or timeout warning or an independent record tied to that invocation, such as a
   trace of its PATCH request.
2. If you have no exact match, leave the checks alone. Concurrent **Gradle** checks can share
   a name, commit and owning app. Neither timestamps nor the random external ID shown by GitHub
   can identify the job from the plugin log alone.
3. Look up the exact ID in the target repository. Verify the commit SHA and owning app.
   If the check is already complete, take no action.
4. Confirm the check is still in progress and its invocation has stopped. Only then use the owning
   app to complete that exact ID.

Rerunning Gradle creates a separate check and leaves the old one open.
