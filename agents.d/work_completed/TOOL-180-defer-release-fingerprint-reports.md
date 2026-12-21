# TOOL-180 — Defer detailed release fingerprint comparisons until a mismatch

**Work card protocol: 6**

## Goal

Let unchanged builds skip downloading and comparing previous project and Maven inventories. Keep the same snapshot decision, mismatch diagnostics and selective release safeguards. [TOOL-160](../work_completed/TOOL-160-assess-fingerprint.md#which-evidence-earns-its-place) proposed this simplification and [TOOL-171](../work_completed/TOOL-171-fingerprint-maven-publications.md) brought Maven files into the aggregate.

## Flow

1. The [Build job](../../.github/workflows/main.yml) resolves the previous version. Only a null result with no tags confirms a first release. An uncertain lookup leaves the absence flag unset.
2. With a previous release, fetch the digest first. Run the aggregate comparison at that release’s version with the same targets. Generating the current digest still requires current production inputs and the Tools inventory.
3. On a match, pass the existing snapshot override to Tagger. Skip both prior fingerprint TSV downloads and both detailed comparisons. On a mismatch, fetch the reports and show the project, Maven and manifest differences even if Tagger subsequently chooses a snapshot.
4. Before stable publication, make the prior Maven inventory available to comparePreviewInputs and the version record to generatePublicationVersions. Reuse staged files. Preserve preview, delivery history checks and the uniform candidate evidence saved for the next release.

## Constraints and acceptance evidence

- Compare before and after workflow traces with the same saved release and unchanged sources. Verify the download requests, executed Gradle tasks, exported match and Tagger result. Count any extra Gradle invocations on a mismatch. Skipping report work alone does not establish a wall-clock speedup.
- At a fixed version, repeat the TOOL-171 POM edit and CLI help edit separately. Require no snapshot override and the same useful diagnostics for each. A failed optional report download must leave the other diagnostics and version decision available.
- Exercise a missing previous digest and failed current producer. Neither may export a match. Distinguish unavailable evidence from a confirmed first release. Preserve first-release handling and Tagger’s normal version rules.
- Rehearse full and planned stable paths with isolated fixtures using the [release checks](../context/GITHUB_ACTIONS_PLAYBOOK.md#release-checks). Verify unchanged assignments for identical inputs, existing fallback for unusable records and blocked retention for unknown delivery history. No uploads required.

## Outcome

Matches skip three TSV requests and two comparison tasks. Without a match, one extra Gradle invocation runs both reports together after GitHub stages their inputs. No wall-clock claim.

### Component map and verification walkthrough

1. Replayed the [Build steps](../../.github/workflows/main.yml) locally before and after the change against the same saved 5.15.1 default-target assets from a 9e2fa340 archive. Parsed YAML, substituted local copies for gh downloads, applied step conditions locally and ran Gradle with task logging and no scan. Tagger used the original checkout. With simulated null lookup, only the empty tag list exported first-release. Preview with that flag selected full publication.
2. Before, all four downloads and three comparisons ran. After, only the digest was requested and only [aggregate comparison](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/CompareAggregateFingerprintsTask.kt) ran among the comparisons. Both exported FINGERPRINT_MATCHES_PREVIOUS=true via the [root build](../../build.gradle.kts) and Tagger returned 5.16.0-SNAPSHOT. Missing digest and a missing plugin POM with its generator excluded failed before export. Neither asserted first release.
3. Changing Fingerprint pom.description at 5.15.1 reported both changed POMs. With a failed project download, the missing baseline diagnostic accompanied both POM changes. A separate Tagger help edit identified CalculateVersion.kt and changed CLI artifacts in project and manifest output with all 50 Maven coordinates unchanged. Each mismatch ran both comparisons and requested the manifest before Tagger chose a snapshot without the override.
4. Snapshot release dry run omitted version generation. Stable staging reused the Maven TSV and downloaded the record before listing and [preview](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PreviewPublication.kt). In an isolated copy with the pause expired, supplied local listing and distribution.tsv instead of stageDistributionHistory. Both 5.16.0 releaseAndDistribute dry runs passed. Full selected 57 entries. Planned retained 56 and selected Dashboard, identical to the paused default record. Its plan matched the original fixture byte for byte. Saved candidate inventory remained uniformly 5.16.0. Empty history blocked retention and an invalid record gave a full plan.

## Execution log

- 2026-12-20 — RoB requested one follow-up for deferred downloads and comparisons. The aggregate already owns the snapshot override. Stable preview has its own comparison, so skipping diagnostic output must not deprive it of the previous inventory.
- 2026-12-20 — Workflow-only change. Gradle and TestMints review traced staging failures through the existing tasks and checked actual exports and assignments. Combining comparisons in one graph would require fetching prior reports before knowing the match or moving GitHub retrieval into Gradle. Separate optional downloads preserve the other report on failure. No hosted Actions run or uploads.
