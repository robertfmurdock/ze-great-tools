# Selective publication ideas

Keep one Tagger version per release. For selective publication, consumers import the [Tools BOM](../tools/tools-bom/build.gradle.kts) and omit versions on covered dependencies. Each constraint points to the version actually published for that module. Consumers should not assume every module exists at the repository version.

The [consumer trial](work_completed/TOOL-138-selective-release-consumers.md) resolved the updated Certifier implementation and the retained Fingerprint implementation together using only the BOM for their versions. Gradle’s plugins block still needs a published version for each plugin ID because project BOM constraints do not select plugin markers.

Before rollout, check that the BOM covers the dependencies consumers should declare directly and decide how users find the applicable BOM when its constraints stay unchanged. [Local upload estimates](work_completed/TOOL-137-central-publication-savings.md) and [registry history](work_completed/TOOL-139-confirmed-publication-history.md) address separate questions. Full publication remains the default.

## Comparison baseline

Use the previous tag and its published GitHub release as the baseline. Selective planning requires a complete, compatible publication fingerprint manifest and version record for that tag. Registry delivery follows GitHub publication. The record describes intent. [Distribution history](context/GITHUB_ACTIONS_PLAYBOOK.md#stable-distribution) supplies separate evidence of channel completion.

- With a valid baseline, plan selectively. Block deployment if any retained origin lacks successful delivery evidence on its channel. Never expand the upload to compensate for uncertain delivery.
- On the first release, or when the previous release is confirmed absent, unpublished or missing required assets, plan a full Tools publication at the next eligible fresh stable version. Do the same for malformed, incomplete or incompatible baseline data, including unknown versions. Record the reason. The resulting complete release becomes the next baseline.
- If access, an outage or an interrupted transfer leaves the baseline uncertain, retry or stop. A failed download or ambiguous 404 alone cannot justify a full upload.

Following [TOOL-152](work_completed/TOOL-152-previous-release-assets.md), keep retrieval in the [release workflow](../.github/workflows/main.yml). Ask Tagger for the previous version once. Use a fresh directory per attempt and expose each file only after its download succeeds. Each consumer interprets its own files. [TOOL-143](work_completed/TOOL-143-release-publication-versions.md) consolidates retrieval alongside the version record.

## Fingerprint plugin

- [TOOL-142](work_completed/TOOL-142-publication-fingerprints.md) generates a portable manifest of Maven publication files.
- [TOOL-147](work_completed/TOOL-147-compare-publication-fingerprints.md) compares two saved manifests and explains file differences without rebuilding.

## This repository’s release process

- [TOOL-146](work_completed/TOOL-146-release-fingerprint-assets.md) packages the manifest, retrieves the previous GitHub release asset and shows the comparison in CI.
- [TOOL-143](work_completed/TOOL-143-release-publication-versions.md) records the applicable module, BOM and plugin versions in GitHub Releases.
- [TOOL-144](work_completed/TOOL-144-preview-selective-publication.md) owns all selection decisions. It emits one plan and renders the preview from it.
- [TOOL-148](work_completed/TOOL-148-rehearse-selective-publication.md) applies the plan locally, generates metadata and verifies consumers.
- [TOOL-145](work_completed/TOOL-145-selective-maven-release.md) wires the same plan into stable deployment and verifies rollback.
- [TOOL-141](work_completed/TOOL-141-retry-maven-publication.md) covers retaining original publication files and retrying missing deployments during an incident.

## Could another Gradle build use this planner?

The pitch is a Gradle plugin that lets a monorepo publish only the modules needed to deliver a change to consumers. In the [Work Cards trial](work_completed/TOOL-148-rehearse-selective-publication.md), a core change needed a new plugin publication and marker even though the implementation JAR was identical. A planner could explain that chain and assign versions consistently across plugin markers, BOM constraints and multiplatform variants.

One option is a standalone planner with optional integrations. The main coupling risk is requiring consumers to adopt our entire release process to use it.

- Accept a candidate version from Tagger or the build’s own versioning system.
- Accept publication comparisons through a documented format that Fingerprint or another producer can supply. Decide which format to support before exposing it as a public API.
- Combine those comparisons with the dependency graph and previous version record. Produce one plan showing which coordinates advance or retain their versions and why. Check generated metadata against that plan.
- Leave previous-release retrieval, CI orchestration and registry uploads to the consuming build.

Revisit extraction after observing real selective releases here and finding a second interested repository. Can that repository reproduce the Work Cards scenario with its own versioning, CI and artifact storage, without applying Tagger or Fingerprint? Use that trial to decide whether a standalone plugin, a Fingerprint feature or continued internal use makes sense. The choice remains open.
