# TOOL-158 — Assess Digger for the January major release

**Work card protocol: 6**

## Goal

Before reading the walkthrough, dream up the best version of Digger. You can throw out every existing interface, even the tool itself, if the user still gets what they need.

What if a release analyst could ask “Which stories shipped, and who helped?” without ever opening a contribution file? How would they check a surprising answer?

Run with that idea or surprise us with a better one. Sketch what the user does and sees. What part, if any, could we safely ship today?

Use evidence already at hand, like repository examples, CI workflows, tests and documented commitments. No user testing needed. Where visibility ends, label your assumptions and keep going. A missing example here tells us little about outside users.

Can a release analyst recover the right stories and contributors without learning several data shapes?
Give RoB ranked advice for January 2027. Keeping current behavior is a valid finding.

## Flow

Run `digger current-contribution-data . --format=json`. Extract `data`, parse with `ContributionParser.parseContribution` and inspect `storyIds`. Compare [Gradle](../../tools/digger-plugin/README.md) `currentContributionData` output and extension results. Follow all-history output through `parseContributions`, `Contribution` and both `toJsonString()` writers on Kotlin/JVM and JS.

## Constraints and acceptance evidence

Apply all [TOOL-155 assessment criteria](../work_completed/TOOL-155-plan-january-major-release-assessments.md#constraints-and-acceptance-evidence) to this workflow. Treat these leads as questions.

- Compare a consumer filtering tagged contributions with a direct Git range query. Try HEAD at a tag, multiple IDs, an older `storyId` file and missing history. Where would removing the envelope or a conversion lose error information or silently change attribution? Show how a reader distinguishes no data from a bad range.
- Trace one boundary choice through `gitHead`, current and all-history tasks, [CLI commands](../../command-line-tools/digger-cli/README.md), generated settings and editor schema. Compare Tagger’s tag selection and the cost of Git subprocesses. Check whether either tool can spare the caller a second traversal without equating different ranges.
- Compare Gradle/JVM with JVM, npm/Node and Linux x64 CLI behavior. Include local macOS ARM64 where applicable and distinguish it from public downloads. Trace one decision and its scenarios through common Kotlin and platform adapters. Read a representative test and show how its setup and assertions expose or obscure the caller’s risk.

## Plan

1. Walk the flow and a mistake today. Sketch the result and recovery after removing one step. Check who loses and what evidence supports the costly requirement.
2. Lead with uncertainties and reversal evidence. Rank by user benefit, risk reduced, complexity removed, effort and migration cost. Separate immediate gains from gains at removal.
3. Link or create one independently releasable implementation card per recommendation, reusing cross-tool work. Specify caller outcome, interfaces, migration, proof and decisions for RoB. Test both paths before deprecation and route any breaks through [TOOL-156](TOOL-156-january-major-removals.md). This assessment grants no approval.
