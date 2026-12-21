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

## Plan

1. Reconcile the control and candidate against the release graph in disposable copies. Record versions, commands and exact missing or extra files. Investigate [within-project selection](TOOL-210-select-maven-publications.md) only where needed. Report partial coverage if blocked.
2. Publish the local reproduction and smallest working configuration or remaining limits in the log. Separate consumer wiring from plugin gaps and link distinct follow-ups. Leave Jsmints CI unchanged.

## Execution log

- The processor convention applies publishing to both processors. Only `minreact-processor` appears in the library allowlist. The project selector already supports a separate publication set. The impact on a real comparison remains unmeasured.
