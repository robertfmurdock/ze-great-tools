# TOOL-127 — Preserve subproject dependency fingerprints under isolation

**Work card protocol: 5**

## Goal

Support Fingerprint consumers using Gradle Isolated Projects without requiring this repository to enable isolation.

## Flow

generateFingerprint on the root must change its hash after a dependency changes in :app and respect includedProjects exclusions.

## Constraints and acceptance evidence

Reproduce with `FingerprintDependencyFunctionalTest.root fingerprint reflects changes in subprojects` from [TOOL-124](../work_completed/TOOL-124-evaluate-gradle-isolated-projects.md). Apply the plugin by ID and exercise fresh and reused consumer graphs with isolation off and on. Verify the observable result in both modes, with strict isolation and no reported violations in the opt-in run.

## Plan

Resolve project-owned inputs without inspecting child configurations from the root. Check dependency edits, exclusions and the already working included-build aggregate.

## Execution log

- 2026-12-18 — Gradle 9.9.4 rejected the isolated consumer before reuse. FingerprintPlugin.kt:62 selects all projects and reads child configurations during task creation.
