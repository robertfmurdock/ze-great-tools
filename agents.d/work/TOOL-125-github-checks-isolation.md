# TOOL-125 — Preserve GitHub Checks task visibility under isolation

**Work card protocol: 5**

## Goal

Support GitHub Checks consumers using Gradle Isolated Projects without requiring this repository to enable isolation.

## Flow

allWork runs overlapping :work and :other:work. One check must show both, then only the survivor, then matching completions and success.

## Constraints and acceptance evidence

Reproduce with `ChecksTest.includedWorkSharesOneCheckWithSameNamedRootWorkOnFreshAndReusedGraphs` from [TOOL-124](../work_completed/TOOL-124-evaluate-gradle-isolated-projects.md). Apply the plugin by ID and exercise fresh and reused consumer graphs with isolation off and on. Verify the observable result in both modes, with strict isolation and no reported violations in the opt-in run.

## Plan

Establish whether supported Gradle APIs can observe starts across builds without traversing foreign graphs. If unavailable, document the blocker before changing the visibility contract. Verify the local HTTP sequence and diagnostic check traversal.

## Execution log

- 2026-12-18 — Gradle 9.9.4 rejected the isolated consumer before reuse. GitHubChecksPlugin.kt:47–60 reads other projects’ graph tasks and mutates predicates. Diagnostic repository check also overflows at line 50.
