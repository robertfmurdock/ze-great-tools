# GitHub Checks for Gradle

This project plugin reports one **Gradle** check per invocation to GitHub.
It targets Gradle 9.9.4 and JDK 21. Use it for visibility. A green build can finish without a check.

## Install a release

Apply the plugin once in the root `build.gradle.kts`. Leave subprojects and included builds alone.

```kotlin
plugins {
    id("com.zegreatrob.tools.github-checks") version "5.8.0"
}
```

Gradle uses the Plugin Portal by default. To resolve the plugin from Maven Central,
include `mavenCentral()` in `pluginManagement.repositories` in `settings.gradle.kts`.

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

## What observers see

The service creates an in-progress run with a random external ID and updates only the returned run ID.
Concurrent invocations share a display name. Use the individual run IDs to distinguish them.
The first periodic update arrives after about ten seconds. While work continues, **Running now**
lists up to 40 task paths, oldest first, with elapsed seconds and an overflow count. Below that,
the check shows elapsed reporting time, how many tasks finished and the last ten outcomes.
Short builds may only create and finish a check.

Version 5.8.0 shows running tasks in the root build and its subprojects. For included builds,
it reports only completed tasks.

The local checkout also shows running tasks in included builds it can reach through task
dependencies. For example, if a root task depends on both `:work` and `:other:work`, you can
see them running at the same time. An included build selected only on the command line,
with no dependency connecting it to the root graph, contributes completion events only.

Once Gradle assembles the task graphs, the plugin adds an always-true `onlyIf` predicate to
tasks with actions. It starts timing when Gradle reaches that predicate and stops when the
asynchronous completion event arrives. This measures
task processing, including input and cache checks. An up-to-date task may appear briefly.
Updates are snapshots and can lag the build. The plugin leaves task actions unchanged.

The check omits configuration and dependency resolution phases, totals and percentages.
Paths are sanitized and truncated to 240 characters. Task names can still reveal project details.
Logs, exception text, command arguments and dependency coordinates are excluded.

The final snapshot may miss late events. Gradle's build work result determines success or failure,
including failures outside tasks after registration. A reported Gradle cancellation maps to cancelled.

Requests run serially with a two-second request timeout and a three-second final wait budget.
HTTP rejection stops updates for that invocation. Check permissions and shared API limits before
retrying. Network failures produce warnings. An early configuration failure, forced termination,
expired credentials or lost response can leave a missing or open check. Inspect the commit's checks
and use the owning app to complete a confirmed abandoned run by ID. Rerunning creates a separate run.
