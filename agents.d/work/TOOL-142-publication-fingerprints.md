# TOOL-142 — Generate Maven publication fingerprints

**Work card protocol: 6**

## Goal

Let any Gradle build produce a portable inventory of its Maven publication files with [Fingerprint](../../tools/fingerprint-plugin/README.md). A maintainer can inspect exactly what the build produced without a baseline, publishing credentials or a destination.

## Flow

1. Today the [project report](../work_completed/TOOL-135-project-fingerprint-report.md) describes production inputs. One project can supply multiple publications, including markers with only a POM.
2. A caller runs a Fingerprint task. Participating projects supply Maven publication identities, owners and generated files, including descriptors.
3. The task writes a deterministic local manifest with a documented format. Record comparison context including format version, build version and target selection. Identify files by publication and role with size and content digest. Distinguish incomplete collection from a complete empty inventory.

## Constraints and acceptance evidence

- Use the packaged plugin in a standalone Maven Publish build. Match the manifest against actual generated files, including classifiers, POMs, Gradle module metadata, platforms, plugin markers and multiplatform root and target artifacts. Document exclusions such as signatures and repository indexes.
- Exercise multiple publications per project and included builds. A relocated checkout with identical outputs yields the same manifest. A missing expected file cannot silently disappear. A project without publications contributes no invented coordinates.
- Preserve aggregate and project reports. No comparison, release policy or CI integration is required to use the inventory.

## Plan

1. Generate and document the manifest through the public plugin task. Verify the standalone example and included-build aggregation.

## Execution log

- 2026-12-19 — [TOOL-137](../work_completed/TOOL-137-central-publication-savings.md) found publications absent from project fingerprints. Split [comparison](TOOL-147-compare-publication-fingerprints.md) from inventory generation so the manifest can ship independently.
