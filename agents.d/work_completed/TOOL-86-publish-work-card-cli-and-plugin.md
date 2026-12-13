# TOOL-86 — Publish the work card CLI and Gradle plugin

**Work card protocol: 5**

## Goal

Make the work card tooling from [TOOL-83](../work_completed/TOOL-83-work-card-cli-and-gradle-plugin.md) installable outside this repository. Choose package names and publication channels for the shared library, the standalone CLI, and the Gradle project plugin, then publish them through the existing commit-triggered release. Start after the core commands the maintainer plans as follow-up cards have settled the public surface.

## Flow

1. **Trigger and build.** A stable commit runs root `release`. The tools aggregate discovers the core and plugin publications. Tagger takes the CLI ZIP and SHA-256 file from the included CLI build.
2. **Verification and publication.** Fingerprint all three modules. Sign and publish core, implementation and marker to Maven Central, submit the plugin to the Portal and attach the CLI files to the GitHub release.
3. **Consumer.** Another repository applies the plugin by ID and version, or installs the CLI, and runs `explainWorkCard` or `work-cards explain` against its own card layout.

The [pre-publication review](../work_completed/TOOL-107-work-card-publication-review.md) covers the current JVM CLI and Gradle experience. Use its walkthrough to check the first installed release.

## Constraints and acceptance evidence

- Confirm package names, plugin ID, Maven group, and channels with the maintainer before fixing public coordinates. See [plugin architecture](../context/GRADLE_PLUGIN_ARCHITECTURE.md).
- Inspect stable and snapshot root release task graphs. The stable graph includes each selected channel, and the snapshot graph excludes Plugin Portal publication.
- Generate and inspect the plugin marker and implementation POMs and the library POM at one intended version and group.
- Local packaging and a dry run establish package contents and task selection. Hosted availability is verified by the maintainer after a normal release.
- Add the modules to fingerprinting where their output affects release artifacts.
- [TOOL-93](../work_completed/TOOL-93-work-card-metadata-for-downstream-repos.md) delivered configured list fields (frontmatter keys or section patterns) in the core, plugin, and CLI, including the CLI's `.work-cards` settings file. The first published surface therefore already serves Coupling's estimates. Include the CLI's settings file and `--field` in the published CLI's documentation.

## Outcome

Ready for the normal commit release. After release the maintainer checks CI, Portal visibility, Central resolution and GitHub downloads using the linked walkthrough. No remote publication or release signing was performed locally.

## Execution log

- 2026-12-13: Maintainer confirmed Maven Central under `com.zegreatrob.tools` for `work-cards-core` and `work-cards-plugin`, plugin ID `com.zegreatrob.tools.work-cards` on Central and the Portal, and a JVM `work-cards-<version>.zip` on GitHub Releases. Node support remains separate.
- Implementation notes: The stable graph already built a ZIP through assemble but had no Work Cards publication tasks. Core POM generation failed with task not found. Use existing Gradle tasks, the upload inputs and a temporary external consumer to verify the actual composite. A permanent nested release build would duplicate this build and require isolating its remote side effects solely for publication evidence.

## Component map and verification walkthrough

1. **Trigger and build.** The [workflow](../../.github/workflows/main.yml) passes the version to [root release](../../build.gradle.kts). Dry runs with configuration cache off at `1.99.0` and `1.99.0-SNAPSHOT` selected Sonatype tasks for all three publications. Only stable selected `publishPlugins`. The [CLI checksum task](../../command-line-tools/work-cards-cli/build.gradle.kts) consumes `distZip`. Inspected the enabled stable upload task's inputs and found both files on disk.
2. **Verification and publication.** [Tools](../../tools/build.gradle.kts) and [CLI](../../command-line-tools/build.gradle.kts) contributed all three JARs to the aggregate manifest. [Core](../../tools/work-cards-core/build.gradle.kts) and [plugin](../../tools/work-cards-plugin/build.gradle.kts) reuse [publication and signing](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/publish.gradle.kts). The graph included signing and staging closure. Inspected the generated marker → implementation → core POMs at the confirmed groups and test version. The local Maven repository included sources and Javadoc JARs. A temporary init script made signing optional for this isolated local install.
3. **Consumer.** A separate Kotlin DSL project resolved the marker by ID using POMs alone. Its `explainWorkCard --card=ART-7` matched the extracted JVM launcher's report byte for byte under `notes/now`. The ZIP digest matched the sidecar. CLI `list` read custom directories from `.work-cards` and reported the frontmatter estimate `2 hours` via `--field`.

Whole-change review kept release discovery in existing aggregates and gave checksums a separate output directory. IDEA formatting and inspections covered the installation guides and index. GitHub Releases returned HTTP 200. Repository checks cover local links.
