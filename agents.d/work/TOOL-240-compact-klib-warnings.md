# TOOL-240 — Reduce repeated KLIB checkout-path advice

**Work card protocol: 7**

## Goal

Let a maintainer find every affected KLIB in ordinary Gradle output without reading the same remediation paragraph for every target. Preserve the [first-build diagnostic](../work_completed/TOOL-215-klib-checkout-path-warning.md) and the existing fingerprint results.

## Flow

1. Run `aggregateFingerprints` or `generatePublicationFingerprints` with multiple affected artifacts. The [shared warning service](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/KlibWarnings.kt) already inspects each file once. Distinct files still repeat the full advice.
2. Keep each affected build, project, basename and archive member identifiable. Give the relocation explanation, relative-path suggestion and source-map caution once per reporting build. Prefer a compact first warning and short subsequent findings if that avoids buffering or losing warnings on failure.
3. Verify a maintainer can follow the [existing guide](../../tools/fingerprint-plugin/README.md#investigate-a-klib-checkout-path-warning) from both a single finding and a large build log.

## Constraints and acceptance evidence

- Show before/after output and count repeated advice on a representative multi-target build. Preserve useful single-hit output, silence with no hits, distinct files with the same basename and deduplication when both routes select one file. Check parallel execution and included builds without assuming task order.
- Keep diagnostics visible at ordinary warning level. No absolute checkout paths, new scanning, extra producer tasks, changed compiler settings or release gates. Compare digest and reports for identical inputs. Preserve cache and failure behavior. A path hit alone does not establish a reproducibility defect.
- Use a small regression fixture for routine checks. The [TestMints observation](../fingerprint-dogfooding.md#covering-the-release-graph) sets the scale. No external checkout or client migration required.

## Plan

1. Exercise repeated advice through the existing generation routes, compact it at the shared reporting boundary and verify the large-log and single-file cases together.

## Execution log

- 2026-12-21 — A disposable TestMints build emitted 80 distinct findings with the same advice. The problem is repetition across valid findings, not duplicate inspection.
