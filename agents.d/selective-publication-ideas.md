# Selective publication ideas

Keep one Tagger version per release. For selective publication, consumers import the [Tools BOM](../tools/tools-bom/build.gradle.kts) and omit versions on covered dependencies. Each constraint points to the version actually published for that module. Consumers should not assume every module exists at the repository version.

The [consumer trial](work_completed/TOOL-138-selective-release-consumers.md) resolved the updated Certifier implementation and the retained Fingerprint implementation together using only the BOM for their versions. Gradle’s plugins block still needs a published version for each plugin ID because project BOM constraints do not select plugin markers.

Before rollout, check that the BOM covers the dependencies consumers should declare directly and decide how users find the applicable BOM when its constraints stay unchanged. [Local upload estimates](work_completed/TOOL-137-central-publication-savings.md) and [registry history](work_completed/TOOL-139-confirmed-publication-history.md) address separate questions. Production release behavior is unchanged.

## Comparison baseline

Use the previous tag and its published GitHub release as the baseline. Selective planning requires a complete, compatible publication fingerprint manifest and version record for that tag. Registry delivery is downstream.

- With a valid baseline, plan selectively.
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
- [TOOL-141](work/TOOL-141-retry-maven-publication.md) covers retaining original publication files and retrying missing deployments during an incident.
