# TOOL-214 — Verify a producer fix for Jsmints runner KLIB relocation

**Work card protocol: 7**

## Goal

Give Jsmints maintainers a reproducible producer-side remedy or a bounded explanation of what prevents one in the [Fingerprint log](../fingerprint-dogfooding.md#jsmints-wdio-executable). Keep Fingerprint's exact file comparison intact. Adoption belongs to Jsmints.

## Flow

At Jsmints `afb9729d`, the runner's Kotlin/JS compilation embeds checkout paths in IR. The JS KLIB feeds both the project digest and Maven inventory. Gradle also records its size and checksums in module metadata. [TOOL-212](../work_completed/TOOL-212-jsmints-wdio-executable.md) isolated these differences while both executable classifiers remained stable.

## Constraints and acceptance evidence

Use disposable copies and the [same controls](../fingerprint-dogfooding.md#reproduce-the-runner-comparison). Check decompressed IR for checkout paths, then compare raw KLIBs, both TSVs, executable entries and the opted-in aggregate across fresh locations. Keep a real runner source edit detectable. Do not generalize from this module to the whole release.

## Plan

1. Check the JS convention and probe the [relative path approach](../work_completed/TOOL-172-reproducible-cli-klibs.md) on the runner compile task in scratch copies.
2. Trace any remaining differences, record the smallest working configuration and its limits, or identify the unresolved producer behavior.
