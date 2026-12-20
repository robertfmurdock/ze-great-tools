# TOOL-159 — Assess Work Cards for the January major release

**Work card protocol: 6**

## Goal

Before reading the walkthrough, dream up the best version of Work Cards. You can throw out every existing interface, even the tool itself, if the user still gets what they need.

What if a contributor could pick up where someone left off without knowing the card ID, folder layout or even which report to run? What would they see first?

Run with that idea or surprise us with a better one. Sketch what the user does and sees. What part, if any, could we safely ship today?

Use evidence already at hand, like repository examples, CI workflows, tests and documented commitments. No user testing needed. Where visibility ends, label your assumptions and keep going. A missing example here tells us little about outside users.

Can a contributor pick up recently completed work without learning the repository’s history conventions or rewriting its Markdown?
Give RoB ranked advice for January 2027. Keeping current behavior is a valid finding.

## Flow

In this checkout run `./gradlew listWorkCards --card-status=archived --sort=entered -q --console=plain`, then `./gradlew explainWorkCard --card=TOOL-120 -q --console=plain`. Compare [CLI](../../command-line-tools/work-cards-cli/README.md) `work-cards list --status archived --sort entered` and follow a result into an agent’s next action.

## Constraints and acceptance evidence

Apply all [TOOL-155 assessment criteria](../work_completed/TOOL-155-plan-january-major-release-assessments.md#constraints-and-acceptance-evidence) to this workflow. Treat these leads as questions.

- Compare a Git history lookup with a recorded completion field after a move or shallow clone. Can a user skip configuration and still tell unknown dates from a reliable order? Probe explicit sort overriding configured completion, conflicts within one source and deprecated `--completion` migration in both interfaces.
- Trace ordering across settings, [Gradle tasks and DSL](../../tools/work-cards-plugin/README.md), CLI and output formats. Check field filters, incoming links, ID suggestion, examples and skill display/install against a second repository’s workflow. Could linked reports eliminate a manual search without assuming this project’s card protocol?
- Compare Gradle/JVM with JVM, npm/Node and Linux x64 CLI behavior. Include local macOS ARM64 where applicable and distinguish it from public downloads. Trace one decision and its scenarios through common Kotlin and platform adapters. Read a representative test and show how its setup and assertions expose or obscure the caller’s risk.

## Plan

1. Walk the flow and a mistake today. Sketch the result and recovery after removing one step. Check who loses and what evidence supports the costly requirement.
2. Lead with uncertainties and reversal evidence. Rank by user benefit, risk reduced, complexity removed, effort and migration cost. Separate immediate gains from gains at removal.
3. Link or create one independently releasable implementation card per recommendation, reusing cross-tool work. Specify caller outcome, interfaces, migration, proof and decisions for RoB. Test both paths before deprecation and route any breaks through [TOOL-156](TOOL-156-january-major-removals.md). This assessment grants no approval.
