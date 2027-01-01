# TOOL-288 — Release rehearsal retrospective — What would consumers lose if we retired it?

**Work card protocol: 8**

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
- Compare alternatives on the same outcomes, likelihood of catching defects before delivery, ongoing fixture and documentation upkeep, and cost to contributors and consumers. Account for the [ordinary functional suite](../work_completed/TOOL-286-fingerprint-functional-feedback.md) and any work that would move into check. Separate shared infrastructure from code removable with the task.
- Use existing records and source. Follow [rehearsal guidance](../context/TESTING.md#tests-and-temporary-experiments). This retrospective authorizes no rehearsal, hosted writes or implementation changes.

## Outcome

2027-01-01 — RoB accepted the measured cost of [draft recovery](TOOL-334-tagger-draft-recovery.md), [protected Portal recovery](TOOL-335-portal-resume.md) and [retained processor selection](TOOL-336-retained-processor.md) in ordinary verification. Separately he chose to keep [the optional rehearsal](../../docs/fingerprint-plugin-bom.md#rehearse-composite-recovery-with-both-registries) for explicit developer use. No run was requested. The earlier decision history below explains why this is no longer an adoption prerequisite. Original authorization for making the task permanent remains unverified.

### Feedback time

Forced both functional suites alongside check before and after the combined change. Wall times were 85.13 s and 118.80 s. Tagger suite XML totals were 76.07 → 95.23 s and Fingerprint 75.38 → 107.70 s. AdditionalTasks took 16.92 → 22.45 s and RootSelectivePublication 34.63 → 46.60 s. Concurrent work and startup affected unchanged cases too. A repeat with a fresh daemon took 107.91 s. The three new cases took 1.36 / 10.79 / 5.78 s and 1.36 / 10.89 / 4.90 s respectively. Their sums are about a third of the historical 51–60 s rehearsal. Neither sum estimates incremental CI wall time.

**Independent review** — A fresh reviewer mapped the optional assertions to ordinary checks and compared the shared fixture to its predecessor (~2 min, tokens unavailable). Added the identified Central signature-read ordering assertion to TOOL-335. The coordinator reviewed the final change and reran both suites. The optional path was inspected only.

## Execution log

- 2026-12-23 — After TOOL-283 restored explicit selection, RoB questioned whether maintaining the rehearsal delivers real consumer value and requested this retrospective. No disposition has been chosen.
- 2026-12-23 — RoB said the decision to maintain the rehearsal may have slipped past him and that he strongly doubts he would have chosen it. He asked to investigate how that commitment arose. Whether he approved it remains open.

- 2027-01-01 — RoB chose option B. Removed the [adopter prerequisite](../selective-publication-ideas.md#hosted-acceptance-at-adoption) because the fixture cannot verify an adopter’s release. Commissioned three ordinary functional tests. Deletion requires a later decision. No rehearsal or hosted trial requested.

### 2026-12-25 — Who chose the task?

Local Digger history places TOOL-267 and TOOL-268 in 5.23.0. Reading the individual changes separates three decisions.

- [TOOL-257](../work_completed/TOOL-257-hosted-selective-delivery.md#execution-log) records RoB's hold. Codex proposed eventual owner verification in `1f3a71b7`. In `8ce1093e`, following RoB's request for deliverable follow-ups and a v6 floor for TestMints, Codex changed TOOL-268 to require a runnable local integration before adoption. The [recorded request](../work_completed/TOOL-268-hosted-selective-verification.md#execution-log) supports connecting the tools. It doesn't specify a permanent task.
- In `db9e81dc` Codex bundled the pushed-tag and recovery-message fixes with the fixture, Gradle task, owner guide and [local prerequisite](../selective-publication-ideas.md#hosted-acceptance-at-adoption). Codex added processor draft recovery in `f0e81d7e` and extended it to all three releases in `feeaca4d`. The co-author trailers and technical reviews don't establish who agreed to recurring use. I found no explicit approval or delegation for retention or the owner prerequisite in these commits or cards. Whether RoB authorized them elsewhere is unknown.
- At `db9e81dc^`, TESTING encouraged disposable consumer experiments and testing the next run. TOOLING_LIFETIME already required a recurring user, gap, owner and contract. The card offered a review point for integration, but didn't name the new task or upgrade requirement before delivery. The missed decision was whether a release owner should repeat the developers' test. The scope expansion beyond the recorded request is clear. An explicit prohibition at the time is unproven. The natural checkpoint was before adding the prerequisite, separately from fixing the observed defects.

### What a green run buys

The [task](../../tools/fingerprint-plugin/build.gradle.kts) loads this checkout's Fingerprint JAR and Tagger project runtime. The [sample producer](../../tools/fingerprint-plugin/src/functionalTest/resources/composite/plugin.gradle.kts) uses Plugin Publish 2.2.1. Temporary Git, generated keys, Portal exposing Central bytes after activation and a [local gh](../../tools/fingerprint-plugin/src/functionalTest/resources/composite/gh) moving a draft directory into place stand in for independent services. Nothing inspects an adopter's installed pair, build, interrupted attempt or credentials. Hosted marker compatibility, propagation and provenance still need owner evidence.

There is deliberate reuse. [TOOL-271](../work_completed/TOOL-271-dogfood-major-defaults.md) exercised strict inputs. [TOOL-272](../work_completed/TOOL-272-plugin-release-orchestration.md#execution-log) records a promotion missing notes and added the successful notes check. I found no explicit invocation in Tools workflows or the local TestMints workflows, Gradle files and agent records. That search cannot exclude manual use. The [accidental CI executions](../failure-log.md#tool-268) don't show owner demand.

### Which check would fail first?

Source review at `105665ad`. Fingerprint `check` includes `test` and `functionalTest`, which excludes the rehearsal tag. [TOOL-283](../work_completed/TOOL-283-explicit-release-rehearsal.md#test-walkthrough) verified Dashboard also omits it. Only an explicit run adds the [composite assertions](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/CompositeRecoveryTest.kt). No rerun or new timing here.

- **Missing pushed tag.** If resume accepts a local-only tag, [PublicationEvidenceTest](../../tools/fingerprint-plugin/src/test/kotlin/com/zegreatrob/tools/PublicationEvidenceTest.kt) expects `Missing remote tag 2` before push. If [the caller](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/RootSelectivePublication.kt) passes the wrong resume flag, that test stays green. The composite deletes the remote ref after restore and requires refusal naming 1.0.1 with no proof. Otherwise a registry release can outlive its public Git identity.
- **Wrong recovery command.** Losing the second Central start reply with Portal configured must direct the owner to `resumeSelectivePortal`. The [ordinary suite](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/RootSelectivePublicationFunctionalTest.kt) checks a Central interruption and separately retries a Portal rejection. Neither checks [which advice](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/CentralDelivery.kt) this combination prints. The composite checks the message and actually resumes. Maven-only advice could strand Portal delivery.
- **Interrupted draft.** [Tagger functionalTest](../../tools-tests/tagger-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/tagger/AdditionalTasksFunctionalTest.kt) rejects changed notes, wrong published text and missing digests without writes. The composite checks retrying only transfer four, one notes-bearing edit despite a lost reply, four published reads and no registry writes on each tag. A missing notes argument on successful promotion can escape refusal tests.
- **Mixed successor.** [PublicationPlanTest](../../tools/fingerprint-plugin/src/test/kotlin/com/zegreatrob/tools/PublicationPlanTest.kt) catches wrong transitive selection. Ordinary functional tests also resolve a retained BOM. Neither exercises the [consumer](../../tools/fingerprint-plugin/src/functionalTest/resources/composite/consumer.gradle) applying Action 1.0.1 after only library and umbrella advance to 1.0.2. A stale processor request could compile against the old processor despite correct assignments. Isolated builds require new processor output with first the old and then the new library, plus Logs 1.0.0 output. The final clone requires previous 1.0.2, a match and 1.0.3-SNAPSHOT. Plugin versions are pinned by the consumers, not discovered from a release listing.

### Original advice before the replacement decision

Narrow to a developer integration test for explicitly requested changes to those handoffs. Drop the adopter prerequisite. Keep the signed sequence available while the missing-tag wiring, advice, successful retry and mixed consumer observations lack equivalent coverage. That retains the fixture and its upkeep but removes an owner step that cannot validate the owner's release. Keeping today's prerequisite buys a scheduled reminder before adoption. It still misses unrelated changes between runs.

The strongest case for retirement is that optional tests can decay unnoticed. Actual maintenance includes strict-input and notes changes, shared server changes in TOOL-280 and the Dashboard fix. Moving the entire sequence into check buys regular detection at roughly 51–60 seconds per observed local execution, with overlap unknown. A narrower replacement could check the Portal advice and missing-ref wiring in normal verification first. Measure before committing to it. TOOL-268's protected Portal trial took 14.7 s warm versus 7.0 s, and those checks alone miss the successor.

If equivalent routine coverage emerges or nobody will request the integration test when those paths change, reconsider retirement. Remove the dedicated task, Tagger configuration, composite test and templates and their instructions together. The local registry helpers still serve ordinary tests. Preserve recovery APIs and hosted acceptance requirements independently. A demonstrated upgrade decision based on running the adopter's actual build would warrant revisiting owner guidance.

- 2026-12-26 — RoB questioned the premise of simulating a whole duplicate release and favors strategic targeted end-to-end tests. Pursue replacement rather than promoting the rehearsal into routine verification. No blanket approval to discard its unique assertions. No rehearsal requested.

### Approved replacements in ordinary verification

Source review at `82724c21`. The verified draft has a known escaped defect and needs neither registry. The delivery cards own the scenarios.

1. [Verify draft notes survive an interrupted publication](TOOL-334-tagger-draft-recovery.md)
2. [Verify Portal recovery requires a pushed tag](TOOL-335-portal-resume.md)
3. [Verify a retained plugin uses the advanced processor](TOOL-336-retained-processor.md)

**Advice on retirement.** Replace incrementally and defer deletion. [CentralGroupTest](../../tools/fingerprint-plugin/src/test/kotlin/com/zegreatrob/tools/CentralGroupTest.kt) already refuses two matching repositories before upload. Avoid repeating that search test. Still account for withholding proof through ambiguity, paused approval, delayed Portal visibility and unsigned changed markers on resume. The proposed split also loses the actual link from recovered registry bytes through four published assets to the next clone's comparison and snapshot. A staged consumer can pass while a released marker fails. Keep these gaps explicit until covered or accepted.

Existing local functional XML dated 2026-12-26 reports 1.64 s for the draft refusals, 6.63 s for selected Action and 1.68 s for the independent BOM consumer. These are different cases, not replacement estimates. Deleting the optional task alone saves no ordinary check time. Compare matched functional suite and check times before and after each replacement. Count remaining fixtures too. Retaining protected recovery and generated requests still requires producer templates and local services. Repeating draft promotion for every version and routing Tagger through Fingerprint are the first costs to avoid.

### 2027-01-01 — What retirement would remove after option B

| Optional observation | Ordinary evidence | Remaining difference |
| --- | --- | --- |
| Three promotions including the fourth transfer, exact draft and published reads, notes, no early promotion or registry writes | TOOL-334 checks the second transfer and actual notes after a lost edit reply. Existing refusal cases cover corrupt or conflicting drafts. | No ordinary check carries both aggregate files, record and proof through each retry or counts the retry task graph and registry writes together. |
| Paused approval, lost second start, missing pushed tag, two matching repositories, then verified Central before Portal | TOOL-335 checks the advice, restore, remote-only refusal and exact transfer sequence. The fresh signature-reply and approval cases cover paused writes. CentralGroupTest checks “found 2” and no upload. | No protected Portal resume through ambiguous Central state or assertion that the combined paused attempt leaves no proof. |
| Rejection, one authorized retry, delayed visibility, changed unsigned marker and eventual acceptance | Selected Action checks exact publish/publish/activate order and unchanged Central uploads. PortalDeliveryTest blocks resubmission on 404 after acceptance. Marker capture checks both errors and clears prior proof. | No fresh protected retry spanning all these states or withholding proof on every failed resume. |
| Signed Action and processor advance, then library and umbrella only, exact uploads, two clean consumers | TOOL-336 compiles and executes both staged consumers, including Logs. TOOL-335 matches delivered files to proof on the first recovery. | No consumer uses the actual recovered bytes or proves the second signed upload set. |
| Next checkout discovers 1.0.2, matches and calculates 1.0.3-SNAPSHOT | Comparison and Tagger calculation have separate examples. | No ordinary test connects promotion to discovery and snapshot calculation on the next checkout. |

**Recommendation** — Keep the explicit developer task for changes to protected handoffs because the combined evidence is still useful. There is no routine time saving from deleting it. Removal would drop the dedicated task and Tagger classpath, CompositeRecoveryTest and the draft-writing portion of the local gh command, plus the corresponding guide section. Keep the shared producer, consumer, local registry services, recovery and GitHub download fixtures. No reason to restore an adopter prerequisite.
