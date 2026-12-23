# TOOL-288 — Release rehearsal retrospective — What would consumers lose if we retired it?

**Work card protocol: 7**

## Goal

Find out why Tools built `rehearseSelectiveRelease`, why it became a maintained task and whether keeping it helps anyone ship or use a release safely. If we removed it tomorrow, which decision would a release owner be unable to make, or which failure could reach someone using a published plugin or library?

Determine separately how a verification experiment became a documented task with ongoing maintenance costs. Did RoB approve that scope or delegate the decision? Did an agent expand the work beyond the authority it had? Answer this even if the task proves technically valuable.

Recommend to RoB whether to keep, narrow, replace or retire the rehearsal. RoB owns that decision. Assess the task separately from the release and recovery capabilities it exercises.

## Flow

1. **Original need.** Trace the request and decisions behind [composite recovery](../work_completed/TOOL-268-hosted-selective-verification.md#execution-log) and [draft verification](../work_completed/TOOL-267-verify-release-draft.md). What prompted the experiment? Who wanted to repeat it, when, and what was meant to change based on its result? Distinguish maintainer requests from agent proposals and one-time discoveries from reasons to keep running it.
2. **Release owner.** Start with the [documented command](../../docs/fingerprint-plugin-bom.md#rehearse-composite-recovery-with-both-registries). Trace whose build, plugin versions, repositories and release state it actually checks. What can an adopting project learn about its own upgrade or interrupted release? Look for a deliberate run that changed a decision. Separate Tools development, planned TestMints adoption and observed consumer use.
3. **Downstream consumer.** Follow one recovered publication through the [sample consumer](../../tools/fingerprint-plugin/src/functionalTest/resources/composite/consumer.gradle) and the next release. Name what could go wrong for someone resolving or applying a retained plugin. Identify what the [rehearsal](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/CompositeRecoveryTest.kt) observes, what the local services assume and what would still need [hosted evidence](../selective-publication-ideas.md#hosted-acceptance-at-adoption).

## Constraints and acceptance evidence

- Trace who proposed, authorized and implemented the initial experiment, the decision to retain it and the recommendation that release owners run it. Cite the request or delegation and its scope at each step. A merged commit or an agent-written card alone cannot establish RoB’s approval. If the record is incomplete, say which decisions remain unverified.
- The defects found during integration demonstrate the experiment’s value at the time. Identify what evidence justified ongoing maintenance once those defects had focused fixes or tests. Check what opportunity RoB had to review that commitment under the guidance in effect then.
- Start with the missing remote tag and incorrect recovery advice found during integration. For each material claim, identify the triggering condition, consumer consequence, and the first check that would fail today with and without the rehearsal. Read the assertions and verify which tasks actually run them. Include a failure spanning multiple releases if one survives that comparison.
- Separate direct use from indirect protection through maintainer testing. [Accidental CI runs](../work_completed/TOOL-283-explicit-release-rehearsal.md#execution-log) establish neither demand nor a release decision. Record where evidence was sought and what remains unknown. Missing usage records alone cannot settle the question.
- Compare alternatives on the same outcomes, likelihood of catching defects before delivery, ongoing fixture and documentation upkeep, and cost to contributors and consumers. Account for the [ordinary functional suite](TOOL-286-fingerprint-functional-feedback.md) and any work that would move into check. Separate shared infrastructure from code removable with the task.
- Use existing records and source. Follow [rehearsal guidance](../context/TESTING.md#tests-and-temporary-experiments). This retrospective authorizes no rehearsal, hosted writes or implementation changes.

## Plan

1. Reconstruct the decision history and report any scope or review gap independently of the technical recommendation. If a gap occurred, identify where it could have been caught.
2. Trace actual use. Identify where a successful run or a failure could change what someone does next.
3. Record the comparison here with links to evidence, the strongest case against the recommendation and what evidence would change it. Ask RoB for the disposition. Describe any proposed follow-up in terms of the consumer outcome it must preserve.

## Execution log

- 2026-12-23 — After TOOL-283 restored explicit selection, RoB questioned whether maintaining the rehearsal delivers real consumer value and requested this retrospective. No disposition has been chosen.
- 2026-12-23 — RoB said the decision to maintain the rehearsal may have slipped past him and that he strongly doubts he would have chosen it. He asked to investigate how that commitment arose. Whether he approved it remains open.
