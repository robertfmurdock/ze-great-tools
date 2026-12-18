# TOOL-106 — Prototype a native Tagger CLI

**Work card protocol: 5**

Prototype paths below refer to revision `a8c149b439d639faad35bcf24307f36eb0ba07bc` before retirement.

## Goal

Build and evaluate a Kotlin/Native Tagger executable as an opt-in proof of concept, initially on macOS ARM64. Its code can live on main without triggering a release or making native compilation, assembly, or verification part of ordinary builds and checks. Official platform support and publication require a separate decision.

## Flow

1. A contributor explicitly opts into the prototype and invokes its documented Gradle build and verification entry points. Ordinary development, CI, and release invocations do not opt in.
2. The native build reuses Tagger's shared CLI and core behavior, supplies the platform operations needed to read and write files, load help, and run Git, and produces a local executable.
3. The contributor runs that executable against a Git repository and compares its behavior and practical costs with existing Tagger distributions. JVM and Node.js remain the supported distributions. Only the standalone build declares a native target.

## Constraints and acceptance evidence

- Keep the prototype and its dependencies out of default root and included-build `assemble`, `check`, release and publication task graphs, including their module-level counterparts. A normal invocation must not require a native toolchain or build native artifacts. Opt-in must be explicit and off by default; adding a native target alone may automatically attach tasks to lifecycle aggregates.
- Inspect the existing commit-triggered release and fingerprint rules before choosing placement. Demonstrate that a commit containing the prototype does not itself trigger a release or alter published artifacts or coordinates, using the real release selection inputs and representative task graphs or existing verification. If that cannot be guaranteed, resolve the mechanism before landing rather than relying only on task exclusion.
- Explicitly build and test the prototype on macOS ARM64. Exercise a real Git fixture, version calculation, help and guide, settings and output files, error reporting and exit statuses, and relevant shared tests. Compare observable results with an existing distribution. Record missing parity or unsupported behavior; the prototype does not imply official support.
- Compare native, JVM, and Node distributions on the same machine and representative Git fixtures. Measure executable or installed distribution size, clean and incremental build times, startup latency (such as `--version`), and end-to-end version calculation on both small and larger histories. Include repeated runs, a stated warm/cold-cache method, commands, environment, and limitations; separate Git subprocess time where practical. Record the results and whether they justify native support, without assuming a speedup. Git remains an external runtime requirement.
- Document the opt-in entry points and requirements for contributors. Keep normal JVM and Node behavior unchanged. No native artifacts are published and no platform support or release automation is added by this card. Apply tooling-lifetime guidance to any retained experimental automation.

## Contributor entry points

Use an Apple Silicon Mac with a project-compatible JDK, Xcode and its command line tools, Git on PATH, and writable Gradle and Kotlin/Native caches. Allow dependency downloads on first use. From the repository root:

```
./gradlew -p experiments/tagger-native installTagger macosArm64Test -Pversion=5.8.0
experiments/tagger-native/build/install/tagger/tagger.kexe --help
experiments/tagger-native/build/install/tagger/tagger.kexe --show-commands calculate-version /path/to/repo
```

Keep the installed help directory alongside the executable. The version above labels a local build only. Use disposable repositories for experiments. The ordinary Tagger commands, including tag, are wired through. Remote writes, signing, interactive use and other platforms were not tested.

## Component map and verification

1. **Opt-in build.** The standalone settings (`experiments/tagger-native/settings.gradle.kts`) reuse the CLI and tools catalogs. The build (`experiments/tagger-native/build.gradle.kts`) compiles common sources together, including the existing CLI version template. This sacrifices separate module visibility checks. Contributors evaluating changes to shared Tagger need one install task because the linker alone omits help. Gradle Sync stages the release binary and both resource trees. No benchmark runner, new published variants or CI hooks.
2. **Native CLI.** Launcher (`experiments/tagger-native/src/macosArm64Main/kotlin/Launcher.kt`) calls the shared [cli()](../../command-line-tools/tagger-cli/src/commonMain/kotlin/com/zegreatrob/tools/tagger/cli/Main.kt) with literal stderr output. Cli (`experiments/tagger-native/src/macosArm64Main/kotlin/Cli.kt`) handles UTF-8 files and executable-relative help, including the guide (`experiments/tagger-native/src/macosArm64Main/kotlin/Guide.kt`). Process (`experiments/tagger-native/src/macosArm64Main/kotlin/Process.kt`) passes arguments, directory and environment to Git via NSTask, spools stderr separately and returns stdout or ProcessError. Ranges (`experiments/tagger-native/src/macosArm64Main/kotlin/Ranges.kt`) supplies Digger named-group ranges.
3. **Caller evidence.** A temporary Gradle probe compared fresh native and JVM processes from a fixture with a space in its path. Matched stdout, stderr and status for --version, --help, calculate-version --help, tag --help, guide, --show-commands calculate-version (including literal Git %n), calculate-version --format=json, and --bogus (1, error on stderr). generate-settings-file --file produced identical .tagger bytes. With an ignored .tagger selecting main, calculate-version changed from 1.1.0-SNAPSHOT to 1.1.0.
4. **Core evidence.** macosArm64Test runs [VersionIncrementTest](../../tools/tagger-core/src/commonTest/kotlin/com/zegreatrob/tools/tagger/core/VersionIncrementTest.kt). versionMarkersInTheCommitBodyAreIgnored checks subject scope, minorWinsOverPatchAcrossCommits and majorWinsOverMinorAndPatchAcrossCommits check precedence, and unlabeledCommitContributesImplicitPatchAlongsideNone checks the implicit bump. These do not cover all CLI specs or custom regex compatibility.

