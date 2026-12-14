# TOOL-108 — Enable npm publication of the Work Cards CLI

**Work card protocol: 5**

## Goal

Ship the [Work Cards CLI](../../command-line-tools/work-cards-cli/README.md) as `@continuous-excellence/work-cards` through the existing npm release channel. Preserve the local tarball, Node 23 minimum, JVM ZIP and Gradle plugin from [TOOL-105](../work_completed/TOOL-105-work-cards-javascript-cli.md).

## Flow

1. Trigger — [main.yml](../../.github/workflows/main.yml) compares the [CLI fingerprint](../../command-line-tools/build.gradle.kts) including the Work Cards tarball and supplies the release version to Gradle check and release.
2. Build — [work-cards-cli](../../command-line-tools/work-cards-cli/build.gradle.kts) uses the [shared npm convention](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/NpmCliPlugin.kt) to prepare the package and local tarball.
3. Verification — install the tarball offline and run the packaged CLI tests.
4. Publication — [CLI release](../../command-line-tools/build.gradle.kts) selects publish. Snapshots dry-run and stable versions publish publicly with provenance.
5. Consumer — npm installs the scoped package and exposes `work-cards list`.

## Outcome

[Build 49305456073](https://github.com/robertfmurdock/ze-great-tools/actions/runs/49305456073) published `@continuous-excellence/work-cards@5.3.0` from b5466a46. The [GitHub release](https://github.com/robertfmurdock/ze-great-tools/releases/tag/5.3.0) includes the JVM ZIP and checksum.

## Execution log

- 2026-12-14 — The local package was private. Registry lookup returned 404 and npm authentication returned 401. The existing workflow grants id-token write and uses Node 24.
- [Installed metadata test](../../command-line-tools/work-cards-cli/src/jsTest/kotlin/com/zegreatrob/tools/workcards/cli/NpmPackageTest.kt) failed on private=true before applying the convention. The installed launcher suite passed after migration. Snapshot jsPublish dry-ran public access with the snapshot tag. Both 5.3.0 and 5.3.0-SNAPSHOT root release dry runs selected jsPublish and the JVM ZIP checksum. [Convention tests](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/NpmCliPluginTest.kt) cover the provenance and dry-run arguments.
- The original fingerprint saw only Kotlin artifacts. Adding the tarball exposed a stale documented filename, also caught by the independent review (under a minute, token usage unavailable). The shared filename now defaults to the existing name for Digger and Tagger and respects the Work Cards override. Confirmed work-cards-js.tgz in the fingerprint and the original sibling filenames on disk.
- The npm pack output for 0.0.0-bootstrap.0 installed offline and explained this card. The bootstrap dry run used public access and a separate tag to leave latest for CI. IDEA formatting and inspections passed. No workflow edits or new credentials required in Git.
- 2026-12-14 — The maintainer configured npm trust for main.yml. The approved push triggered stable publication. The fingerprint diff returned 1 as expected for changed artifacts. The full local check and CI passed.

## Closeout review

### Component map

- Trigger → build — The CLI fingerprint now includes jsCliTar. The module supplies the scoped name, executable, git repository and file list to NpmCliPlugin. Its archive name convention lets the module retain work-cards-js.tgz.
- Verification → publication → consumer — installNodeCli consumes the Gradle archive. The shared jsPublish runs npm in the generated package directory, so registry installation independently checks npm's file selection and launcher.

### Test walkthrough

- Trigger → build — Both release graphs selected the npm tasks. The live workflow detected changed artifacts and released 5.3.0.
- Verification — [installedPackageAllowsPublicationFromTheReleaseRepository](../../command-line-tools/work-cards-cli/src/jsTest/kotlin/com/zegreatrob/tools/workcards/cli/NpmPackageTest.kt) checks the private flag and repository in the installed manifest.
- Publication — [snapshotPublishReusesConfigurationCache and releasePublishReusesConfigurationCache](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/NpmCliPluginTest.kt) assert dry-run versus provenance arguments. The release log confirms jsPublish succeeded.
- Consumer — A fresh install of latest with scripts disabled resolved 5.3.0. npm audit signatures verified the registry signature and attestation. The command listed TOOL-108 and found its inbound link. [workspaceOptionLocatesCardsAndSettingsFileFromAnotherDirectory and oversizedCardNumberReportsTheFullInput](../../command-line-tools/work-cards-cli/src/commonTest/kotlin/com/zegreatrob/tools/workcards/cli/ListWorkCardsCliTest.kt) check the packaged command's output and failure status.

Whole-change review covered Testmints assertions, Gradle wiring, packaging and docs. The filename fix above resolved the independent review finding. No further changes needed.
