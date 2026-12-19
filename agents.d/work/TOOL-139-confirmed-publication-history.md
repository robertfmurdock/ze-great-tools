# TOOL-139 — Establish confirmed publication history by registry

**Work card protocol: 5**

## Goal

Let a maintainer investigating a release answer which versions consumers could actually retrieve from each registry and where the evidence ends. Deliver a dated, reproducible record for the 5.11.0 and 5.11.1 releases and the stable Maven pause. Keep publication decisions and recovery outside this investigation.

## Flow

1. Start with a version and the [root release](../../build.gradle.kts). Identify the intended coordinates and destinations from the release graph and run records. Separate Git tags and GitHub assets from Central modules, Plugin Portal markers and implementations, and npm packages.
2. For each sampled coordinate, compare release records with direct read-only registry observations. Capture the exact version, registry, observation time, evidence link or reproducible lookup and result. Keep historical observations separate from present availability.
3. Record the latest confirmed version in the sampled range for each coordinate and registry, alongside missing or uncertain newer versions. Explain how to repeat the lookup for the next incident.

## Constraints and acceptance evidence

- Use [TOOL-134](TOOL-134-linux-native-clis.md) as a starting point. Check work-cards-core and tagger-plugin at 5.11.0 and 5.11.1, plus a Portal marker, its implementation and an npm package from the partial release. Show why the 5.11.1 tag alone cannot establish a complete release.
- Distinguish confirmed available, observed missing, intentionally skipped and unknown. Record failed lookups as unknown. A marker alone cannot confirm its implementation. A historical 404 cannot establish permanent absence.
- Examine a release under [TOOL-136](../work_completed/TOOL-136-pause-maven-publishing.md). If no such release is observable, use the recorded pause graph to illustrate expected omissions and label them as predictions. No waiting for another release.
- Public records and read-only lookups suffice. Document gaps where registry access is unavailable. No publication, retries, new release automation or dependency on a project manifest.

## Plan

1. Identify the exact sample coordinates and collect release and registry evidence.
2. Record the comparison and repeatable lookup procedure here. Check that another maintainer can distinguish confirmed versions from gaps without inferring success across registries.

## Execution log

- 2026-12-19 — Narrowed this card to the independent history investigation. Publication planning and execution remain [incubating ideas](../selective-publication-ideas.md).
