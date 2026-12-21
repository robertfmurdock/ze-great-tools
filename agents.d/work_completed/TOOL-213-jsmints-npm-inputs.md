# TOOL-213 — Trace shared npm version changes through Jsmints fingerprints

**Work card protocol: 7**

## Goal

Give Kotlin/JS users a worked comparison in the [Fingerprint dogfooding log](../fingerprint-dogfooding.md). Can existing outputs distinguish production npm changes from test-only changes in one shared catalog, and can maintainers identify the affected consumer? Use the result to decide whether any extra input or diagnostic support is warranted.

## Flow

At `../jsmints` revision `afb9729d`, edit a single dependency in `libraries/dependency-bom/package.json`. The JS convention and `NpmDependencies.kt` resolve names for individual source sets. Independently, `plugins/plugins/build.gradle.kts` filters selected versions into `PluginVersions.kt` through `copyTemplates`. Run root `aggregateFingerprints` at a fixed release version, then [compare project fingerprints](../../tools/fingerprint-plugin/README.md) with a saved baseline. Trace each result back to generated files and delivered bytes.

## Constraints and acceptance evidence

- Change `@testing-library/user-event` alone. Inspect the embedded package manifest in the user-event JS KLIB and the owning project row. Check whether a changed npm range appears as an artifact change even without a compile classpath change.
- Change `npm-check-updates` alone. Check the generated constant and plugin JAR in the other included build. Hold the embedded BOM version fixed to avoid attributing a version change to npm.
- Use `jszip` in Playwright's custom test source set as a control after checking other uses. Explain any production difference. Hashing the whole JSON file would also capture unrelated test edits.
- Run each probe independently with the same Tools plugin in all participating builds. Compare incremental and clean outcomes, separating required lockfile updates from the catalog edit. Record project classification, aggregate match and actual artifact differences. A changed archive alone does not identify the npm entry.

## Outcome

The [worked comparison and consumer trace](../fingerprint-dogfooding.md#jsmints-shared-npm-versions) show how to identify the library KLIB and plugin JAR from project rows, then confirm the npm key from their contents or generated source. Both production edits changed the aggregate. The jszip edit reached the custom test manifest alone. No missed production change warranted a follow-up. Input policy remains open.

## Execution log

- The local `user-event-testing-library-js.klib` contains `@testing-library/user-event` at `^14.6.15`. The saved aggregate log includes the KLIB and generated `PluginVersions.kt`. These observations establish plausible coverage paths, pending controlled edits.
- 2026-12-21 — The pinned plugin produced no project TSV. Used Tools `d17f764c` throughout the comparison with the original selection. Reviewed the three declarations against generated manifests, source, extracted archive differences and project rows. Clean and incremental outputs agreed and restoration recovered the baseline without lock edits. No build or test changes. Installation and publication were outside this comparison.
