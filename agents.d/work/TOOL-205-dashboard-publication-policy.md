# TOOL-205 — Assess retaining unchanged Dashboard plugin versions

**Work card protocol: 7**

## Goal

Give RoB a documented basis for deciding whether Dashboard should advance on every stable release or retain a verified earlier Plugin Portal version when unchanged. Preserve consumers' ability to find and apply the plugin and operators' ability to retry delivery. Adoption remains RoB's decision.

## Flow

1. On a stable release, [version generation](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/GeneratePublicationVersions.kt) assigns Dashboard the candidate version separately from the six Tools plugins.
2. The [release workflow](../../.github/workflows/main.yml) archives a versioned Dashboard JAR and [distribution](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/Distribution.kt) stages it for independent Portal delivery.
3. Trace how consumers choose a version and how an operator retries from a tag. Identify where either path assumes the release version or a local copy of the JAR.

## Constraints and acceptance evidence

- Compare the published JAR digests with the plugin metadata, runtime dependencies and documented version conventions. Identify changes that could matter to consumers even with identical JARs.
- Compare both policies for an unrelated release, two consecutive skips, a Dashboard implementation or metadata change and a failed prior delivery. Show which version a consumer could resolve, which tag supplies retry evidence and what would block unsafe reuse. Distinguish GitHub assets, delivery status and public availability.
- Weigh avoided Portal submissions against compatibility and verification costs. Use existing release records and a local resolution probe where needed. No publication or policy change is part of this assessment.

## Plan

1. Trace current version assumptions from the [Dashboard guide](../../tools-plugins/dashboard-test-summary/README.md) through release records and staging. Check for consumers pinning Dashboard alongside Tools.
2. Record findings, limits and viable choices in the [release playbook](../context/GITHUB_ACTIONS_PLAYBOOK.md). Identify any implementation work contingent on RoB's choice.

## Execution log

- 2026-12-21 — GitHub reported the same Dashboard JAR SHA-256 across all nine releases from [5.13.0](https://github.com/robertfmurdock/ze-great-tools/releases/tag/5.13.0) through [5.18.2](https://github.com/robertfmurdock/ze-great-tools/releases/tag/5.18.2). Each had a successful Dashboard distribution status. This establishes repeated identical JARs. It leaves the consumer impact of skipping a version open.
