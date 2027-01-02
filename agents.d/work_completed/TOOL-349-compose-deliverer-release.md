# TOOL-349 — Keep strict Deliverer checks when a build composes its own release task

**Work card protocol: 8**

## Goal

Let a Gradle build author give CI one ordinary task for the release step. A task that depends on `release` should inherit the same producer checks and approval gates as a direct request. Keep the caller responsible for release policy and let Deliverer handle input verification. Target the first Deliverer release. Preserve existing 6.x callers from [TOOL-347](../work_completed/TOOL-347-deliverer-plugin.md) and leave any removal to [TOOL-345](../work/TOOL-345-release-upgrades.md).

## Flow

1. A composite build plans and stages a signed candidate with the existing separate requests. The staged receipt captures strict inputs from the included producers.
2. The build declares `tasks.register("ship") { dependsOn("release") }`. CI runs `./gradlew ship -Pversion=2.0.0 --no-configuration-cache` for that candidate. No special task name, extra flag, duplicate check or second release invocation is needed.
3. With unchanged inputs, the approved candidate reaches the existing tag and release tasks once. If a producer input changes after staging, stop before tagging or publishing and identify what needs replanning.

## Constraints and acceptance evidence

- **Defect escape.** TestMints MINT-83 recorded a failed `releaseAndDistribute` request with missing `fingerprint.selectiveInputs::libraries` and kept a direct `release` request. This blocked release. There is no evidence of an unchecked upload or a previously passing wrapper. The [coordinated tests](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/RootSelectivePublicationFunctionalTest.kt) previously requested `tag` or `release` directly. [Producer participation](../../tools/deliverer-plugin/src/main/kotlin/com/zegreatrob/tools/RootSelectivePublication.kt) checked requested names while approval checked the resolved task graph.
- Extend that fixture with a caller-defined task. Show successful release and rejection after changing only a declared strict input. Check that the changed input caused the rejection and no tag or publication occurred. A missing property error cannot satisfy this check.
- Preserve direct requests, existing approvals and the explicit plan and stage boundaries. Missing required evidence must still block release. Keep [producer input collection](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/SelectiveInputs.kt) lazy so ordinary checks need no release files or credentials.
- Show the minimal caller diff and explain which TestMints workaround it removes. Keep orchestration in Gradle. Avoid a task-name allowlist, a second release API or a CI script to coordinate checks. This card covers local Gradle behavior. It requires no registry submission or TestMints change.

## Outcome

The [coordinated release example](../../tools/fingerprint-plugin/README.md#plan-with-github-evidence) adds one lifecycle task before planning. With the fixed plugin in the included builds, TestMints can request `releaseAndDistribute` instead of its direct `release` workaround. Its own archive planning and distribution policy stay in place. No downstream build or registry was changed.

**Component map**

1. During producer configuration, `participateInStaging` calls [Fingerprint](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/FingerprintPlugin.kt) to register its lazy input supplier on the parent. Fingerprint skips this cross-build access under Isolated Projects. Coordinated release still requires the documented non-isolated invocation. Only staging configures publication destinations. Planning and staging still read inputs for a strict receipt.
2. For `ship`, the resolved tag activates `guardCoordinatedTag`. A strict receipt rejects an explicit opt-out. The [input lookup](../../tools/deliverer-plugin/src/main/kotlin/com/zegreatrob/tools/DeliveryInputs.kt) requires each supplier and compares its current rows with the staged rows before execution and again before tagging.
3. The existing approval and tag verification guard release and GitHub publication. No task name check is needed to discover a wrapper.

**Test walkthrough**

In the coordinated tests linked above, TestMints review traced each assertion through TestKit.

- `listing tasks ignores invalid release settings and preserves the plan` lists tasks with a malformed strict flag between planning and successful staging. Producer configuration previously failed here during review.
- `a caller task blocks release until the declared producer input matches the staged candidate` changes only the plugin’s declared spec. It requires the producer path and replanning advice, with no tag, release or GitHub publication task. Restoring the spec lets the same request print each action once in order. Both requests share a signed fixture (1.2 s in the focused suite). A supplier unit test would miss Gradle’s distinction between requested and resolved tasks.
- `a coordinated plan cannot authorize tagging until every advancing producer has staged` also denies a strict opt-out, missing signature and missing Portal status before tagging. `a successful tag task cannot authorize release until GitHub resolves the tag to the approved revision` checks direct release against conflicting, missing and corrected tag evidence.

**Independent review** — Codex review agent found the ordinary-task flag regression and rechecked the final code and tests after the fix with no remaining findings. Read-only review took about 45 seconds plus 20 seconds for the recheck. The full build caught an isolation regression missed in that review. The reviewer checked the isolation fix separately (30 seconds) and found no further issues. Token usage unavailable. The author completed the card and link updates separately.

## Execution log

- 2027-01-02 — RoB requested a focused follow-up after reviewing TestMints MINT-83 through MINT-85. The goal is to make a simple build and release process easy to maintain in both repositories.
- 2027-01-02 — Reproduced MINT-83 with `ship` on the unchanged candidate. Removed requested-name filtering from supplier registration. Independent review exposed early strict flag parsing on ordinary tasks. Reproduced that failure and moved the opt-out check to the coordinated tag gate.
- 2027-01-02 — Four existing isolated aggregation tests failed on parent Gradle extension access. Guarded supplier exposure with Fingerprint’s existing build feature check. The isolated cases and the coordinated wrapper passed together.
