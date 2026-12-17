# TOOL-102 — Publish the Gradle GitHub Checks plugin

**Work card protocol: 5**

## Goal

Make the Gradle GitHub Checks plugin installable by outside consumers through the selected public channels, after the maintainer is satisfied with the plugin's behavior and public surface.

## Flow

1. [TOOL-101](../work_completed/TOOL-101-gradle-github-checks-plugin.md) verified current-task visibility on GitHub. The maintainer accepted the plugin surface and observed behavior.
2. The [tools build](../../tools/build.gradle.kts) fingerprints GitHub Checks. The root release selects its Portal upload on stable versions and Maven publication through Sonatype for both stable and snapshot versions.
3. An outside consumer applies `com.zegreatrob.tools.github-checks` in the [root build](../../tools/github-checks-plugin/README.md#install-a-release). Local resolution is verified. Public availability awaits the first stable release.

## Constraints and acceptance evidence

- Select stable plugin coordinates and publication channels before exposing them. Follow [plugin architecture](../context/GRADLE_PLUGIN_ARCHITECTURE.md), including the included-build release aggregate and any required Maven publication.
- Inspect stable and snapshot root release graphs and generated marker and implementation POMs using the intended release version. Apply the built artifact as a consumer would. These checks establish task selection, metadata and local consumption, not remote availability.
- After a normal release, inspect its CI outcome and verify the plugin version and marker resolve through the selected public channels. An operator with release access can collect this evidence; a dry run cannot establish that consumers can install the published plugin. Do not publish solely as a validation step.

## Plan

After the next normal stable release, inspect the CI Release step, check the released version in Plugin Portal and Maven Central metadata and resolve the marker and implementation separately from each channel. Update the installation example with the verified version and complete closeout. No public release has run for this change.

## Execution log

- Publication separated from TOOL-101 at the maintainer's request so the plugin can be evaluated before its first public release.
- Kept the existing plugin ID and applied the [module publication conventions](../../tools/github-checks-plugin/build.gradle.kts) used by Work Cards. The existing release aggregate discovers both channels. Added the module to the release fingerprint because CI forces a snapshot when the fingerprint is unchanged. The aggregate manifest includes the plugin JAR and sources.
- Used 5.7.0 as the candidate minor after 5.6.1. The root release dry run selected publishPlugins, both Sonatype publications and staging close. With 5.7.0-SNAPSHOT it selected both Maven publications and no publishPlugins task. The snapshot graph also lists staging close, which alone says nothing about remote execution.
- The generated marker POM depends on `com.zegreatrob.tools:github-checks-plugin:5.7.0`, matching the implementation POM. Published both to an isolated local Maven repository with a disposable signing key. A standalone Gradle 9.9.4 build resolved the ID and version from that repository with Maven Central for dependencies, asserted plugin application and ran help with configuration caching. This verifies local installation only.
