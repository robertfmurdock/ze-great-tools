# GitHub Checks for Gradle

This unpublished project plugin reports one **Gradle** check per invocation to GitHub.
It targets Gradle 9.9.4 and JDK 21. Use it for visibility. A green build can finish without a check.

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

Apply the plugin once in the root `build.gradle.kts`. Leave subprojects and included builds alone.

```kotlin
plugins {
    id("com.zegreatrob.tools.github-checks")
}
```

## Choose the target

In a trusted GitHub Actions job with both checkouts available, grant the job these permissions.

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
Every ten seconds at most, the worker sends elapsed reporting time, the observed completion count and
the last ten task paths with outcomes. Paths are sanitized and truncated to 240 characters.
Task names can still reveal project details. Logs, exception text, command arguments and dependency
coordinates are excluded.

Gradle delivers completion events asynchronously across projects and included builds. A check can
start late, and short builds may only create and finish a run. No reliable current task list,
configuration or resolution phase, total or percentage is available through this listener.
The final snapshot may miss late events. Gradle's build work result determines success or failure,
including failures outside tasks after registration. A reported Gradle cancellation maps to cancelled.

Requests run serially with a two-second request timeout and a three-second final wait budget.
HTTP rejection stops updates for that invocation. Check permissions and shared API limits before
retrying. Network failures produce warnings. An early configuration failure, forced termination,
expired credentials or lost response can leave a missing or open check. Inspect the commit's checks
and use the owning app to complete a confirmed abandoned run by ID. Rerunning creates a separate run.
