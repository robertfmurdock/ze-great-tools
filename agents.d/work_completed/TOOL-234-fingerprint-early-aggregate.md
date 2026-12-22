# TOOL-234 — Preserve included production inputs after early aggregate realization

**Work card protocol: 7**

## Goal

Keep a composite release from silently ignoring production changes when another plugin realizes aggregateFingerprints before the caller selects included builds.

## Flow

Configure the root plugin, realize tasks, then add lib to includedBuilds. Request :aggregateFingerprints. The project report should include lib and its selected api project, and a production edit there should change the digest even with Maven omitted.

## Constraints and acceptance evidence

Keep included producer dependencies, independent Maven selection, isolation and configuration cache reuse. Compare early and ordinary realization. Verify a production-only edit and an excluded project control.

## Defect escape

The original composite test realized only the Maven generators. Realizing all tasks and asserting exact included project rows exposes both a missing build and an extra project.

## Outcome and component map

[Composite users](../../tools/fingerprint-plugin/README.md#include-maven-files-in-the-aggregate-digest) can select builds after aggregate realization. In [FingerprintPlugin](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/FingerprintPlugin.kt), addIncludedBuilds maps the selection to each included build’s digest and two manifests, all built by :generateFingerprint. At each build root, addSelectedProjectInputs resolves the selected project indexes lazily. The existing ownership and file inputs feed the project report and digest. Maven keeps its own selection.

## Test walkthrough

- [early aggregate realization keeps only selected production changes in the digest without Maven](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/FingerprintAggregateFunctionalTest.kt#L13) compares ordinary and early :aggregateFingerprints under isolation. Editing other leaves the digest unchanged. Editing api changes it on cache reuse.
- [after early task realization a selected included POM changes the digest but not the project report](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/PublicationFingerprintFunctionalTest.kt#L239) realizes all tasks before both selections. Only lib and api appear for the included build. Changing the selected alias POM changes the digest while preserving those rows and the exact inventory selection.

## Execution log

- 2026-12-21 — [TOOL-233](TOOL-233-fingerprint-maven-convention.md), Gradle 9.9.4. Replacing both early generator lookups with tasks.all { } left only app in production while Maven still included :lib :api alias. Selecting builds before aggregate realization worked.
- 2026-12-21 — Reproduced app alone with tasks.all and with only the root aggregate realized early. Deferring includedBuilds restored lib but exposed :other under tasks.all. Deferring the root’s includedProjects selection removed it. TestMints and Gradle wiring review confirmed both failures have observable checks and producer dependencies remain attached. The production edit sequence took 1.28 s in the module suite alongside 1.49 s for the isolated hash comparison.
