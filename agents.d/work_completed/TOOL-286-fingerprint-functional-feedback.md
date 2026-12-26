# TOOL-286 — Shorten Fingerprint selective publication functional tests

**Work card protocol: 8**

## Goal

Fingerprint contributors can verify publication selection and recovery decisions faster while retaining end-to-end evidence of Gradle wiring and published artifacts.

## Flow

`:tools:fingerprint-plugin:functionalTest` runs [RootSelectivePublicationFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/RootSelectivePublicationFunctionalTest.kt). Trace each scenario from its publication inputs through the consumer build to the observed selection, artifact or rejection. Reduce repeated Gradle work where the same decision is observable directly.

## Constraints and acceptance evidence

- Compare class and suite times with the same warm outputs, filters and concurrency. Count consumer builds avoided and account for every original distinguishing assertion. Separate cold TestKit startup from repeated work.
- Preserve real builds for Gradle task selection, artifact production, signing and cross-invocation handoffs where those interactions determine the result. Keep negative cases capable of catching the original defect. Do not substitute the optional composite rehearsal for routine coverage.

## Outcome

Stopped after reviewing all 33 scenarios at `105665ad`. No remaining invocation examined could be removed directly while preserving its distinguishing observation. Zero builds removed. The [functional suite](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/RootSelectivePublicationFunctionalTest.kt) remains unchanged. There was no candidate patch to time and no speedup established.

**Independent review** — The coordinating agent checked the missing assignment and ordinary release examples independently and agreed to keep both. The rest of the walkthrough is the investigating agent's assessment.

## Execution log

- 2026-12-23 — [Planning correction](../failure-log.md#tool-286-and-tool-287). TOOL-280 already removed 30 nested builds. Its 33-case measurements were 40.309 and 33.073 seconds. The concurrent sample below does not establish a regression.

- 2026-12-23 — In the six-suite concurrent rerun, Fingerprint functionalTest took 77.6 seconds. RootSelectivePublicationFunctionalTest accounted for 30.2 seconds across 33 cases. This is separate from Dashboard rehearsal scheduling.

- 2026-12-25 — Started with the [TOOL-280 build counts](../work_completed/TOOL-280-root-selective-publication-tests.md#execution-log) and [TOOL-281 retained interactions](../work_completed/TOOL-281-fingerprint-test-feedback.md#execution-log). Traced the remaining setup, failure, retry and consumer calls in source. The earlier timings include startup and concurrent work. They cannot price an individual deletion.

## Component map and test walkthrough

- **Planning.** The GitHub examples pass exported comparison evidence into another build. Missing and changed digests, draft releases and exhausted downloads have different diagnostics. A successful plan provides the file a later refusal must invalidate. Candidate and root override failures each require the right diagnostic before any tasks run. A snapshot skips release without a plan. In `an ordinary release leaves the planned candidate available to stage before tagging`, removing the ordinary release would hide accidental plan deletion. Listing tasks before staging protects another entry point.
- **Selection and staging.** In `missing assignment names the managed coordinate instead of using the uniform version`, a direct [publicationDependency](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/StageSelectivePublication.kt) call on a ProjectBuilder project could catch fallback to the root version. Only the existing consumer build checks that Gradle shows the missing coordinate when configuration fails. Other examples observe parallel upload order, a blocked tag after transitive failure with `--continue`, and advice when staging without a plan. Independent consumers resolve the retained BOM or the repaired plugin. Reading the producer's POM alone would miss failed resolution.
- **Input changes.** The resource and generator cases inspect the rebuilt JAR, module checksum and changed selection after refusing stale input without writes. Unreadable files, tree additions and removals exercise different Gradle inputs. Clean replay, strict opt-out after replanning, dependency script edits and source changes distinguish which guards survive when other inputs are absent or ignored.
- **Delivery and recovery.** Publishing before capture provides actual repository bytes and signatures. A replacement after planning tests a later check. Library-only, skipped and paused releases differ in which writes can happen. Central and Portal retries distinguish lost replies, delayed reads, rejected requests and conflicting bytes. Replay and the next plan check for repeated uploads and retained versions respectively. The signed examples distinguish missing marker proof, an untrusted producer with delivery verification disabled and regenerated signatures after interruption. A refusal alone cannot show that prior proof was revoked or that a resumed upload preserved the staged platform.
