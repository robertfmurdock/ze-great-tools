# TOOL-86 — Publish the work card CLI and Gradle plugin

**Work card protocol: 4**

## Goal

Make the work card tooling from [TOOL-83](../work_completed/TOOL-83-work-card-cli-and-gradle-plugin.md) installable outside this repository. Choose package names and publication channels for the shared library, the standalone CLI, and the Gradle project plugin, then publish them through the existing commit-triggered release. Start after the core commands the maintainer plans as follow-up cards have settled the public surface.

## Flow

1. A stable commit runs the root `release` task. The included builds that own the work card modules contribute their publication tasks through their build-level `release` aggregates.
2. The plugin reaches the Gradle Plugin Portal and Maven Central as a marker and an implementation artifact. The shared library reaches Maven Central. The CLI reaches the channels the maintainer selects, for example a GitHub release asset or npm.
3. Another repository applies the plugin by ID and version, or installs the CLI, and runs `explainWorkCard` or `work-cards explain` against its own card layout.

The [pre-publication review](../work_completed/TOOL-107-work-card-publication-review.md) covers the current JVM CLI and Gradle experience. Use its walkthrough to check the first installed release.

## Constraints and acceptance evidence

- Confirm package names, plugin ID, Maven group, and channels with the maintainer before fixing public coordinates. See [plugin architecture](../context/GRADLE_PLUGIN_ARCHITECTURE.md).
- Inspect stable and snapshot root release task graphs. The stable graph includes each selected channel, and the snapshot graph excludes Plugin Portal publication.
- Generate and inspect the plugin marker and implementation POMs and the library POM at one intended version and group.
- Local packaging and a dry run establish package contents and task selection. Hosted availability is verified by the maintainer after a normal release.
- Add the modules to fingerprinting where their output affects release artifacts.
- [TOOL-93](../work_completed/TOOL-93-work-card-metadata-for-downstream-repos.md) delivered configured list fields (frontmatter keys or section patterns) in the core, plugin, and CLI, including the CLI's `.work-cards` settings file. The first published surface therefore already serves Coupling's estimates. Include the CLI's settings file and `--field` in the published CLI's documentation.

## Plan

1. Agree on coordinates and channels with the maintainer.
2. Add publication conventions and signing, wire the release aggregates, and collect the release evidence above.
