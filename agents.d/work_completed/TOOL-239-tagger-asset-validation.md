# TOOL-239 — Catch missing required GitHub assets before Tagger creates a tag or draft

**Work card protocol: 7**

## Goal

Give Gradle release owners a verified way to catch missing required GitHub assets before remote writes when the assets can be built before tagging. Deliver the working configuration and recovery steps in the [Tagger guide](../../tools/tagger-plugin/README.md). If supported use exposes an avoidable late failure that existing wiring cannot prevent, deliver a compatible remedy here. Preserve ordinary successful releases, snapshots and caller-owned best-effort uploads.

## Flow and component map

1. A release owner follows the [guide](../../tools/tagger-plugin/README.md#required-github-assets) to calculate a stable version and build the required files. An explicit path preserves a missing entry. `builtBy` selects its producer.
2. [TaggerPlugin](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/TaggerPlugin.kt) schedules assembly and tag for release. Only upload depends on [validation](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/tagger/ValidateGithubReleaseAssets.kt) by default. The caller can require that same existence check before tag, as [Tools does](../../build.gradle.kts#L342-L353), or before GitHub creation when the producer needs the tag.
3. GitHub finalizers create, [upload missing names](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/tagger/GithubReleaseUploadArguments.kt) and publish a draft. Resume against the verified original version after a late failure. See [handoff](../selective-publication-ideas.md#required-draft).

## Outcome

Delivered caller wiring and recovery in the guide. Existing dependencies cover the observed gap without an API or default change. Best-effort uploads stay caller-owned. No breaking switch approved for [TOOL-156](../work/TOOL-156-january-major-removals.md).

## Execution log

- 2026-12-21 — TestMints' stable dry run placed validation after tag and draft creation. Its four generated assets validated successfully. No missing-asset failure was observed.
- 2026-12-22 — The dry run alone cannot establish harm. Close on a usable release path with observed remote state and recovery.
- 2026-12-22 — TestMints `af213ca5` declares two explicit aggregate paths built by aggregateFingerprints. The earlier four-file probe extended that setup. Compared with 5.11.0, current Tagger retains the validation edges but adds tag options including push scope and lists remote assets once with literal name matching and local basename deduplication. Only the current build was exercised here.

## Test walkthrough

Disposable Gradle 9.9.4 consumer using the plugin JAR and runtime JARs built from `bf8b5d3a`, clean tracking main clones, annotated 1.0.0 baseline and patch commits. Separate local bare remotes and stateful gh recorder. Observations cover actual Git refs and requested operations, excluding live service behavior, permissions and registry publication.

- **Calculate and build.** Calculation returned 1.0.1. Producer failure stopped build (exit 1, baseline only, no gh). A producer declaring report.txt but returning successfully without writing it passed build (0). Complete build and release (0) added 1.0.1 and requested one draft create, upload and publish edit.
- **Release without early validation.** After the omission, tag, release and githubRelease ran before validation named the missing path (exit 1). Remote 1.0.1 remained. Recorder saw view and create, no upload or edit. Immediate publication omitted the draft flag, leaving a public release in the simulation. A fresh clone of the draft case returned 1.0.1-SNAPSHOT / NO_NEW_VERSION.
- **Guide retry.** With the exact snippet, the omitted file failed validation (1) before tag, only 1.0.0 remained and gh was silent. A fresh clone recalculated 1.0.1. Restoring the producer input, building and releasing (all 0) validated before tagging. Remote 1.0.1 peeled to main. Views preceded one create --draft, one report.txt upload and one edit --draft=false. Removing the dependency reproduces the late failure above.
- **Compatibility.** Gated direct tag also rejected omission. Release selected a producer outside assemble. Direct publication rejected omission and succeeded with complete output without edit. Empty assets skipped upload but published the draft. Disabled GitHub allowed stable tagging without gh. Snapshot release left baseline and no gh, though assembly still ran. Injecting an unconditional plugin-equivalent tag dependency stopped omission too, but selected a producer even for disabled GitHub on standalone tag and cycled when the producer depended on tag. The stable/enabled guard avoids extra standalone work. Select the gate by producer prerequisites.
- **Late recovery.** Moving validation to githubRelease with a tag-dependent producer left only the new tag on failure (1, no gh). Fresh calculation yielded a snapshot. A draft-dependent producer cycled there. With ordinary upload validation it left the tag and draft (1). In fresh clones, after restoring output, githubReleasePublish at the original 1.0.1 succeeded (0), creating only when absent, uploading once and publishing once. Direct githubReleaseUpload reused the simulated public release (0) where uploads were allowed.

Review traced the final guide through producer selection, task dependencies and recorder state. Rehearsing the snippet alone exposed the need to include releaseBranch. Repeated with it set. IDEA formatting, inspections and checkMarkdownLinks passed. No production, test suite or CI changes.
