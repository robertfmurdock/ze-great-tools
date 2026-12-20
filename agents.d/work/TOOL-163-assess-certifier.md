# TOOL-163 — Assess Certifier for the January major release

**Work card protocol: 6**

## Goal

A developer needs a build to connect to a private service and be confident it’s talking to the right service without changing what unrelated work trusts.
Give RoB ranked advice for January 2027. Keeping current behavior is a valid finding.

## Pass 1 — Imagine

Start a fresh subagent with no inherited conversation (`fork_turns="none"`). Send only the quoted brief below. Omit the title, card, repository context and your own suggestions.

> A developer needs a build to connect to a private service and be confident it’s talking to the right service without changing what unrelated work trusts.
>
> Use only this brief. No tools, research or file access. Challenge the premise if you like. Dream up a few genuinely different experiences, including one where the job disappears or no dedicated tool exists. Show what the person does and sees. Which is most exciting? Which is simplest? Feel free to invent possibilities. Label assumptions about people and avoid claims about existing products. Keep it short.

Record the initial ideas in the execution log before evaluating them. Keep the original framing visible even if the investigation changes your mind.

## Pass 2 — Investigate

Use evidence already at hand, like repository examples, CI workflows, tests and documented commitments. No user testing needed. Where visibility ends, label your assumptions and keep going. A missing example here tells us little about outside users.

Compare the sketches with today’s experience. Where does work disappear, and where does it move to another person or into the implementation? Keep promising ideas that are impractical today with a note on what would have to change. Only recommendations go to implementation cards.

Treat these questions as optional leads. Can a developer make one build trust a certificate while changing less shared JDK state? What if the developer never had to install a certificate into a JDK? How could they tell which build trusted which certificate, and for how long?

## Flow

Apply [com.zegreatrob.tools.certifier](../../tools/certifier-plugin/src/main/kotlin/com/zegreatrob/tools/CertifierPlugin.kt), set `installCert` task properties `jdkSelector` and `certificatePath`, then trace `./gradlew installCert` through toolchain selection to [keytool and cacerts](../../tools/certifier-plugin/src/main/kotlin/com/zegreatrob/tools/certifier/InstallCertificate.kt). Check the certificate actually seen by the intended JVM. Use only disposable JDKs and test certificates.

## Constraints and acceptance evidence

Apply all [TOOL-155 assessment criteria](../work_completed/TOOL-155-plan-january-major-release-assessments.md#constraints-and-acceptance-evidence) to this workflow. Treat these leads as questions.

- Compare a process-scoped trust store with changing the selected JDK for every consumer. Which build processes inherit each setting? Who needs trust to persist? Trace setup, permissions, rollback and how a caller detects selecting the wrong runtime.
- Compare a repeat import with different certificate bytes at the same path. Does accepting `already exists` establish the requested trust? Examine path-based aliases, localized output, noninteractive defaults and Gradle cache assumptions. Separate JVM tool execution from the rule for reporting success.
- Identify which decisions and scenarios could stand alone in common Kotlin and which require Gradle or the host. Justify keeping JVM-only code where appropriate. Read a representative test and show how its setup and assertions expose or obscure the caller’s risk.

## Plan

1. Capture the independent sketches first. Then walk the flow and a mistake today. Sketch the result and recovery after removing one step. Check who loses and what evidence supports the costly requirement.
2. Lead with uncertainties and reversal evidence. Rank by user benefit, risk reduced, complexity removed, effort and migration cost. Separate immediate gains from gains at removal.
3. Link or create one independently releasable implementation card per recommendation, reusing cross-tool work. Specify caller outcome, interfaces, migration, proof and decisions for RoB. Test both paths before deprecation and route any breaks through [TOOL-156](TOOL-156-january-major-removals.md). This assessment grants no approval.
