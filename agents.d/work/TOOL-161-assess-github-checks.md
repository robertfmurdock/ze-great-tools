# TOOL-161 — Assess GitHub Checks for the January major release

**Work card protocol: 6**

## Goal

Before reading the walkthrough, dream up the best version of GitHub Checks. You can throw out every existing interface, even the tool itself, if the user still gets what they need.

Imagine opening a stalled build and knowing where to look next at a glance. If you could show just one thing from Gradle, what would earn that space?

Run with that idea or surprise us with a better one. Sketch what the user does and sees. What part, if any, could we safely ship today?

Use evidence already at hand, like repository examples, CI workflows, tests and documented commitments. No user testing needed. Where visibility ends, label your assumptions and keep going. A missing example here tells us little about outside users.

How little Gradle instrumentation can still tell an observer which build is stuck and whether it succeeded?
Give RoB ranked advice for January 2027. Keeping current behavior is a valid finding.

## Flow

Follow the [root plugin setup](../../tools/github-checks-plugin/README.md) for `./gradlew check --configuration-cache`. Trace Actions repository, SHA and token selection through one check run ID, running paths, completions and final conclusion. Use a local test endpoint and dummy credentials for probes.

## Constraints and acceptance evidence

Apply all [TOOL-155 assessment criteria](../work_completed/TOOL-155-plan-january-major-release-assessments.md#constraints-and-acceptance-evidence) to this workflow. Treat these leads as questions.

- Compare a job log and Dashboard’s post-build totals with a live check during overlapping same-named tasks in two builds. Which question needs start events? Test the cost of dropping polling detail or cross-build hooks against that need. Account for cache reuse and [TOOL-125](TOOL-125-github-checks-isolation.md) without waiting on isolation support.
- Trace the Gradle/JVM listener to the HTTP payload. Probe absent credentials, a rejected update and a build failure outside tasks. Show how observers recover from a stale run without leaking secrets, confusing concurrent runs or changing the build verdict. Distinguish released coverage from checkout behavior.
- Identify which decisions and scenarios could stand alone in common Kotlin and which require Gradle or the host. Justify keeping JVM-only code where appropriate. Read a representative test and show how its setup and assertions expose or obscure the caller’s risk.

## Plan

1. Walk the flow and a mistake today. Sketch the result and recovery after removing one step. Check who loses and what evidence supports the costly requirement.
2. Lead with uncertainties and reversal evidence. Rank by user benefit, risk reduced, complexity removed, effort and migration cost. Separate immediate gains from gains at removal.
3. Link or create one independently releasable implementation card per recommendation, reusing cross-tool work. Specify caller outcome, interfaces, migration, proof and decisions for RoB. Test both paths before deprecation and route any breaks through [TOOL-156](TOOL-156-january-major-removals.md). This assessment grants no approval.
