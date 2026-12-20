# TOOL-180 — Defer detailed release fingerprint comparisons until a mismatch

**Work card protocol: 6**

## Goal

Let unchanged builds skip downloading and comparing previous project and Maven inventories. Keep the same snapshot decision, mismatch diagnostics and selective release safeguards. [TOOL-160](../work_completed/TOOL-160-assess-fingerprint.md#which-evidence-earns-its-place) proposed this simplification and [TOOL-171](../work_completed/TOOL-171-fingerprint-maven-publications.md) brought Maven files into the aggregate.

## Flow

1. Today the [Build job](../../.github/workflows/main.yml) downloads the previous digest, both fingerprint TSVs and the publication version record before running three comparisons. Only [compareAggregateFingerprints](../../build.gradle.kts) exports a match to Tagger.
2. With a previous release, fetch the digest first. Run the aggregate comparison at that release’s version with the same targets. Generating the current digest still requires current production inputs and the Tools inventory.
3. On a match, pass the existing snapshot override to Tagger. Skip both prior fingerprint TSV downloads and both detailed comparisons. On a mismatch, fetch the reports and show the project, Maven and manifest differences even if Tagger subsequently chooses a snapshot.
4. Before stable publication, make the prior Maven inventory available to comparePreviewInputs and the version record to generatePublicationVersions. Reuse staged files. Preserve preview, delivery history checks and the uniform candidate evidence saved for the next release.

## Constraints and acceptance evidence

- Compare before and after workflow traces with the same saved release and unchanged sources. Verify the download requests, executed Gradle tasks, exported match and Tagger result. Count any extra Gradle invocations on a mismatch. Skipping report work alone does not establish a wall-clock speedup.
- At a fixed version, repeat the TOOL-171 POM edit and CLI help edit separately. Require no snapshot override and the same useful diagnostics for each. A failed optional report download must leave the other diagnostics and version decision available.
- Exercise a missing previous digest and failed current producer. Neither may export a match. Distinguish unavailable evidence from a confirmed first release. Preserve first-release handling and Tagger’s normal version rules.
- Rehearse full and planned stable paths with isolated fixtures using the [release checks](../context/GITHUB_ACTIONS_PLAYBOOK.md#release-checks). Verify unchanged assignments for identical inputs, existing fallback for unusable records and blocked retention for unknown delivery history. No uploads required.

## Plan

1. Trace the prior files each job step consumes, including snapshot and paused releases. Establish whether publication-versions.tsv can also wait for a stable candidate. Keep its current timing if an earlier consumer needs it.
2. Change staging and comparison together, then verify both the saved work on matches and the downstream behavior above. Keep standalone comparison tasks and release assets available.

## Execution log

- 2026-12-20 — RoB requested one follow-up for deferred downloads and comparisons. The aggregate already owns the snapshot override. Stable preview has its own comparison, so skipping diagnostic output must not deprive it of the previous inventory.
