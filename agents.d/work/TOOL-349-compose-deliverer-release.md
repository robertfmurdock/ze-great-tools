# TOOL-349 — Keep strict Deliverer checks when a build composes its own release task

**Work card protocol: 8**

## Goal

Let a Gradle build author give CI one ordinary task for the release step. A task that depends on `release` should inherit the same producer checks and approval gates as a direct request. Keep the caller responsible for release policy and let Deliverer handle input verification. Target the first Deliverer release. Preserve existing 6.x callers from [TOOL-347](../work_completed/TOOL-347-deliverer-plugin.md) and leave any removal to [TOOL-345](TOOL-345-release-upgrades.md).

## Flow

1. A composite build plans and stages a signed candidate with the existing separate requests. The staged receipt captures strict inputs from the included producers.
2. The build declares `tasks.register("ship") { dependsOn("release") }`. CI runs `./gradlew ship -Pversion=2.0.0 --no-configuration-cache` for that candidate. No special task name, extra flag, duplicate check or second release invocation is needed.
3. With unchanged inputs, the approved candidate reaches the existing tag and release tasks once. If a producer input changes after staging, stop before tagging or publishing and identify what needs replanning.

## Constraints and acceptance evidence

- **Defect escape.** TestMints MINT-83 recorded a failed `releaseAndDistribute` request with missing `fingerprint.selectiveInputs::libraries` and kept a direct `release` request. This blocked release. There is no evidence of an unchecked upload or a previously passing wrapper. The [coordinated tests](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/RootSelectivePublicationFunctionalTest.kt) request `tag` or `release` directly. [Producer participation](../../tools/deliverer-plugin/src/main/kotlin/com/zegreatrob/tools/RootSelectivePublication.kt) checks requested names while approval checks the resolved task graph.
- Extend that fixture with a caller-defined task. Show successful release and rejection after changing only a declared strict input. Check that the changed input caused the rejection and no tag or publication occurred. A missing property error cannot satisfy this check.
- Preserve direct requests, existing approvals and the explicit plan and stage boundaries. Missing required evidence must still block release. Keep [producer input collection](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/SelectiveInputs.kt) lazy so ordinary checks need no release files or credentials.
- Show the minimal caller diff and explain which TestMints workaround it removes. Keep orchestration in Gradle. Avoid a task-name allowlist, a second release API or a CI script to coordinate checks. This card covers local Gradle behavior. It requires no registry submission or TestMints change.

## Plan

1. Reproduce the missing producer input through the wrapper in the existing fixture. Trace registration through the [input lookup](../../tools/deliverer-plugin/src/main/kotlin/com/zegreatrob/tools/DeliveryInputs.kt) and fix the mismatch at its owner. Verify both outcomes above and document the caller example.
2. Have an independent reviewer check the caller setup, strict failure path and ordinary build behavior against the [downstream observation](../deliverer-dogfooding.md#coordinating-a-composite-release).

## Execution log

- 2027-01-02 — RoB requested a focused follow-up after reviewing TestMints MINT-83 through MINT-85. The goal is to make a simple build and release process easy to maintain in both repositories.
