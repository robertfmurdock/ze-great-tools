# TOOL-160 — Assess Fingerprint for the January major release

**Work card protocol: 6**

## Goal

Before reading the walkthrough, dream up the best version of Fingerprint. You can throw out every existing interface, even the tool itself, if the user still gets what they need.

What if the release engineer never had to choose a fingerprint or a baseline? What would convince them it was safe to skip publishing one artifact?

Run with that idea or surprise us with a better one. Sketch what the user does and sees. What part, if any, could we safely ship today?

Use evidence already at hand, like repository examples, CI workflows, tests and documented commitments. No user testing needed. Where visibility ends, label your assumptions and keep going. A missing example here tells us little about outside users.

What is the least evidence a release engineer needs to decide whether to rebuild or republish safely?
Give RoB ranked advice for January 2027. Keeping current behavior is a valid finding.

## Flow

Follow the [two-revision example](../../tools/fingerprint-plugin/README.md). Save `aggregateFingerprints` project output and run `./gradlew -q compareProjectFingerprints --baseline=/tmp/release.tsv -Pversion=5.11.1` with matching inputs. Trace a dependency-affected row into the release decision.

## Constraints and acceptance evidence

Apply all [TOOL-155 assessment criteria](../work_completed/TOOL-155-plan-january-major-release-assessments.md#constraints-and-acceptance-evidence) to this workflow. Treat these leads as questions.

- Compare the aggregate gate in [CI](../../.github/workflows/main.yml) with project explanations and `comparePublicationFingerprints` over saved inventories. Try a POM-only change, a missing baseline and mismatched targets. Could one manifest or repeated resolution disappear? Show what would make a skipped publication unsafe.
- Trace `fingerprintConfig`, input indexing, generation, archive handling and aggregation across included builds and isolation. Separate Gradle/JVM discovery from comparison rules. Contrast Gradle up-to-date checks with comparing artifacts across runners. Check what Tagger and publication selection actually consume.
- Identify which decisions and scenarios could stand alone in common Kotlin and which require Gradle or the host. Justify keeping JVM-only code where appropriate. Read a representative test and show how its setup and assertions expose or obscure the caller’s risk.

## Plan

1. Walk the flow and a mistake today. Sketch the result and recovery after removing one step. Check who loses and what evidence supports the costly requirement.
2. Lead with uncertainties and reversal evidence. Rank by user benefit, risk reduced, complexity removed, effort and migration cost. Separate immediate gains from gains at removal.
3. Link or create one independently releasable implementation card per recommendation, reusing cross-tool work. Specify caller outcome, interfaces, migration, proof and decisions for RoB. Test both paths before deprecation and route any breaks through [TOOL-156](TOOL-156-january-major-removals.md). This assessment grants no approval.
