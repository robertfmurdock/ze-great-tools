# TOOL-214 — Verify a producer fix for Jsmints runner KLIB relocation

**Work card protocol: 7**

## Goal

Give Jsmints maintainers a reproducible producer-side remedy or a bounded explanation of what prevents one in the [Fingerprint log](../fingerprint-dogfooding.md#jsmints-wdio-executable). Keep Fingerprint's exact file comparison intact. Adoption belongs to Jsmints.

## Flow

At Jsmints `afb9729d`, the runner's Kotlin/JS compilation embeds checkout paths in IR. The JS KLIB feeds both the project digest and Maven inventory. Gradle also records its size and checksums in module metadata. [TOOL-212](../work_completed/TOOL-212-jsmints-wdio-executable.md) isolated these differences while both executable classifiers remained stable.

## Constraints and acceptance evidence

Use disposable copies and the [same controls](../fingerprint-dogfooding.md#reproduce-the-runner-comparison). Check decompressed IR for checkout paths, then compare raw KLIBs, both TSVs, executable entries and the opted-in aggregate across fresh locations. Keep a real runner source edit detectable. Do not generalize from this module to the whole release.

## Outcome

[Runner reproduction and evidence](../fingerprint-dogfooding.md#make-the-runner-klib-relocatable) show that setting the runner project directory as the main JS compilation’s KLIB path base removed the relocation difference. The production linker also changed source-map paths. Jsmints owns the debugger compatibility assessment and adoption decision.

## Execution log

- 2026-12-21 — Reviewed the JS convention and scoped the option through the main compilation provider in disposable copies. Checked decompressed IR, raw artifacts, both TSVs and the opted-in aggregate across locations, then traced a Main.kt edit through both packaged JS entries and verified restoration. Compared the source map with TOOL-212’s control. No maintained build, test or Fingerprint changes.
