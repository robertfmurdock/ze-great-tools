# TOOL-102 — Publish the Gradle GitHub Checks plugin

**Work card protocol: 5**

## Goal

Make the Gradle GitHub Checks plugin installable by outside consumers through the selected public channels, after the maintainer is satisfied with the plugin's behavior and public surface.

## Flow

1. [TOOL-101](TOOL-101-gradle-github-checks-plugin.md) delivers and evaluates the plugin locally and against GitHub. Until that outcome and maintainer satisfaction are established, initial publication is blocked.
2. A stable commit runs the root release and the plugin's included build contributes the selected publication tasks. Snapshot releases do not attempt Plugin Portal publication.
3. An outside consumer resolves the published plugin by its public coordinates and applies it to a build. Today no published plugin is available from this work.

## Constraints and acceptance evidence

- Select stable plugin coordinates and publication channels before exposing them. Follow [plugin architecture](../context/GRADLE_PLUGIN_ARCHITECTURE.md), including the included-build release aggregate and any required Maven publication.
- Inspect stable and snapshot root release graphs and generated marker and implementation POMs using the intended release version. Apply the built artifact as a consumer would. These checks establish task selection, metadata and local consumption, not remote availability.
- After a normal release, inspect its CI outcome and verify the plugin version and marker resolve through the selected public channels. An operator with release access can collect this evidence; a dry run cannot establish that consumers can install the published plugin. Do not publish solely as a validation step.

## Plan

1. Current owner: the contributor picking up this card. Wait for TOOL-101's evaluated plugin and the maintainer's satisfaction with its public surface; then choose coordinates and channels.
2. Add publication and root release wiring, verify representative local release and consumer evidence, and document installation.
3. Verify the normal release and hosted availability; record any remaining gaps.

## Execution log

- Publication separated from TOOL-101 at the maintainer's request so the plugin can be evaluated before its first public release.
