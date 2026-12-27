# TOOL-299 — Would official Kotlin npm publishing simplify Tools releases?

**Work card protocol: 8**

## Goal

Give RoB the evidence to decide whether switching npm publishers would reduce ongoing maintenance while preserving installed commands and release behavior. Assess official support, coverage and one-time migration separately. Adoption belongs to RoB.

## Flow

1. [Main workflow](../../.github/workflows/main.yml) invokes [releaseAndDistribute](../../build.gradle.kts) with the stable version. Each CLI’s [jsCliTar](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/NpmCliPlugin.kt) packages the production JS executable and resources for GitHub release assets.
2. [CliPlan](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/CliPlan.kt) selects assets. [Distribution](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/Distribution.kt) verifies staged SHA-256 digests and checks npm before upload. A 404 queues the archive, matching name, version and SHA-512 integrity skip it, and conflicts or uncertain responses stop distribution. Missing archives go directly to npm with public access and provenance.
3. Installing `@continuous-excellence/<command>` exposes `kotlin/bin/<command>` for [tagger](../../command-line-tools/tagger-cli/build.gradle.kts), [digger](../../command-line-tools/digger-cli/build.gradle.kts) and [work-cards](../../command-line-tools/work-cards-cli/build.gradle.kts). All three declare JS `binaries.executable()`.

## Constraints and acceptance evidence

Use producer declarations, release wiring, upstream source and disposable local builds. Preserve CLI behavior, release artifact selection, provenance and retry safety. No registry writes or production build changes.

## Outcome

**Advice** — Keep Gradle Tar. Both alternatives produced usable npm installs but saved only 12–13 nonblank lines in the prototypes. Neither removed the executable wiring or simplified distribution. Applying the plugin broke ordinary assembly. RoB left options open subject to feature preservation. No adoption decision was made.

## Execution log

