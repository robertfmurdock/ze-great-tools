# Dashboard Test Summary

Generate one Ze Great Dashboard test summary from the JUnit XML reports produced by your Gradle
build. The project plugin finds enabled Gradle test tasks with XML reporting, including tasks
in subprojects, and uses their configured report locations.

## Install

Apply the plugin in the root `build.gradle.kts` of each participating build. Copy the plugins
block from the GitHub release notes. An unchanged plugin keeps its earlier version.
Follow the version link to check availability on the Plugin Portal before upgrading.

```kotlin
plugins {
    id("com.zegreatrob.tools.dashboard-test-summary") version "<version>"
}
```

With Gradle Isolated Projects enabled, also apply the plugin in every subproject, including
those without tests. Each project supplies its own counts to the root. You can use a shared
convention plugin or add this block to each subproject's `build.gradle.kts`:

```kotlin
plugins {
    id("com.zegreatrob.tools.dashboard-test-summary")
}
```

With isolation disabled, applying the plugin at the root covers all subprojects automatically.

In the top-level build, list each participating included build once by its Gradle name.
For example, to include `build-logic` and `services`, add this to `build.gradle.kts`.

```kotlin
dashboardTestSummary {
    listOf("build-logic", "services").forEach { name ->
        val participant = gradle.includedBuild(name)
        includedCounts.from(
            files(participant.projectDir.resolve("build/dashboard/build-test-counts.json"))
                .builtBy(participant.task(":dashboardTestSummaryCounts")),
        )
    }
}
```

Using `projectDir` finds the file even when the build name differs from its directory.
With `builtBy`, both `dashboardTestSummary` and `dashboardTestSummaryCounts` schedule the
producer before reading its counts. For a custom output location, supply the actual path
to `files`. You can also register files explicitly with `includedCounts.from` and use
`dependsOn` on each consuming task to schedule the corresponding producers.

## Register additional reports

For a single downloaded report, register its path in the owning project's `build.gradle.kts`.

```kotlin
dashboardTestSummary {
    reports.from(layout.projectDirectory.file("downloaded-results/junit.xml"))
}
```

### Require every downloaded shard

If your GitHub Actions matrix promises one JUnit XML file per shard, take the expected names
from the matrix plan. Download into a fresh `downloaded-results/<run ID>/<attempt>/` directory
under the project. For shards A and B, save `A.xml` and `B.xml` there. Add this to the
aggregation project's `build.gradle.kts`.

```kotlin
if (providers.environmentVariable("GITHUB_ACTIONS").orNull == "true") {
    val runId = providers.environmentVariable("GITHUB_RUN_ID").get()
    val attempt = providers.environmentVariable("GITHUB_RUN_ATTEMPT").get()
    val results = layout.projectDirectory.dir("downloaded-results/$runId/$attempt")

    dashboardTestSummary {
        listOf("A", "B").forEach { shard ->
            reports.from(results.file("$shard.xml"))
        }
    }
}
```

Run `./gradlew check dashboardTestSummary --continue` after downloading. If B is missing,
collection names the missing path (for example, `downloaded-results/42/2/B.xml`) and leaves
no summary to upload. Fetch B from that same run and attempt, then rerun the command before
uploading. Never fill the gap with an earlier attempt's file.

The workflow must verify where each download came from. A present report can still be stale,
contain zero test cases or cover only part of a shard. For best-effort discovery, replace the
loop with `reports.from(results)`. The directory alone lets A count even when B is missing.

### Use a Gradle task's output

If an existing `customTest` task of type `CustomRunner` exposes its JUnit XML as an
`@OutputFile` property named `junitXml` of type `RegularFileProperty`, pass its provider
so Gradle schedules the producer before collection.

```kotlin
val customTest = tasks.named<CustomRunner>("customTest")
dashboardTestSummary {
    reports.from(customTest.flatMap { it.junitXml })
}
```

## Generate the summary

```sh
./gradlew check dashboardTestSummary --continue
```

`dashboardTestSummary` schedules the test tasks that provide its input reports. With
`--continue`, Gradle can aggregate reports from failed test assertions while still returning a
failing build status. The report is written to `build/dashboard/test-summary.json` when valid
JUnit evidence is available.

The task detects GitHub Actions through `GITHUB_ACTIONS`. In Actions it reads
`GITHUB_RUN_ID`, `GITHUB_RUN_ATTEMPT`, and `GITHUB_SHA` automatically and writes the schema
version 1 report consumed by the dashboard. Locally, it writes the same test totals without
GitHub run identity fields. The local report is for inspection; only upload a report generated
in GitHub Actions to the dashboard artifact.

Upload only `test-summary.json` to the artifact selected by your
[dashboard board configuration](https://github.com/robertfmurdock/ze-great-dashboard/blob/main/docs/board-configuration.md#github-actions-test-totals).
