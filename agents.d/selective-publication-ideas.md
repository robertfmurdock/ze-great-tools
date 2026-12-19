# Selective publication ideas

Keep one Tagger version per release. For selective publication, consumers import the [Tools BOM](../tools/tools-bom/build.gradle.kts) and omit versions on covered dependencies. Each constraint points to the version actually published for that module. Consumers should not assume every module exists at the repository version.

The [consumer trial](work_completed/TOOL-138-selective-release-consumers.md) resolved the updated Certifier implementation and the retained Fingerprint implementation together using only the BOM for their versions. Gradle’s plugins block still needs a published version for each plugin ID because project BOM constraints do not select plugin markers.

Before rollout, check that the BOM covers the dependencies consumers should declare directly and decide how users find the applicable BOM when its constraints stay unchanged. [Local upload estimates](work_completed/TOOL-137-central-publication-savings.md) and [registry history](work_completed/TOOL-139-confirmed-publication-history.md) address separate questions. Production release behavior is unchanged.

## Comparison baseline

Use GitHub release assets for selective publication comparisons, following the [fingerprint workflow](../.github/workflows/main.yml). It asks Tagger for the previous version and downloads that version’s assets. If the release or required asset is missing, report the comparison as unavailable. The 5.11.1 tag had no GitHub release.

The remaining design question is how those assets identify the last published version of each module when a GitHub release skips Maven publication. [TOOL-141](work/TOOL-141-retry-maven-publication.md) covers retaining the original publication files in GitHub Releases and retrying missing deployments during an incident.

## Preview a release

Could a maintainer inspect a proposed release before any writes? Show which coordinates would advance or be reused, why, the dependencies that must ship together and the estimated byte difference from a full release. Combine [project fingerprints](work_completed/TOOL-135-project-fingerprint-report.md) with publication metadata from the same GitHub release. Highlight missing evidence, including a GitHub release that advanced during a Maven pause.

Consider a separate planning card only if the preview would be useful on its own. Otherwise include the explanation in a first end-to-end trial.

## Publish one family selectively

Look for a group of publications that can advance together without breaking consumers elsewhere. Trace actual dependencies, variants, BOM constraints and plugin markers before naming a candidate. Rehearse two releases locally, verify consumers, measure the savings and show a return to full publication.

Explore how to handle a partial upload, an unknown baseline and a release with no Central additions. Avoid overwriting existing coordinates or silently omitting dependencies. Preserve snapshot behavior, unrelated channels and one Tagger decision. Any change to how users select versions needs an explicit decision.

Revisit this idea if the measured savings justify the complexity and a compatible family exists. Reducing a large payload or keeping full releases may be preferable.
