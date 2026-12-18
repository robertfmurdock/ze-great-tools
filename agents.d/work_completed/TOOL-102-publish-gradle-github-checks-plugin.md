# TOOL-102 — Publish the Gradle GitHub Checks plugin

**Work card protocol: 5**

## Goal

Make the Gradle GitHub Checks plugin installable by outside consumers through the selected public channels, after the maintainer is satisfied with the plugin's behavior and public surface.

## Flow

1. [TOOL-101](../work_completed/TOOL-101-gradle-github-checks-plugin.md) verified current-task visibility on GitHub. The maintainer accepted the plugin surface and observed behavior.
2. The [tools build](../../tools/build.gradle.kts) fingerprints GitHub Checks. The root release selects its Portal upload on stable versions and Maven publication through Sonatype for both stable and snapshot versions.
3. An outside consumer applies `com.zegreatrob.tools.github-checks` in the [root build](../../tools/github-checks-plugin/README.md#install-a-release). A standalone build resolves version 5.8.0 through either the Gradle Plugin Portal or Maven Central.

## Constraints and acceptance evidence

- Select stable plugin coordinates and publication channels before exposing them. Follow [plugin architecture](../context/GRADLE_PLUGIN_ARCHITECTURE.md), including the included-build release aggregate and any required Maven publication.
- Inspect stable and snapshot root release graphs and generated marker and implementation POMs using the intended release version. Apply the built artifact as a consumer would. These checks establish task selection, metadata and local consumption, not remote availability.
- After a normal release, inspect its CI outcome and verify the plugin version and marker resolve through the selected public channels. An operator with release access can collect this evidence; a dry run cannot establish that consumers can install the published plugin. Do not publish solely as a validation step.

## Outcome

Version 5.8.0 is installable from both channels. The guide uses that version and distinguishes the later [included-task visibility change](TOOL-123-included-build-task-visibility.md) from the published behavior.

## Execution log

- Publication separated from TOOL-101 at the maintainer's request so the plugin can be evaluated before its first public release.
- Kept the existing plugin ID and applied the [module publication conventions](../../tools/github-checks-plugin/build.gradle.kts) used by Work Cards. The existing release aggregate discovers both channels. Added the module to the release fingerprint because CI forces a snapshot when the fingerprint is unchanged. The aggregate manifest includes the plugin JAR and sources.
- Used 5.7.0 as the candidate minor after 5.6.1. The root release dry run selected publishPlugins, both Sonatype publications and staging close. With 5.7.0-SNAPSHOT it selected both Maven publications and no publishPlugins task. The snapshot graph also lists staging close, which alone says nothing about remote execution.
- The generated marker POM depends on `com.zegreatrob.tools:github-checks-plugin:5.7.0`, matching the implementation POM. Published both to an isolated local Maven repository with a disposable signing key. A standalone Gradle 9.9.4 build resolved the ID and version from that repository with Maven Central for dependencies, asserted plugin application and ran help with configuration caching. This verifies local installation only.
- 2026-12-18 — The [5.8.0 build](https://github.com/robertfmurdock/ze-great-tools/actions/runs/50328985009) released revision `b6816315`. Verified both public channels independently with Gradle 9.9.4 and JDK 21. The earlier 5.7.0 candidate was local evidence only.

## Closeout review

1. **Trigger and build task** — Commit `44050e1d` added GitHub Checks to the [tools fingerprint](../../tools/build.gradle.kts) and applied Portal and Maven publication conventions in the [plugin module](../../tools/github-checks-plugin/build.gradle.kts). The [workflow](../../.github/workflows/main.yml) compares fingerprints and passes the calculated version to [release](../../build.gradle.kts).
2. **Verification and publication** — The stable and snapshot dry runs above established task selection. The successful 5.8.0 Release step ran `:tools:github-checks-plugin:publishPlugins`, `publishGithubChecksPluginMarkerMavenPublicationToSonatypeRepository` and `publishPluginMavenPublicationToSonatypeRepository`.
3. **Consumer** — Two disposable Kotlin DSL builds used separate empty Gradle user homes. Each configured just one plugin repository, either `gradlePluginPortal()` or `mavenCentral()`. Gradle's info logs showed the 5.8.0 marker POM, implementation POM and JAR downloaded through that repository. Both builds applied the documented ID, asserted plugin presence and ran `help --configuration-cache` successfully. These checks cover installation. TOOL-101 covers reporting.
4. **Review** — The existing release aggregate and publication conventions cover the plugin without separate release tasks. No permanent probe or release wiring changes were needed.
