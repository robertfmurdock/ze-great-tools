# TOOL-303 — Assemble npm archives from Kotlin task outputs

**Work card protocol: 8**

## Goal

Remove working-directory copies and manual compiler ordering without changing published CLI downloads. Proposed from TOOL-300.

## Flow

Kotlin generates package.json and synchronizes the executable. jsCliTar takes LICENSE, README.md, jsPackageJson and jsProductionExecutableCompileSync in that order. Put the sync output under package/kotlin with executable launchers and Work Cards filtering. Keep kotlinNpmInstall for source-map-support. Snapshot validation must exercise the tarball. Local jsLink still needs the generated npm project.

## Constraints and acceptance evidence

Preserve the existing archive names, contents, Unix modes, launchers and integrity on rebuild. Check installed help, version, npm link, snapshot dry run and release selection. Never publish during verification. Keep stable retries on staged GitHub bytes. Removing the custom CopyPackageFile type requires removing its fingerprint input and replacing its task-specific tests with consumer assertions.

## Outcome

After RoB approved both TOOL-300 migrations, [NpmCliPlugin](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/NpmCliPlugin.kt) switched to Kotlin task outputs. Only jsLink needs loose documentation in the npm working directory. The [CLI root](../../command-line-tools/build.gradle.kts) drops duplicated tar setup and the deleted copy type from Linux inputs. [Work Cards](../../command-line-tools/work-cards-cli/build.gradle.kts) keeps its filename and one file list for metadata and assembly. Stable release retries still use staged GitHub assets.

**Independent review** — The independent TOOL-303 reviewer found the fixture could build the archive by unpacking it separately and reuse stale results. The npm stand-in now unpacks its actual argument, records both invocations and checks the link location. I also detached linking from the tar task and declared its direct inputs. I reviewed and tested these adjustments locally without a second independent pass.

## Execution log

- [Plugin tests](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/NpmCliPluginTest.kt) first exposed snapshot publication using the working directory. The npm stand-in now verifies both snapshot and release arguments on configuration cache reuse, including provenance for releases. No release was published.
- At 9.8.7 all three tarballs and JVM ZIPs matched the 92803eab baseline byte for byte. Fresh links returned the expected version and help with matching README and LICENSE. [TOOL-304](TOOL-304-cli-identity-and-guides.md) exposed and fixed lost execute permissions on repeated links. Offline npm dry runs accepted all three 9.8.7-SNAPSHOT tarballs.
- Repository check passed with in-process Kotlin compilation, including installed consumer checks.
