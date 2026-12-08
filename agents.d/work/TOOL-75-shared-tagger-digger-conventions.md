# TOOL-75 — Design shared Tagger and Digger conventions

**Work card protocol: 4**

## Goal

Make consistent release/tag and commit-message conventions easier to configure when using Tagger and Digger together across CLI and Gradle, while preserving existing behavior and each tool's role. Determine whether a shared configuration capability is warranted and independently deliverable.

## Flow

A user chooses commit and release-tag conventions, configures the tools they use, then runs Tagger and Digger through CLI and/or Gradle. Matching inputs should be understandable and maintainable across those entry points. Begin by examining existing configuration and real workflows before specifying a format or precedence.

## Constraints and acceptance evidence

- Compare extending Tagger's existing `.tagger` file with a tool-neutral shared file and existing scripts or Gradle build logic. Include migration, compatibility, optional tool-specific settings, regex and tag semantics, precedence, and private Git-based use.
- Distinguish observed maintenance friction from demonstrated or hypothetical divergence. Exercise representative conventions through the relevant entry points and establish what each tool actually interprets; shared text alone does not guarantee identical semantics.
- Define an independently releasable outcome and boundary tests before implementing any capability. Preserve Digger's extraction-only behavior and downstream data shape.

## Plan

1. **Owner: implementing contributor.** Investigate the user's combined workflow and compare configuration approaches; document tradeoffs and a recommendation before choosing implementation scope.

## Execution log

- Origin: [TOOL-74](../work_completed/TOOL-74-digger-extraction-conventions.md) exercised duplicated CLI and Gradle overrides and demonstrated divergent extraction when one value changed. The user wants consistent commit patterns, release/tag patterns, and a shared configuration experience, and asked to compare extending `.tagger` with a tool-neutral file.
