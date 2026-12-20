# TOOL-161 — Assess GitHub Checks for the January major release

**Work card protocol: 6**

## Goal

A developer waiting for an automated build wants to know whether to keep waiting, intervene or move on.
Give RoB ranked advice for January 2027. Keeping current behavior is a valid finding.

## Pass 1 — Imagine

Start a fresh subagent with no inherited conversation (`fork_turns="none"`). Send only the quoted brief below. Omit the title, card, repository context and your own suggestions.

> A developer waiting for an automated build wants to know whether to keep waiting, intervene or move on.
>
> Use only this brief. No tools, research or file access. Challenge the premise if you like. Dream up a few genuinely different experiences, including one where the job disappears or no dedicated tool exists. Show what the person does and sees. Which is most exciting? Which is simplest? Feel free to invent possibilities. Label assumptions about people and avoid claims about existing products. Keep it short.

Record the initial ideas in the execution log before evaluating them. Keep the original framing visible even if the investigation changes your mind.

## Pass 2 — Investigate

Use evidence already at hand, like repository examples, CI workflows, tests and documented commitments. No user testing needed. Where visibility ends, label your assumptions and keep going. A missing example here tells us little about outside users.

Compare the sketches with today’s experience. Where does work disappear, and where does it move to another person or into the implementation? Keep promising ideas that are impractical today with a note on what would have to change. Only recommendations go to implementation cards.

Treat these questions as optional leads. How little Gradle instrumentation can still tell an observer which build is stuck and whether it succeeded? Imagine opening a stalled build and knowing where to look next at a glance. If you could show just one thing from Gradle, what would earn that space?

## Flow

Follow the [root plugin setup](../../tools/github-checks-plugin/README.md) for `./gradlew check --configuration-cache`. Trace Actions repository, SHA and token selection through one check run ID, running paths, completions and final conclusion. Use a local test endpoint and dummy credentials for probes.

## Constraints and acceptance evidence

Apply all [TOOL-155 assessment criteria](../work_completed/TOOL-155-plan-january-major-release-assessments.md#constraints-and-acceptance-evidence) to this workflow. Treat these leads as questions.

- Compare a job log and Dashboard’s post-build totals with a live check during overlapping same-named tasks in two builds. Which question needs start events? Test the cost of dropping polling detail or cross-build hooks against that need. Account for cache reuse and [TOOL-125](TOOL-125-github-checks-isolation.md) without waiting on isolation support.
- Trace the Gradle/JVM listener to the HTTP payload. Probe absent credentials, a rejected update and a build failure outside tasks. Show how observers recover from a stale run without leaking secrets, confusing concurrent runs or changing the build verdict. Distinguish released coverage from checkout behavior.
- Identify which decisions and scenarios could stand alone in common Kotlin and which require Gradle or the host. Justify keeping JVM-only code where appropriate. Read a representative test and show how its setup and assertions expose or obscure the caller’s risk.

## Plan

1. Capture the independent sketches first. Then walk the flow and a mistake today. Sketch the result and recovery after removing one step. Check who loses and what evidence supports the costly requirement.
2. Lead with uncertainties and reversal evidence. Rank by user benefit, risk reduced, complexity removed, effort and migration cost. Separate immediate gains from gains at removal.
3. Link or create one independently releasable implementation card per recommendation, reusing cross-tool work. Specify caller outcome, interfaces, migration, proof and decisions for RoB. Test both paths before deprecation and route any breaks through [TOOL-156](TOOL-156-january-major-removals.md). This assessment grants no approval.
