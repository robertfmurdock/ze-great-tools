# TOOL-139 — Select stable publications from confirmed release history

**Work card protocol: 5**

## Goal

Reduce stable Central upload volume while keeping consumers installable and failures visible. Keep one Tagger decision. Enable selective uploads only if the savings and consumer evidence justify the agreed version contract.

## Flow

1. At the [root release](../../build.gradle.kts), distinguish the previous GitHub release from the last confirmed coordinates available in each relevant registry. A paused or partially successful release can leave these at different versions.
2. Before writing to a registry, produce a reviewable Gradle plan of new and reused coordinates, reasons, required dependencies and estimated bytes. Use [project fingerprints](../../tools/fingerprint-plugin/README.md) as evidence alongside publication metadata and confirmed availability.
3. Compare the plan against the full release in a local rehearsal. Once approved, let the [Tools release](../../tools/build.gradle.kts) select the planned uploads and required staging tasks. Keep the next baseline tied to confirmed outcomes.

## Constraints and acceptance evidence

- Exercise a complete release, a GitHub-only advance during the [quota pause](../work_completed/TOOL-136-pause-maven-publishing.md), an absent or incompatible manifest and a partial registry failure like [5.11.1](TOOL-134-linux-native-clis.md). Never infer publication from a Git tag, matching hash or successful upload to a different registry.
- Unknown availability must not silently skip an input or overwrite an existing coordinate. Demonstrate a safe full release at a fresh version where possible, otherwise stop before writes with an actionable diagnostic. Show how a maintainer can resume after partial success.
- Compare stable and snapshot task graphs, including a stable release with no Central additions. Preserve snapshots, CLI and GitHub releases, the standalone Dashboard plugin and the quota pause. Check Tools Portal marker and implementation availability together. Keep routine verification under the monitored Build check.
- Rehearse against local repositories with real consumers and measure selected versus full bytes. Verify a return to full publication. Remote writes and any live recovery require separate authorization.

## Plan

1. Reconstruct the baseline for the partial and paused release cases using existing records. This can proceed immediately.
2. Use [TOOL-137](TOOL-137-central-publication-savings.md) for measured benefit and [TOOL-138](TOOL-138-selective-release-consumers.md) for the consumer contract. Review the proposed selection and fallback with the maintainer before changing publication. If the benefit or compatibility case fails, record the decision and retain full releases.
3. Rehearse the approved plan without uploads, then wire selection and verify the next release can reuse only confirmed coordinates.

## Execution log

- 2026-12-19 — [TOOL-135](../work_completed/TOOL-135-project-fingerprint-report.md) supplies comparison evidence even when the aggregate matches. TOOL-136 allows GitHub releases to advance while stable Maven and Tools Portal publication are paused.
