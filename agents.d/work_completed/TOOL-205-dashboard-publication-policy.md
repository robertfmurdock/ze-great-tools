# TOOL-205 — Assess retaining unchanged Dashboard plugin versions

**Work card protocol: 7**

## Goal

Give RoB a documented basis for deciding whether Dashboard should advance on every stable release or retain a verified earlier Plugin Portal version when unchanged. Preserve consumers' ability to find and apply the plugin and operators' ability to retry delivery. Adoption remains RoB's decision.

## Flow

1. On a stable release, [version generation](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/GeneratePublicationVersions.kt) assigns Dashboard the candidate version separately from the six Tools plugins.
2. The [release workflow](../../.github/workflows/main.yml) archives a versioned Dashboard JAR and [distribution](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/Distribution.kt) stages it for independent Portal delivery.
3. Consumers pin the recorded plugin version. Operators retry from its origin tag. The [policy assessment](../context/GITHUB_ACTIONS_PLAYBOOK.md#dashboard-version-policy-assessment) compares both paths when versions diverge.

## Constraints and acceptance evidence

- Compare the published JAR digests with the plugin metadata, runtime dependencies and documented version conventions. Identify changes that could matter to consumers even with identical JARs.
- Compare both policies for an unrelated release, two consecutive skips, a Dashboard implementation or metadata change and a failed prior delivery. Show which version a consumer could resolve, which tag supplies retry evidence and what would block unsafe reuse. Distinguish GitHub assets, delivery status and public availability.
- Weigh avoided Portal submissions against compatibility and verification costs. Use existing release records and a local resolution probe where needed. No publication or policy change is part of this assessment.

## Outcome

The [release playbook](../context/GITHUB_ACTIONS_PLAYBOOK.md#dashboard-version-policy-assessment) documents up to eight avoidable submissions, the missing-marker risk for tag-based consumers and the verification needed across skips. RoB's adoption decision remains open. No delivery changes authorized or made.

## Execution log

- 2026-12-21 — GitHub reported the same Dashboard JAR SHA-256 across all nine releases from [5.13.0](https://github.com/robertfmurdock/ze-great-tools/releases/tag/5.13.0) through [5.18.2](https://github.com/robertfmurdock/ze-great-tools/releases/tag/5.18.2). Each had a successful Dashboard distribution status. This establishes repeated identical JARs. It leaves the consumer impact of skipping a version open.
- 2026-12-21 — Public marker and implementation comparisons and a standalone consumer confirmed that older pins remain usable in the sampled environment. Local catalogs use separate pins. Neither observation rules out consumers deriving Dashboard from a tag.

## Component map and evidence walkthrough

1. Version assignment — `releaseVersions` adds Dashboard at the current version. [PublicationVersions](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PublicationVersions.kt) renders the plugin request and TSV origin. The 5.18.2 record shows independent Tools pins alongside selected Dashboard.
2. Delivery — The [root build](../../build.gradle.kts) attaches the versioned JAR. `stageRelease` checks HEAD and fetches that tag's record and JAR. The [included build](../../tools-plugins/build.gradle.kts) selects stable publishers and emits Dashboard success after delivery. The [plugin build](../../tools-plugins/dashboard-test-summary/build.gradle.kts) compares staged and locally built bytes before upload. This explains why a retained row alone cannot skip delivery or redirect a retry.
3. Consumer and retry — Compared the [install instructions](../../tools-plugins/dashboard-test-summary/README.md#install) and local catalogs with Portal responses for all nine tags. The standalone probe initially rejected missing XML, then reported one pass with a registered report at each of three pins. The playbook distinguishes observations from hypothetical skips and failed delivery. No live retry or publication was attempted.

Whole-change review traced both documents against the release graph and consumer evidence. No code or tests changed. No incoming card links required repair.
