# TOOL-157 — Assess Tagger for the January major release

**Work card protocol: 6**

## Goal

A software maintainer needs to choose the next version based on what changed and make sure it identifies exactly the source they intend to ship.
Give RoB ranked advice for January 2027. Keeping current behavior is a valid finding.

## Pass 1 — Imagine

Start a fresh subagent with no inherited conversation (`fork_turns="none"`). Send only the quoted brief below. Omit the title, card, repository context and your own suggestions.

> A software maintainer needs to choose the next version based on what changed and make sure it identifies exactly the source they intend to ship.
>
> Use only this brief. No tools, research or file access. Challenge the premise if you like. Dream up a few genuinely different experiences, including one where the job disappears or no dedicated tool exists. Show what the person does and sees. Which is most exciting? Which is simplest? Feel free to invent possibilities. Label assumptions about people and avoid claims about existing products. Keep it short.

Record the initial ideas in the execution log before evaluating them. Keep the original framing visible even if the investigation changes your mind.

## Pass 2 — Investigate

Use evidence already at hand, like repository examples, CI workflows, tests and documented commitments. No user testing needed. Where visibility ends, label your assumptions and keep going. A missing example here tells us little about outside users.

Compare the sketches with today’s experience. Where does work disappear, and where does it move to another person or into the implementation? Keep promising ideas that are impractical today with a note on what would have to change. Only recommendations go to implementation cards.

Treat these questions as optional leads. Can a release owner calculate once and tag the intended commit without copying branch policy or losing a warning? What if the release owner never had to pass a version between steps? How would they know exactly which commit was about to ship?

## Flow

Run `tagger calculate-version --format=json` in a tagged fixture. Follow the version and snapshot decision through the [Action](../../action.yml) outputs into the build version and eventual `tag` request. Contrast the [Gradle](../../tools/tagger-plugin/README.md) `calculateVersion`, `previousVersion`, extension queries, `commitReport`, `tag` and `release` paths through GitHub asset validation and publication.

## Constraints and acceptance evidence

Apply all [TOOL-155 assessment criteria](../work_completed/TOOL-155-plan-january-major-release-assessments.md#constraints-and-acceptance-evidence) to this workflow. Treat these leads as questions.

- Compare the [CLI](../../command-line-tools/tagger-cli/README.md) and Action defaults with a build reading conventions directly. Can one policy input disappear? Try a detached checkout and a changed HEAD between calculation and tagging. Show how a caller avoids tagging the wrong revision or publishing incomplete assets. Use disposable local Git and simulated remotes.
- Trace one bump decision from generated settings and editor schema through Git history, warnings and JSON. Compare Digger’s interpretation of the same commit. Which differences describe reporting versus release authority? Check whether `lastVersionAndTag()` and `calculateVersion()` cover actual uses of deprecated `TaggerExtension.core`.
- Compare Gradle/JVM with JVM, npm/Node and Linux x64 CLI behavior. Include local macOS ARM64 where applicable and distinguish it from public downloads. Trace one decision and its scenarios through common Kotlin and platform adapters. Read a representative test and show how its setup and assertions expose or obscure the caller’s risk.

## Plan

1. Capture the independent sketches first. Then walk the flow and a mistake today. Sketch the result and recovery after removing one step. Check who loses and what evidence supports the costly requirement.
2. Lead with uncertainties and reversal evidence. Rank by user benefit, risk reduced, complexity removed, effort and migration cost. Separate immediate gains from gains at removal.
3. Link or create one independently releasable implementation card per recommendation, reusing cross-tool work. Specify caller outcome, interfaces, migration, proof and decisions for RoB. Test both paths before deprecation and route any breaks through [TOOL-156](TOOL-156-january-major-removals.md). This assessment grants no approval.
