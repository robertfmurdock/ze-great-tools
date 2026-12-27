# TOOL-303 — Assemble npm archives from Kotlin task outputs

**Work card protocol: 8**

## Goal

Remove working-directory copies and manual compiler ordering without changing published CLI downloads. Proposed from TOOL-300. Production migration awaits RoB’s review.

## Flow

Kotlin generates package.json and synchronizes the executable. jsCliTar takes LICENSE, README.md, jsPackageJson and jsProductionExecutableCompileSync in that order. Put the sync output under package/kotlin with executable launchers and Work Cards filtering. Keep kotlinNpmInstall for source-map-support. Snapshot validation must exercise the tarball. Local jsLink still needs the generated npm project.

## Constraints and acceptance evidence

Preserve the existing archive names, contents, Unix modes, launchers and integrity on rebuild. Check installed help, version, npm link, snapshot dry run and release selection. Never publish during verification. Keep stable retries on staged GitHub bytes. Removing the custom CopyPackageFile type requires removing its fingerprint input and replacing its task-specific tests with consumer assertions.

## Plan

1. Review prototype evidence with RoB before migration. Preserve the current direct publication entry points pending an explicit compatibility decision.
2. Update [NpmCliPlugin](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/NpmCliPlugin.kt), [CLI root](../../command-line-tools/build.gradle.kts) and Work Cards archive wiring together. Remove the final copy task type and registrations. Adapt [plugin tests](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/NpmCliPluginTest.kt) to exercise the archive and snapshot arguments.
3. Compare three matching-version archives against baseline, verify configuration cache reuse, independent consumer review and check.

## Execution log

- Disposable prototype saved 59 nonblank lines and six copy tasks. Removing kotlinNpmInstall lost a devDependency from all manifests. A fresh install and direct link are separate consumer paths.
