# TOOL-73 — Keep Gradle contribution data current

**Work card protocol: 4**

## Goal

Make Digger's Gradle contribution data reflect the Git history, tag boundaries, and extraction settings used for each invocation, so downstream tools can trust the result. Preserve the existing task names, output format, and export behavior. Inspired by [issue #411](https://github.com/robertfmurdock/ze-great-tools/issues/411).

## Flow

A build invokes `allContributionData` or `currentContributionData` with a Digger extension and repository. Both tasks depend on `gitHead` and use its output as an input. Gradle decides whether to execute the task; Digger reads Git history, tags, and settings, then writes contribution JSON to the output file or exports it through `GITHUB_ENV` when configured and available. This card ends at those observable outputs; consumers need no changes.

## Constraints and acceptance evidence

- First reproduce the reported stale `allContributionData` result in a Gradle functional fixture. Compare normal execution with a forced fresh result after a new commit, a relevant tag change, and a changed extraction setting. Check local up-to-date reuse and build-cache reuse separately; record what actually happens before choosing a fix.
- Inspect both contribution tasks and their registration, including GitHub environment export, for the same correctness risk. Verify that repeated export invocations perform their external side effect when requested. Cover any affected path in the same slice.
- Use the simplest reliable execution policy. Track inputs and cache only if all material Git state, configuration, and side effects can be represented correctly; otherwise prefer fresh execution over speculative optimization. Respect Digger's existing tag-boundary and Git-history semantics, including tag changes without a new HEAD. Preserve output semantics and check unchanged-input behavior appropriate to the selected policy.
- Use functional tests at the Gradle task boundary to demonstrate that normal output matches a fresh execution and that the relevant export path still works. Apply `$testmints` and `$gradle-best-practices` to the implementation review; run the repository check required by `CLAUDE.md`.

## Plan

1. **Owner: implementing contributor.** Reproduce and identify the affected task and export paths; establish which Git state and settings influence their results.
2. Deliver reliable contribution data and export behavior together, with boundary-level regression evidence and compatibility checks.

## Execution log

- Planning: both task classes declare the extension internal while declaring an output and cacheability. Registration wires both to `gitHead` and its output; actual task outcomes, including whether that dependency detects relevant changes, remain to be checked before drawing conclusions.
