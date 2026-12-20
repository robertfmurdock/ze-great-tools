# TOOL-171 — Show publication differences when an aggregate match forces a snapshot

**Work card protocol: 6**

## Goal

Give the release owner one place to see when a snapshot decision leaves Maven changes undistributed. Advice from [TOOL-160](../work_completed/TOOL-160-assess-fingerprint.md), pending RoB’s decision on whether this signal merits CI space and how much detail to show. No change to release policy.

## Flow

1. In the [Build job](../../.github/workflows/main.yml), compare the staged previous release at its version and default targets as today.
2. When the aggregate matches, the [root build](../../build.gradle.kts) reports the snapshot override alongside the current invocation’s publication differences. Show affected coordinates and roles, including additions and removals. For example, “Aggregate matched. Forcing snapshot. Review fingerprint-plugin and its marker — changed POMs.” Direct the reader to inspect the descriptors and release intent.
3. If evidence is unavailable, say why when known and suggest recovering the matching asset or regenerating with matching inputs. Keep the decision and independent diagnostics usable. Report observed files only. Leave retention and distribution to the existing planner and delivery checks.

## Constraints and acceptance evidence

- Current-major, repository-only Gradle reporting and CI display. Preserve plugin tasks, options, TSVs, standalone use, Tagger inputs and publication plans. No migration or deprecation. Any future break belongs in [TOOL-156](TOOL-156-january-major-removals.md).
- Repeat TOOL-160’s description-only edit with the three CI comparisons and a temporary GitHub environment. Show both POMs together with the force decision. Restore the text and check that an equal inventory clears the warning. Verify aggregate mismatch still fails its task, leaves the override false and allows the other reports under `--continue`.
- Start with a previous complete report on disk. Try missing evidence, incompatible targets and failed generation. Never reuse stale differences or infer equality. Check the same outcomes on repeat with up-to-date producers. Preserve the aggregate export even when reporting fails. Check one generation graph and no uploads.
- Existing comparisons each answer their own question. Separate logs and the stable-only preview cannot show this interaction in one place. Exercise the combined result at the build boundary.

## Plan

1. If accepted, deliver the local summary and its CI display together using the existing comparison invocation. Verify the decisions and recovery above without publishing.
