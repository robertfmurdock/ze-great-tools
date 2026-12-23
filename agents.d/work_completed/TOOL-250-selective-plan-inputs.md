# TOOL-250 — Which inputs should invalidate a selective publication plan?

**Work card protocol: 7**

## Goal

Help RoB decide whether to keep, narrow or replace the [local staging guard](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/RootSelectivePublication.kt). Can Gradle’s declared inputs or Fingerprint’s existing input model detect changes that invalidate publication decisions before any upload, within two Gradle requests?

## Flow

1. An owner runs [planning](../../docs/fingerprint-plugin-bom.md#6-plan-and-stage-a-selective-update-locally) against a trusted baseline. Today the planner compares publication artifacts and descriptors. A separate scan records conventional source and configuration files alongside the plan.
2. An input changes before root staging. Included builds need assignments during configuration, before the root script can validate the plan.
3. Determine what staging can check before the first upload, including inputs of retained publications whose producer tasks would otherwise never run.

## Constraints and acceptance evidence

- Compare the current guard, Fingerprint input discovery and Gradle task inputs on the same small composite. Establish which changes actually affect publication bytes or references with an independent comparison at the original version.
- Probe a declared resource outside src, an input to a generated artifact, a changed dependency declaration and an unrelated edit. Include unchanged replay and the existing resource under src/main/resources/build. Record missed changes and needless rejections separately.
- Distinguish changes since planning from expected effects of assigned versions. Preserve record and selection checks, ordinary publication and direct helper behavior. Count actual Gradle requests, additional producer work and any required consumer declarations.
- Report what each approach can observe before configuration, before uploads and only after producing artifacts. Identify inputs the owner must still keep fixed. Keep adoption with RoB.

## Findings at e0730600

A stale plan can omit a release. It does not have to overwrite anything. The owner sees a successful upload for `send:2` while consumers still receive `keep:1` without its changed resource. Replanning after the template edit advanced both to 2.

### Evidence

Gradle 9.9.4, packaged Fingerprint JAR (local version 90.250.0), one included build with two Java libraries and main Maven publications. Ordinary local publish and uniform capture seeded version 1. Changing only send's asset before planning gave one advance and one retention. For each independent edit to keep, start staging with the same plan and a fresh copy of the version 1 repository. Check the actual Maven directory and upload tasks. Separately regenerate at 1 and byte-compare the JAR, POM and module against the original repository. These diagnostic runs are outside the owner's two requests.

| Edit after planning | Different files at 1 | Root stage today | generateFingerprint at 1 | Gradle evidence before execution |
|---|---|---|---|---|
| None | None | Uploaded send only | Same | Expected send coordinate and JAR name change |
| assets/a.txt via main resources.srcDir | JAR, module | Uploaded send, missed keep | Source and JAR | processResources input file |
| templates/g.txt via Copy into JAR | JAR, module | Uploaded send, missed keep | JAR only | generate input file |
| runtimeOnly outside:api from 1 to 2 in build.gradle.kts | POM, module | Blocked | Same | POM dependency version property |
| src/test/resources/test.txt | None | Blocked needlessly | Same | Absent from inspected production inputs |
| src/main/resources/build/r.txt | JAR, module | Blocked | Source and JAR | processResources input file |

[TOOL-246's test](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/RootSelectivePublicationFunctionalTest.kt) “source changes after planning stop staging before any upload” adds a file under build and checks the stale diagnostic and zero selective upload tasks. Both misses here are outside src. [Selected upload checks](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/StageSelectivePublication.kt) never get keep's changed bytes.

### Timing and tradeoffs

- Before configuration the receipt, files and plan exist. No current producer model yet. Included roots read assignments before children configure. The [root receipt](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/RootSelectivePublication.kt) checks records, selection, paths, versions, conventional files and scripts during configuration before execution. Two requests, no extra producers or declarations. Preserve these integrity checks independently of source policy.
- [Production discovery](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/FingerprintPlugin.kt) indexes Java main allSource, compile classpaths and the JAR. Checking just authored sources would spare the test edit but miss the template and dependency. The full digest caught the template only after production and still missed runtimeOnly. Here it scheduled two project indexes and generateFingerprint alongside planning. Repeating it in staging adds keep's JAR chain (generate, processResources and jar, no Java sources). Comparing assigned outputs directly risks rejecting valid plans. Even unchanged send switched from send-1.jar to send-2.jar and its POM coordinate changed while outside:api stayed at 1.
- In a disposable configuration probe, inspect TaskInputs.files and properties on both projects after evaluation, including retained producers. The JAR sees processed files that may be old or absent. A second probe compared sorted task, relative path and file content hashes for processResources and generate across the two requests. Both missed edits independently failed configuration with no upload or version 2 directory. Restoring inputs allowed send alone, with zero keep tasks. This required naming both tasks in producer logic. A file list alone would miss same-path edits. The POM property showed the external change independently, but comparing all properties would reject the valid assignment. No generic traversal, cross-build execution barrier or arbitrary plugin coverage established.
- [Publication inventories](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/SelectivePublication.kt) see all observed material effects after producing files. Repeating the original-version plan before staging costs three requests total. The repeat with changed template scheduled both chains (15 actionable tasks, 8 executed including keep generation and JAR and both module writers). Review the new plan. Comparing inventories alone spared the test edit, but retaining today's scan can still reject later edits. A fresh comparison still needs stable inputs through staging. Assigned staging may itself require upstream staging to resolve dependencies, so simply wiring all assigned outputs before the first upload cannot substitute for this comparison.

### Owner replay and advice

Replayed [the local recipe](../../docs/fingerprint-plugin-bom.md#6-plan-and-stage-a-selective-update-locally) in a clean source copy without observation code, prior outputs or probe state. With the packaged plugin, selected projects, sibling previous.record and repo, used --no-configuration-cache -Pversion=1 for planSelectivePublication --candidate=2 then stageSelectivePublication. No nested requests. Verified updated a.txt in send-2.jar, POM version 2 and unchanged keep repository. Existing instructions suffice when the owner freezes custom inputs. Keep the checkout, toolchain, resolution, external files, properties and environment stable through retries. Replan before any upload if uncertain. This was local Java staging only.

Recommend keeping the receipt and adding [optional extra file checks](TOOL-269-selective-extra-inputs.md) where workspaces can change. Prioritize the demonstrated omission over avoiding a redundant plan. A shared convention can identify inputs once but needs maintenance when producers change. Even migrated callers need stable undeclared inputs. In immutable jobs the additional declaration may buy little. No evidence here justifies dropping existing coverage or imposing a third request on every owner.

## Outcome

RoB agreed to optional checks and favors strict behavior by default. Keep the current guard. Target automatic checks for supported producer inputs with an explicit opt-out of the additional coverage. This avoids making every owner discover the omissions by hand. Strictness cannot reveal an undeclared input. The disposable probe needed task names and established feasibility only for those producers.

Today follow the replay above and freeze custom inputs. [TOOL-269](TOOL-269-selective-extra-inputs.md) owns automatic discovery, additional declarations, failure handling and a clean documented replay without probe code. Incubate on the current major and verify the default transition under [TOOL-156](../work/TOOL-156-january-major-removals.md#possible-default-changes).

## Execution log

- 2026-12-22 — RoB asked whether the remaining stale-plan risk deserves a feature and clarified that follow-up work belongs on a card. The source directory named build is already covered. The open question is whether a separate scan can stay aligned with publication inputs.
- 2026-12-22 — RoB requested conclusive investigation endings. Made the guard decision and the release owner's next usable action explicit.
- 2026-12-22 — Reproduced two omissions and one needless rejection. RoB asked for the implications of the choice. Explained the incomplete release risk, maintenance cost and limits of rechecking. Decision open.
- 2026-12-22 — After discussing the silent omission and cost of maintaining declarations, RoB accepted optional checks and expressed a preference for strict defaults. Recorded this direction separately from API design and release approval. Reviewed the comparison, staging path, existing resource assertion and clean replay. No plugin or test changes.
