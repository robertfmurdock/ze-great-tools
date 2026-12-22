# TOOL-249 — Release a composite from one root opt-in

**Work card protocol: 7**

## Goal

Give a v6 consumer a documented root declaration and two Gradle requests for selective release. Deliver the working integration and fix gaps in the caller path. TestMints is a disposable consumer until v6.

Design for v6. Incubate as a compatible opt-in under [TOOL-156](TOOL-156-january-major-removals.md#compatible-additions). No change to ordinary publication defaults.

## Flow

1. Start from the [existing release workflow](../selective-publication-ideas.md#testmints-release-rehearsal). Keep the build list and producer declarations. Target this shape, with final spelling owned by the implementation.

```kotlin
fingerprintConfig {
    includedBuilds = listOf("libraries", "plugins")
    selectivePublication {
        enabled = true
        baseline = githubReleases()
    }
}
```

2. `./gradlew planSelectivePublication` uses the trusted previous release and candidate version from existing release policy. Show exactly how these reach Gradle.
3. `./gradlew release` consumes that plan, stages in dependency order and delivers under existing gates. The next clean workspace reuses the delivered record without manual state transfer.

## Constraints and acceptance evidence

- Count all Gradle invocations including version calculation, checks and nested processes. The two requests cover selective planning and release. Leave independent CI verification visible. Combining both requests is optional only if assignments are available before configuration.
- Once, use the packaged plugin on a disposable full TestMints composite at af213ca with the [declared plugin platform](../../docs/fingerprint-plugin-bom.md). Audit actual coverage, including the umbrella BOM and both plugins. At a stable checkout path exercise a processor edit, an unrelated Minspy edit and unchanged replay. Verify resolved versions from a separate consumer and zero replay uploads.
- Compare complete before/after customer edits, including conventions and CI. No handwritten version maps, stage ordering, TSV handling or recovery scripts. Use local destinations and simulated hosted services. Leave the sibling checkout untouched.
- Keep relocation diagnostics, a live release and actual TestMints adoption outside acceptance. Reuse focused failure evidence from the owning features.

## Plan

1. Next integrate the [portable record](../work_completed/TOOL-243-selective-release-record.md) into release policy. Use `selectiveComparisonVersion` separately from the previous tag. The [local workflow](../../docs/fingerprint-plugin-bom.md#carry-a-release-into-the-next-plan) requires a trusted record and a populated repository.
2. Reuse [root staging](../work_completed/TOOL-246-root-selective-publication.md) and [version references](../work_completed/TOOL-245-selective-version-references.md). Replace manual handoffs as [baseline retrieval](../work_completed/TOOL-247-verified-release-baseline.md) and [delivery](../work_completed/TOOL-248-selective-release-delivery.md) become callable. Full replay requires those capabilities because it must consume the preceding delivery.
3. Deliver the runnable consumer guide and verify the complete path. Reuse [local retry](../work_completed/TOOL-244-resume-selective-staging.md) for interrupted staging. Stop at two requests. Do not open a separate feasibility study for one.

## Execution log

- 2026-12-22 — RoB requested delivery cards for the [root release workflow](#flow). The two-request target comes from the design discussion. API spelling and one-request feasibility remain open.
- 2026-12-22 — [Local rehearsal](../../docs/fingerprint-plugin-bom.md#rehearse-staging-before-a-local-tag) uses the existing root declaration and an explicit command-line switch shared with included roots that can configure first. The receipt binds the comparison version and Tagger candidate separately. The packaged composite test exercises selected uploads before tag, ordinary release, version mismatch and a disabled snapshot. The two requests add no nested process. TestMints also requests previousVersion, comparison, calculateVersion, assemble check and collectResults, plus an extra previousVersion on its diagnostic path. Count nested verification processes in the full rehearsal.
- A disposable single-platform build with Tagger 5.11.0 and the packaged Fingerprint JAR seeded a local 1.0.0 inventory in one request. Planning 1.0.1 and dry-running release selected the Maven upload and staging before tag. A separate 1.0.2 dry run rejected the plan. No Git or hosted actions executed. Tagger finalizes release with publish and GitHub tasks. Local staging cannot constrain those finalizers. Keep hosted use out until TOOL-248 routes them and TOOL-247 verifies the previous delivery. The TestMints replay and full consumer diff remain open.
- Independent review (~30s, token count unavailable) identified a root version override that the command-line comparison missed. Reproduced with Tagger and a packaged test. Tag and release now check the effective root version when configured. Tagger rejected 1.0.9 against 1.0.1 on repeat. The failed upstream test also checks that tagging stays blocked under `--continue`.