- Opened at RoB’s request to assess the benefit of switching.
- At `6af862a1`, distinguished the [CLI build](../../command-line-tools/build.gradle.kts) release task → publish → jsPublish (directory, snapshot dry run) from the stable workflow above. Replacing jsPublish alone would leave stable distribution untouched.
- Checked the [Kotlin Team plugin](https://plugins.gradle.org/plugin/org.jetbrains.kotlin.npm-publish) at 3.7.0. Its [JS integration](https://github.com/Kotlin/npm-publish/blob/3.7.0/npm-publish-gradle-plugin/src/main/kotlin/config/kotlinJsTarget.kt) selects a production library and returns no binary for an executable. This limits automatic discovery. A manually assembled package can still describe [bin, files and engines](https://github.com/Kotlin/npm-publish/blob/3.7.0/npm-publish-gradle-plugin/src/main/kotlin/extension/domain/json/PackageJson.kt).
- [NpmPackTask](https://github.com/Kotlin/npm-publish/blob/3.7.0/npm-publish-gradle-plugin/src/main/kotlin/task/NpmPackTask.kt) runs npm pack with a configurable archive destination. [NpmPublishTask](https://github.com/Kotlin/npm-publish/blob/3.7.0/npm-publish-gradle-plugin/src/main/kotlin/task/NpmPublishTask.kt) supports access, registry, dry run and tag, but syncs and publishes a directory. It does not consume the pack task’s tarball. Repacking equivalent files gives no guarantee that npm integrity will match the staged bytes on retry.
- RoB clarified that all options are open if valued features survive. Existing task types and directory layout are replaceable.
- Reopened on RoB’s request to measure the three approaches. Used a temporary export of the same revision with Gradle 9.9.4, Kotlin 2.5.0, Node 26.15.1 and npm 11.21.3 on macOS. Used a writable temporary npm cache after the default cache denied writes.

## Measurements

Kept the JS production output, manifest, launchers and resource copying constant. Replaced `jsCliTar` in the shared convention with either Gradle Exec running `npm pack --ignore-scripts --pack-destination` or the official plugin’s NpmPackTask pointing at the same prepared directory. Both retained release filenames, dropped Tar filters and changed Tar-specific consumers to read task outputs.

| Work Cards | Warm packaging times (ms) | Median | Archive bytes | Nonblank lines added / removed |
| --- | --- | --- | --- | --- |
| Current Gradle Tar | 59, 53, 53 | 53 ms | 413,873 | baseline |
| Direct npm pack | 375, 370, 377 | 375 ms | 406,733 | 13 / 25 |
| Applied plugin with manual pack task | 385, 387, 402 | 387 ms | 406,733 | 13 / 26 |

- Ran `./gradlew -p command-line-tools :work-cards-cli:jsCliTar --rerun -Pversion=9.8.7 --configuration-cache --console=plain --profile`. Read task duration from each profile, excluding the first profile per variant. All nine warm runs reused configuration cache and executed the packer. The 12 ms difference between npm variants is too small to generalize from three runs. These are local task costs, not end-to-end CI times.
- Compared SHA-256 across repeated archives and per regular file. Each implementation reproduced its own archive. Both npm paths produced identical bytes, 1.73% smaller than Tar. All 21 file paths and contents matched Tar. The launcher changed from 0755 to 0644 in the archive. Offline npm install restored 0755, so direct extraction and npm installation differ.
- Each `:work-cards-cli:jsNodeTest` used a fresh offline installation. All 179 tests passed each time, none skipped. [CliRun.js](../../command-line-tools/work-cards-cli/src/jsTest/kotlin/com/zegreatrob/tools/workcards/cli/CliRun.js.kt) spawns the installed command. [IncomingReferencesCliTest](../../command-line-tools/work-cards-cli/src/commonTest/kotlin/com/zegreatrob/tools/workcards/cli/IncomingReferencesCliTest.kt) checks exit code, exact output and stderr when links and symlinks coexist. [NpmPackageTest](../../command-line-tools/work-cards-cli/src/jsTest/kotlin/com/zegreatrob/tools/workcards/cli/NpmPackageTest.kt) checks the installed manifest’s visibility and repository URL.
- The applied plugin’s own `:work-cards-cli:packJsPackage` and even `:work-cards-cli:assemble --dry-run` failed resolving assembleJsPackage. The plugin warned that executable binaries are invalid targets and supplied no binary provider. The manually registered task bypassed that failure only for the focused packaging and test graphs.
- Using only the plugin artifact’s NpmPackTask without applying the plugin produced the same Work Cards bytes and restored `:work-cards-cli:assemble --dry-run` (also successful for current and direct). That variant added 11 and removed 25 nonblank lines. Only its archive and graph were checked separately.
- Tagger (54 regular files) shrank from 794,181 to 768,987 bytes and Digger (50) from 783,123 to 759,726. Both npm implementations again produced identical archives with all baseline paths and file contents. Fresh local npm installs of each variant ran both commands with `--version` and reported 9.8.7. Digger also lost the raw launcher’s executable bit. Tagger’s source launcher was already executable. Setting both other source launchers executable in the temporary copy and rerunning resource processing, sync and direct packing yielded 0755 in both archives.

## Interpretation and limits

- The npm advantage is delegating file selection to the manifest. The savings came mainly from dropping two Tar configuration blocks. All alternatives kept the same Kotlin compilation dependencies, guide handling, launchers, metadata and release selection. A fourth CLI would still supply package identity, executable and resources and join the release inventory. No fourth CLI was built.
- Line counts compare nonblank diff lines across the shared convention, CLI root, Tagger, Work Cards and plugin dependency declaration. They measure prototype size, not ongoing maintenance. The plugin probe pinned the local Node home. The direct probe moved the single temporary npm output to the release path. Neither includes production hardening for tool selection or stale temporary files.
- An npm packer could supply future GitHub assets without changing distribution. Do not regenerate already staged assets on retry. Distribution checks exact bytes. No publication, provenance, fingerprint comparison, full CI run or library redesign was exercised. A future library target would merit a separate assessment.
- **Independent review** — No independent review of the measurements. A separate explorer located the producers and publication paths. A focused task can succeed while ordinary assembly breaks. Comparing the assemble graphs exposed that gap. The installed tests and archive comparison cover different failure modes, as shown by the launcher permissions.
