# TOOL-211 — Reconcile Jsmints release files with Fingerprint coverage

**Work card protocol: 7**

## Goal

Give the Jsmints maintainer a reproducible coverage map and candidate configuration in the [Fingerprint dogfooding log](../fingerprint-dogfooding.md). Can the current Tools plugin distinguish changes to each intended Maven deliverable before Tagger forces a snapshot? The maintainer owns adoption and release policy.

## Flow

At `../jsmints` revision `afb9729d`, all three participating catalogs pin 5.11.1. `.github/workflows/main.yml` compares the root digest at the previous version, passes the match to `calculateVersion`, then builds and saves evidence at the calculated version. Root `fingerprintConfig` selects `libraries` and `plugins`. Compare that control with a scratch consumer using the same current plugin across all three builds, explicit publication coverage and the [inventory wired into the aggregate](../../tools/fingerprint-plugin/README.md).

## Constraints and acceptance evidence

- Derive expected owners and file roles from both included builds' publish graphs and enabled tasks. Root `MavenReleasesPaused` can suppress stable publication before 2027-01-01 UTC. Distinguish that gate from intended coverage. Use local generation and dry runs only. Record Portal delivery and Portal-only metadata separately from Maven evidence.
- Reconcile `libraries/build.gradle.kts`'s ten selected projects with `wrapper-processor` (consumed by the wrapper plugin), `jsmints-bom`, and `dependency-bom`. Check both plugin-test projects and the browser fixture stay outside production evidence. Account for the plugins implementation and six markers, including POM-only roles.
- At fixed version and targets, isolate a wrapper processor source edit, a BOM constraint edit and a marker POM edit. Record which project rows, publication roles and aggregate decision change, with a test-only edit as control. Check a missing or ambiguous owner explicitly even when a manifest says complete.
- Compare like-for-like baselines per configuration. Document first-run behavior with only an old digest and log. A changed plugin or added inventory alone can invalidate a baseline.

## Outcome

[Reproduction and results](../fingerprint-dogfooding.md#jsmints-maven-coverage) cover 137 of 140 intended files with a working subset. Exact coverage needs [within-project selection](TOOL-210-select-maven-publications.md). The maintainer retains the adoption decision.

## Execution log

- The processor convention applies publishing to both processors. Only `minreact-processor` appears in the library allowlist. The project selector already supports a separate publication set. The impact on a real comparison remains unmeasured.
- 2026-12-21 — Tools `3b13b178` in disposable Jsmints copies exposed eleven extra files from disabled publications. The complete header survived a coordinate collision that blocked aggregation and self-comparison. Excluding dependency-bom lost its three intended files. No consumer or plugin change shipped.

## Closeout review

- **Release graph** — To check whether Tagger can rely on a match, traced the [root gate and included publish tasks](../fingerprint-dogfooding.md#establish-the-expected-files) through task enablement, attached artifacts and descriptor producers. Reconciled the resulting 31 Maven owners against both inventories. Portal delivery and uploads remain untested.
- **Selection** — [The candidate](../fingerprint-dogfooding.md#reproduce-the-selection) preserves production selection and connects the generated inventory to the root digest. Reviewed the simpler all-thirteen selection against the ambiguous owner failure. Neither project selection nor a successful generation alone proves coverage.
- **Comparison** — [The edit matrix](../fingerprint-dogfooding.md#compare-one-edit-at-a-time) follows the workflow match through the two baselines, project rows and file roles. Only the opted-in aggregate distinguished all three release edits. Test and tag controls matched. Checked the log against saved outputs and separated migration differences from isolated edits. No maintained tests or build changes. [TOOL-212](../work_completed/TOOL-212-jsmints-wdio-executable.md) separately investigates runner reproducibility.
