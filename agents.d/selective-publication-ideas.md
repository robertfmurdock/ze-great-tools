# Selective publication ideas

Keep one Tagger version per release. For selective publication, consumers import the [Tools BOM](../tools/tools-bom/build.gradle.kts) and omit versions on covered dependencies. Each constraint points to the version actually published for that module. Consumers should not assume every module exists at the repository version.

The [consumer trial](work_completed/TOOL-138-selective-release-consumers.md) resolved the updated Certifier implementation and the retained Fingerprint implementation together using only the BOM for their versions. Gradle’s plugins block still needs a published version for each plugin ID because project BOM constraints do not select plugin markers.

Before rollout, check that the BOM covers the dependencies consumers should declare directly and decide how users find the applicable BOM when its constraints stay unchanged. [Local upload estimates](work_completed/TOOL-137-central-publication-savings.md) and [registry history](work_completed/TOOL-139-confirmed-publication-history.md) address separate questions. Production release behavior is unchanged.

## Comparison baseline

Use GitHub release assets for selective publication comparisons, following the [fingerprint workflow](../.github/workflows/main.yml). It asks Tagger for the previous version and downloads that version’s assets. If the release or required asset is missing, report the comparison as unavailable. The 5.11.1 tag had no GitHub release.

## Fingerprint plugin

[TOOL-142](work/TOOL-142-publication-fingerprints.md) compares the files behind each Maven publication, including metadata changes that project fingerprints miss. Its public interface takes a local baseline and reports differences. Any Gradle build can use it independently.

## This repository’s release process

- [TOOL-146](work/TOOL-146-release-fingerprint-assets.md) packages the manifest, retrieves the previous GitHub release asset and shows the comparison in CI.
- [TOOL-143](work/TOOL-143-release-publication-versions.md) records the applicable module, BOM and plugin versions in GitHub Releases. It can start with full releases independently of the fingerprint work.
- [TOOL-144](work/TOOL-144-preview-selective-publication.md) combines these inputs to explain a proposed release and estimate upload savings without publishing.
- [TOOL-145](work/TOOL-145-selective-maven-release.md) applies the plan to metadata and upload selection, verifies consumers and rehearses rollback before activation.
- [TOOL-141](work/TOOL-141-retry-maven-publication.md) covers retaining original publication files and retrying missing deployments during an incident.
