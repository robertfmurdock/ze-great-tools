# TOOL-69 — Keep the daily dependency update landing

**Work card protocol: 2**

## Goal

Unblock the daily Gradle Update PR (#407), update everything that can safely move, pin what can't with a reason that says when to unpin, and remove the flakiness and fragility found along the way. Bring in the yarn lock refresh hardening from Coupling (CPL-83), adapted to this repo.

## Acceptance evidence

- Gradle Update PRs merge with every dependency at its newest compatible version. Each pin states why it exists and the event that should remove it.
- The fingerprint functional test failure is reproduced, explained, and stays fixed under load.
- The daily lock refresh cannot copy the stale lock back before deleting it, and a test shows a refresh moves a stale in-range version forward.

## Decisions

- **Pin testmints in `tools` at 12.7.11** (`# @pin` in `tools/gradle/libs.versions.toml`). 12.7.12+ is built with Kotlin 2.5.0. `tools` compiles with Gradle's `embeddedKotlinVersion` (2.4.21 in Gradle 9.9.3) because it is mostly Gradle plugins, and a 2.4 compiler can't load 2.5 Kotlin/JS klibs. `command-line-tools` and `tools-tests` use Kotlin 2.5.0 and take the latest testmints. Unpin when the Gradle wrapper embeds Kotlin 2.5+. Gradle publishes no schedule; the bump is [gradle/gradle#39300](https://github.com/gradle/gradle/pull/39300), milestoned for 10.0.0 RC1. The version-catalog-update plugin still reports updates for pinned entries, so each run is a reminder.
- **Disable file-system watching in fingerprint functional tests.** `FingerprintFunctionalTestBase.gradle()` passes `--no-watch-fs`. These tests edit inputs between back-to-back builds in one TestKit daemon. Under CPU load the daemon missed the edit, left `generateFingerprint` UP-TO-DATE, and returned the old hash. The plugin's input declarations were correct. Every other TestKit suite was audited: none edits an input between builds in the same project directory, so they keep watching on. New tests that build, edit, and build again need the same flag.
- **Share the yarn lock refresh as a convention plugin.** `com.zegreatrob.tools.plugins.yarn-lock` replaces three copied `resetYarnLock` blocks, orders `kotlinRestoreYarnLock` after the reset, and adds `refreshYarnLock`. The root aggregates it, and `gradle-update.yml` runs that one task. It matches Kotlin tasks by name so it works on both Kotlin 2.4 and 2.5 builds. From Coupling's change, two parts were left out. Deleting the working lock in `build/js` is unnecessary because Kotlin's restore clears it once the stored lock is gone. The yarn-resolutions input fix doesn't apply because this repo declares no resolutions. Applying the plugin at the `command-line-tools` root conflicted with its subprojects' versioned kotlinter request, so that build now takes kotlinter from `tools-plugins` like the others.
- **Don't override mocha to 12 for the open Dependabot alerts.** All 21 alerts (`serialize-javascript`, `diff`, `glob`, `minimatch`, in each of the three locks) come from the mocha version the Kotlin Gradle plugin pins: 11.7.6 in `tools`, 11.8.0 elsewhere. The locks are already at the newest versions those ranges allow. Mocha only runs this repo's own tests and isn't shipped. A major override risks Kotlin/JS test reporting, which the dashboard counts rely on, and mocha 12 still leaves `glob`/`minimatch` alerts. Revisit when the Kotlin Gradle plugin moves to mocha 12. The daily refresh will pick that up, and `tools` will follow when its Kotlin moves.

## Completion evidence

- Testmints pin: PR #407's `compileTestKotlinJs` failure ("Incompatible ABI version 2.5.0") was traced to the klib metadata. Maven Central module metadata shows 12.7.11 is the last release built with Kotlin 2.4.21. With the pin, #407 merged and CI passed; testmints 12.7.19 later landed in the 2.5 builds.
- Fingerprint flake: a repeated copy of the test failed 17/60 under full CPU load, each with `UP_TO_DATE`, and passed 60/60 with `--no-watch-fs`. The full fingerprint functional suite then passed three consecutive runs under load.
- Yarn lock: `YarnLockPluginTest` seeds stale `ms@2.1.1` in both lock copies and expects 2.1.3 after `refreshYarnLock`. It failed for the missing plugin first, and fails if the reset is removed. Ordering was verified with `refreshYarnLock --dry-run`; Gradle ran the tasks safely even without it, so no test can show the ordering failure. A real clean-then-refresh changed no lock, confirming the locks were already current.
- `./gradlew check -q --console=plain` passed after each change.