## Release isolation

- At d9467c43, [root settings](../../settings.gradle.kts) never include this project. [Root aggregation](../../build.gradle.kts) visits included builds and fingerprints command-line-tools, tools and tools-plugins. No changes to their inputs, artifact lists or coordinates. Adding conditional targets there would expose publication and lifecycle wiring to the experiment.
- Ran assemble check release --dry-run --no-configuration-cache -Pversion=5.8.0. Root, included and module tasks including Tagger CLI assemble/check/jsPublish and tagger-core publish appeared, with no prototype, macosArm64 or Kotlin/Native download. Root check passed separately.
- previousVersion returned 5.8.0. At that fixed version, compareAggregateFingerprints against a clean local clone's own baseline matched after adding the experiment (505b7c97a38e2a7958556ccd99d4e40e37a8118e980aab31a5a6ab059f3d1518). The working checkout also matched its own baseline. Cross-checkout classpath main hashes differed, so a comparison across directories would confound the result.
- [CI](../../.github/workflows/main.yml) passes a fingerprint match as -PtaggerForceSnapshot=true to calculateVersion. The [none] commit adds no bump. CI still runs release for snapshots. Other commits since the previous release can still affect selection. No publication or comparison to hosted release assets performed.
- In the clean clone, calculateVersion -PtaggerForceSnapshot=true returned 5.9.0-SNAPSHOT with reason FORCED. Existing commits already selected the minor increment.

## Cost comparison

Measured locally on macOS 27.2.1 arm64 (T6020), Git 2.56.1, Gradle 9.9.4, Kotlin 2.5.0, Corretto 22, Node 26.15.1. JVM and Node used a local clone of d9467c43 to avoid cleaning a shared checkout. Native used the same revision plus this experiment.

- Temporary Gradle probe used git fast-import to make linear main branches tracking themselves, annotated 1.0.0 at the root, one [minor] then [patch] commits, no file changes. All three returned 1.1.0-SNAPSHOT without a release branch setting. These isolate history parsing, not large working trees or network operations.
- Timed ProcessBuilder start through output capture and exit with System.nanoTime, rotating native, JVM and Node in fixed order. Fresh process per invocation, discard one warm-up, median of five, OS caches left warm. Invoked the installed executable above, tagger-cli/build/install/tagger-cli-jvm/bin/tagger and build/js/packages/command-line-tools-tagger-cli/kotlin/bin/tagger under command-line-tools. Git column measures only the log command from --show-commands, with the same capture and range. It excludes status and describe.
- Sizes use du -sk on the installation or generated package, including Node's @js-joda/core (7,908 KiB), excluding Git, JDK, Node and debug symbols. These are local footprints, not download sizes.
- Build times in seconds use Gradle's reported durations with --no-build-cache --console=plain and warm dependencies and daemons. Native uses -p experiments/tagger-native installTagger. Others use :command-line-tools:tagger-cli:installJvmDist or :command-line-tools:tagger-cli:jsCliTar. Prefix with the corresponding project's clean for clean samples. This clears all native outputs but leaves shared module outputs for JVM and JS. Incremental changes -Pversion=5.8.0 to 5.8.1 and back, including version template processing. No-op repeats 5.8.0. Normal project configuration cache defaults differ. Concurrent local builds and different clean scopes limit precision.

| Distribution | Installed KiB | Clean s | Incremental s | No-op s | --version ms | calculate-version 3 ms | calculate-version 2,000 ms |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| Native | 5,288 | 57, 112 | 49, 66 | 2, 3 | 13.4 | 39.0 | 63.4 |
| JVM | 8,036 | 7, 1 | 16, 4 | 0.919, 0.625 | 498.1 | 410.6 | 434.1 |
| Node | 12,140 | 7, 4 | 9, 8 | 0.814, 0.732 | 204.5 | 151.5 | 183.2 |
| Git log only | — | — | — | — | — | 10.9 | 20.2 |

Native relinks dominated even a version-only change. First incremental sample also included the launcher's error handler. The first native clean sample preceded that handler. Runtime samples use the final build. Startup was particularly variable (JVM 360–699 ms, Node 133–371 ms, native 10–21 ms). Each command ran separately, so avoid subtracting the startup median from calculation time.

## Outcome

Retain the opt-in experiment for contributors assessing CLI latency. The local startup and calculation savings justify further evaluation for frequent invocations. Defer official support. Building on demand for a single run costs far more than it saves, and one host cannot establish cross-platform behavior or a distribution strategy.

## Execution log

- 2026-12-11: Created to investigate native Tagger without turning the experiment into a default build, check, or release commitment. Root and included builds aggregate lifecycle tasks, so isolation must be demonstrated rather than assumed.
- 2026-12-18: Standalone source build keeps native dependencies outside the composite. The first shared test invocation lacked the project. After wiring, shared tests passed. Native trace output initially aborted on Git's %n in Mordant 3.1.1. The launcher now writes literal stderr. Replacing NSTask.waitUntilExit with a completion signal in an earlier trial reduced median calculation from 240/261 ms to 32/54 ms on the two histories.
- 2026-12-18: Whole-change Gradle, code style and Testmints review checked source ownership, task inputs, caller observations and shared assertions. Independent review (~30 s, token count unavailable) changed the patch. Reproduced an invalid UTF-8 .tagger being replaced and a missing directory aborting. Both now exit 1 with diagnostics and the damaged byte survives. Git output decoding preserves other commits when one message has malformed UTF-8. Kept platform checks and timings as temporary probes under tooling lifetime guidance. No release wiring or shared production changes.
