# TOOL-240 — Reduce repeated KLIB checkout-path advice

**Work card protocol: 7**

## Goal

Let a maintainer find every affected KLIB in ordinary Gradle output without reading the same remediation paragraph for every target. Preserve the [first-build diagnostic](../work_completed/TOOL-215-klib-checkout-path-warning.md) and the existing fingerprint results.

## Flow

1. Run `aggregateFingerprints` or `generatePublicationFingerprints`. The [project task](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/FingerprintTask.kt) and [Maven file index](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationFingerprintsTask.kt) pass producer files and owner lookups to the same build service.
2. The [shared warning service](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/KlibWarnings.kt) filters repeated files and inspects distinct files concurrently. Only reporting is synchronized. The first hit carries advice and each later hit names the build, project, basename and member immediately. Each included build has its own service.

## Constraints and acceptance evidence

- Show before/after output and count repeated advice on a representative multi-target build. Preserve useful single-hit output, silence with no hits, distinct files with the same basename and deduplication when both routes select one file. Check parallel execution and included builds without assuming task order.
- Keep diagnostics visible at ordinary warning level. No absolute checkout paths, new scanning, extra producer tasks, changed compiler settings or release gates. Compare digest and reports for identical inputs. Preserve cache and failure behavior. A path hit alone does not establish a reproducibility defect.
- Use a small regression fixture for routine checks. The [TestMints observation](../fingerprint-dogfooding.md#covering-the-release-graph) sets the scale. No external checkout or client migration required.

## Outcome

Each reporting build gives the [investigation guidance](../../tools/fingerprint-plugin/README.md#investigate-a-klib-checkout-path-warning) once. Search for `KLIB checkout path` to find all affected artifacts. A later finding before and after the change:

```text
KLIB checkout path in multi : target1.klib (default/ir/strings.knt). Moving the checkout may change the bytes. Investigate -Xklib-relative-path-base and check source-map resolution if adopted.
KLIB checkout path in multi : target1.klib (default/ir/strings.knt).
```

## Execution log

- 2026-12-21 — A disposable TestMints build emitted 80 distinct findings with the same advice. The problem is repetition across valid findings, not duplicate inspection.

- 2026-12-22 — Disposable parallel Gradle fixture with 40 synthetic KLIBs per JS and Wasm project, both generation routes and two included builds. Main build retained 80 findings, advice fell from 80 to 1. Single-hit build retained full advice and relative-path build stayed silent. All 19 fingerprint digests, manifests and TSVs matched byte for byte. Direct task additions bypass the project index and can show the root owner. A separate Maven run identified all 40 matching basenames under both `:js` and `:wasm` with one advice paragraph. Configuration cache reuse with all tasks up to date was silent. An intentional downstream failure left all 80 findings visible.

## Test walkthrough and review

- Generation → shared warning service. [KlibWarningFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/KlibWarningFunctionalTest.kt), `parallel project and Maven routes name each producer once and give advice once per build`, runs both tasks with one shared producer, two exclusive producers and a dependency. The old assertion required repeated advice. The revised count failed at three before the change. Removing only the exact advice suffix and comparing sorted lines catches lost or duplicate producers, owner changes, leaked paths and dependency noise regardless of task order.
- TestMints and production review retained one TestKit invocation and the existing Gradle service lifetime. No changes to scanner, task wiring, inputs or outputs. Immediate logging avoids a build completion dependency.
