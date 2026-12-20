# TOOL-162 — Assess Dashboard Test Summary for the January major release

**Work card protocol: 6**

## Goal

Before reading the walkthrough, dream up the best version of Dashboard Test Summary. You can throw out every existing interface, even the tool itself, if the user still gets what they need.

What if adding a build to the dashboard took no extra reporting configuration? How would a reader notice that an entire shard was missing?

Run with that idea or surprise us with a better one. Sketch what the user does and sees. What part, if any, could we safely ship today?

Use evidence already at hand, like repository examples, CI workflows, tests and documented commitments. No user testing needed. Where visibility ends, label your assumptions and keep going. A missing example here tells us little about outside users.

Can a build owner provide trustworthy test totals with fewer places to register reports and dependencies?
Give RoB ranked advice for January 2027. Keeping current behavior is a valid finding.

## Flow

Follow the [plugin guide](../../tools-plugins/dashboard-test-summary/README.md) and run `./gradlew check dashboardTestSummary --continue` in a fixture. Trace enabled test XML through project counts and `dashboardTestSummaryCounts` into `build/dashboard/test-summary.json`, then the Actions artifact a dashboard reads.

## Constraints and acceptance evidence

Apply all [TOOL-155 assessment criteria](../work_completed/TOOL-155-plan-january-major-release-assessments.md#constraints-and-acceptance-evidence) to this workflow. Treat these leads as questions.

- Compare explicit `includedCounts` plus task dependencies with a custom `reports` provider and with uploading raw XML for downstream aggregation. Can the producer supply ordering and location once? Check included builds, isolated projects, downloaded shards and what a downstream reader cannot infer.
- Trace Gradle/JVM discovery separately from merging and schema v1 output. Contrast failed assertions with missing or stale XML and a rerun with a new attempt ID. Show when totals remain usable, when no summary is safer and why a local report cannot stand in for Actions evidence.
- Identify which decisions and scenarios could stand alone in common Kotlin and which require Gradle or the host. Justify keeping JVM-only code where appropriate. Read a representative test and show how its setup and assertions expose or obscure the caller’s risk.

## Plan

1. Walk the flow and a mistake today. Sketch the result and recovery after removing one step. Check who loses and what evidence supports the costly requirement.
2. Lead with uncertainties and reversal evidence. Rank by user benefit, risk reduced, complexity removed, effort and migration cost. Separate immediate gains from gains at removal.
3. Link or create one independently releasable implementation card per recommendation, reusing cross-tool work. Specify caller outcome, interfaces, migration, proof and decisions for RoB. Test both paths before deprecation and route any breaks through [TOOL-156](TOOL-156-january-major-removals.md). This assessment grants no approval.
