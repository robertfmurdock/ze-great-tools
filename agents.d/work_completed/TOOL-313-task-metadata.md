# TOOL-313 — Describe npm tools in the words agents search for

**Work card protocol: 8**

## Goal

Let agents identify the right scoped package for a Markdown ticket, Git release summary or next-version calculation without knowing its brand.

## Flow

An agent searches npm or opens the root README. The package summary, relevant keywords and opening example connect the task to one scoped package, the prerequisite and a safe first command. Link to the installable skill where available.

## Constraints and acceptance evidence

- Inspect the generated npm metadata and bundled README for all three tools. Keep package names, bins, provenance and engine requirements intact. Match claims to actual scope, especially Digger’s tag boundaries and Work Cards’ Markdown layout.
- Record comparable search terms and alternatives. Treat rankings as external observations only. No publication or popularity target required.

## Outcome

The [first-read table](../../README.md#choose-a-read-only-command) maps questions to scoped packages and safe queries. It also links the public skills. The package descriptions name the work without relying on the tool names.

## Component map and verification

Compared the [prior keywords](../work_completed/TOOL-52-improve-package-metadata-discoverability.md) and pre-change tarballs with the outputs of the same `jsCliTar` tasks. [Work Cards](../../command-line-tools/work-cards-cli/build.gradle.kts) names Markdown task cards, ticket IDs and incoming links. [Digger](../../command-line-tools/digger-cli/build.gradle.kts) identifies release summaries grouped by tag. [Tagger](../../command-line-tools/tagger-cli/build.gradle.kts) identifies next-version calculation and snapshots. Each existing npm convention carries those strings into `package/package.json` and the first-read examples into `package/README.md`. Inspected the archives directly. All three retain their scoped names, executable paths, repository and Node >=23 requirement. No CI, provenance settings or task graph changes.

**Independent review** — Not reviewed. Search wording might fail to distinguish release history from version prediction. The package descriptions explicitly name different results. Public search rankings and cold selection remain unmeasured after these edits.

## Execution log

- 2026-12-28 — Work Cards ranked first for `markdown work cards` but missed the first 20 for `markdown task cards`. The suite also missed `git release summary`, `git contribution statistics` and `git semantic version`.
- 2026-12-28 — Removed unrelated coaching, pairing and generic statistics keywords. Checked packaged metadata locally without publishing or adding a permanent wording assertion.
