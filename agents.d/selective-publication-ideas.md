# Selective publication ideas

These ideas are incubating. No release change or public versioning policy has been chosen.

[Local upload estimates](work_completed/TOOL-137-central-publication-savings.md) cover two change patterns. The open questions are [which version combinations consumers can use](work/TOOL-138-selective-release-consumers.md) and [what each registry actually published](work/TOOL-139-confirmed-publication-history.md). Each investigation can finish on its own.

## Preview a release

Could a maintainer inspect a proposed release before any writes? Show which coordinates would advance or be reused, why, the dependencies that must ship together and the estimated byte difference from a full release. Combine [project fingerprints](work_completed/TOOL-135-project-fingerprint-report.md) with publication metadata and confirmed availability. Highlight missing evidence, including a GitHub release that advanced during a Maven pause.

Consider a separate planning card only if the preview would be useful on its own. Otherwise include the explanation in a first end-to-end trial.

## Publish one family selectively

Look for a group of publications that can advance together without breaking consumers elsewhere. Trace actual dependencies, variants, BOM constraints and plugin markers before naming a candidate. Rehearse two releases locally, verify consumers, measure the savings and show a return to full publication.

Explore how to handle a partial upload, an unknown baseline and a release with no Central additions. Avoid overwriting existing coordinates or silently omitting dependencies. Preserve snapshot behavior, unrelated channels and one Tagger decision. Any change to how users select versions needs an explicit decision.

Revisit this idea if the measured savings justify the complexity and a compatible family exists. Reducing a large payload or keeping full releases may be preferable.
