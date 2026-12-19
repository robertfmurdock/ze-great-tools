# TOOL-129 — Compare Kotlin/Wasm with native, JVM and Node Tagger

**Work card protocol: 5**

Prototype paths below refer to revision `a8c149b439d639faad35bcf24307f36eb0ba07bc` before retirement.

## Goal

Decide whether either Kotlin/Wasm target earns a place in CLI distribution. Use Tagger as the first workload because [TOOL-106](../work_completed/TOOL-106-tagger-native-proof-of-concept.md) measured the same command across three runtimes. Test two distinct propositions: wasmJs could improve the existing Node path, and wasmWasi could deliver a portable command with low startup cost. Neither result gates native delivery.

## Flow

Build Tagger at one revision → resolve CLI dependencies and supply the host → invoke from a tagged repository → compare cost and decide on distribution.

## Outcome

Stop both paths. Keep Kotlin/JS for npm. Optimized wasmJs saved 7 ms on the small calculation and lost 4 ms on the larger one. The ranges overlap. The smaller installation partly reflects different npm dependencies. It still needs Node, an ESM launcher and another set of host bindings. Revisit for a concrete deployment constraint or a repeatable whole-command advantage.

For standalone commands continue [native delivery](../work/TOOL-130-native-cli-distributions.md). wasmWasi needs both usable CLI libraries and a portable process host before another trial makes sense. Digger also launches Git. Local Work Cards file operations could use preopened directories, but the shared CLI dependency issue remains. Neither tool's performance was measured.

## Execution log

- 2026-12-18: Opened after the native trial. A process wait alone changed small-history latency by roughly 200 ms there, so host integration is part of the measurement.
- 2026-12-18: Resolved both targets in a disposable clone of 13979cdb. WASI hit independent dependency and process barriers. wasmJs ran the real CLI. Including the optimizer changed the Node result from a clear slowdown to near parity. No changes to supported builds, fingerprints or publication.

## Evidence

### Build from one revision

macOS 27.2.1 arm64, Git 2.56.1, Corretto 22, Node 26.15.1, Gradle 9.9.4, Kotlin 2.5.0. All commands reported 5.8.1. Only this host was exercised. Git must be on PATH.

Reconstruction recipe for the disposable builds, from a fresh clone at 13979cdb. Copy the standalone settings (`experiments/tagger-native/settings.gradle.kts`) and build (`experiments/tagger-native/build.gradle.kts`) into experiments/wasm. Keep the catalogs, generated version, common sources and tests. Replace macosArm64 with the target under test, remove cinterop opt-ins and replace the native install task as below. No root inclusion. Commands from clone root.

```
./gradlew -p experiments/wasm compileKotlinWasmJs compileKotlinWasmWasi --continue -Pversion=5.8.0
./gradlew -p experiments/wasm kotlinWasmNpmInstall wasmJsNodeTest -Pversion=5.8.1
./gradlew -p experiments/tagger-native installTagger macosArm64Test -Pversion=5.8.1
./gradlew :command-line-tools:tagger-cli:installJvmDist :command-line-tools:tagger-cli:jvmDistZip :command-line-tools:tagger-cli:jvmTest :command-line-tools:tagger-cli:jsNodeTest -Pversion=5.8.1
```

### Resolve dependencies and supply the host

**wasmWasi.** With `wasmWasi { nodejs(); binaries.executable() }`, even a dependency on either `com.github.ajalt.clikt:clikt:5.2.1` or `clikt-markdown:5.2.1` hits “No matching variant” for org.jetbrains.kotlin.wasm.target=wasi on wasmWasiCompileClasspath. The JS variant targets a different host. Kotlin also warns against Node for WASI components. In a second standalone build with the same catalogs, use `wasmWasi { wasmtime(); binaries.executable() }` and only kotlinx-datetime 0.8.0 and kotlinx-serialization-json 1.13.0. Running `./gradlew -p experiments/wasi wasmWasiWasmtimeProductionRun` with main printing Json.parseToJsonElement("123"), TimeZone.UTC and Regex("a").matches("a") produced 123, UTC, true on Wasmtime 49.0.1. This isolates library availability. No Tagger executable or inferred CLI timings.

Node preview1 exposed proc_exit and proc_raise only among proc/spawn/exec names. Put the following in spawn.wat and run `wasmtime run -C cache=no spawn.wat` with the Gradle-downloaded runtime.

```wat
(module (import "wasi_snapshot_preview1" "proc_spawn" (func)) (func (export "_start")))
```

Wasmtime reported “unknown import: wasi_snapshot_preview1::proc_spawn has not been defined”. This probes a hypothetical extension. The [WASI CLI imports](https://github.com/WebAssembly/wasi-cli/blob/main/wit/imports.wit) also lack process launch. Directory grants alone cannot run Git. The smallest credible bridge would embed Wasmtime and expose a Git-specific import accepting argv, cwd and environment overrides and returning status and both streams. It needs explicit host execution permission and a host binary per OS/architecture alongside Git and the module. The stock arm64 runtime alone measured 59,980,400 bytes, not an estimate for an embedded host. A Node bridge brings back Node. Neither solves Clikt resolution. Stopped before implementing a host or porting libraries.

**wasmJs.** With `wasmJs { nodejs(); binaries.executable() }` alone, both Clikt artifacts, JSON and datetime resolved. Compilation identified seven missing actuals. Under src/wasmJsMain/kotlin copy native Guide (`experiments/tagger-native/src/macosArm64Main/kotlin/Guide.kt`) and Ranges (`experiments/tagger-native/src/macosArm64Main/kotlin/Ranges.kt`). Keep the shared [main](../../command-line-tools/tagger-cli/src/commonMain/kotlin/com/zegreatrob/tools/tagger/cli/Main.kt). Implement the remaining hooks with experimental Kotlin js() string interop:

- platformArgCorrection decodes JSON.stringify(process.argv.slice(2)). Use process.getBuiltinModule for fs, path and child_process. readFromFile returns null on missing, otherwise readFileSync UTF-8. writeToFile calls writeFileSync. loadHelpResource resolves relative to dirname(process.argv[1]).
- [runProcess](../../tools/git-adapter/src/commonMain/kotlin/com/zegreatrob/tools/adapter/git/RunProcess.kt) passes JSON argv and overrides plus cwd to this JS body. Decode the reply with kotlinx.serialization. Return stdout on zero, otherwise throw ProcessError(status ?: -1, stderr.orEmpty(), args.joinToString(" ")).

```js
const [command, ...args] = JSON.parse(a)
const {status, stdout, stderr} = process.getBuiltinModule('child_process').spawnSync(
  command, args, {cwd, env: {...process.env, ...JSON.parse(e)}, shell: false,
                  maxBuffer: 10485760, encoding: 'utf8'})
return JSON.stringify({status, stdout, stderr})
```

Direct host checks in `repo 3` returned its absolute path from git rev-parse --show-toplevel, overridden author name/email from git var GIT_AUTHOR_IDENT, literal `$HOME ; * [patch] update 3` from git log -1 with one argument `--format=$HOME ; * %s`, and 128 with empty stdout and “fatal: Needed a single revision” on stderr from git rev-parse --verify missing.

### Invoke the CLI

Use a Sync task named installTagger taking outputs of wasmJsProductionExecutableCompileSync (optimized) or compileProductionExecutableKotlinWasmJs (plain), excluding *.map, plus both native install resource trees into build/install. Keep the generated tagger-native.mjs, import object, JS builtins and wasm together. Without @js-joda/core the ESM import failed with ERR_MODULE_NOT_FOUND. Copy build/wasm/node_modules/@js-joda/core beside the launcher under node_modules after Sync (3.2.0). Run each command below with the same arguments from the fixture, using absolute launcher paths.

```
experiments/tagger-native/build/install/tagger/tagger.kexe
command-line-tools/tagger-cli/build/install/tagger-cli-jvm/bin/tagger
command-line-tools/build/js/packages/command-line-tools-tagger-cli/kotlin/bin/tagger
node experiments/wasm/build/install/tagger-native.mjs
```

Compared separate stdout, stderr, status and file contents with JVM on the three-commit fixture. Native, JS and both Wasm builds matched for --version, --help, calculate-version --help, tag --help, guide, --show-commands calculate-version, calculate-version --format=json and generate-settings-file --file (488 characters). Ignored .tagger containing `{"releaseBranch":"main"}` changed calculate-version from 1.1.0-SNAPSHOT to 1.1.0. Both --bogus and a settings file containing only `{` exited 1 with identical stderr and empty stdout. Passing a non-repository directory to calculate-version produced Git status 128, CLI exit 1 and empty stdout everywhere. Native formatted a concise error. JVM, JS and Wasm printed runtime-specific traces on stderr.

JVM and JS CLI test tasks passed. Native and Wasm passed [VersionIncrementTest](../../tools/tagger-core/src/commonTest/kotlin/com/zegreatrob/tools/tagger/core/VersionIncrementTest.kt). versionMarkersInTheCommitBodyAreIgnored checks subject scope, minorWinsOverPatchAcrossCommits and majorWinsOverMinorAndPatchAcrossCommits check precedence, unlabeledCommitContributesImplicitPatchAlongsideNone checks implicit patch. These shared tests cover increment selection only. No remote writes, signing, arbitrary regex parity or platform matrix.

### Compare cost

Use git fast-import in fresh `repo 3` and `repo 2000` directories initialized with git init -b main. Emit empty-tree commits i=0..N to refs/heads/main, committer Test <test@example.org>, Unix seconds 1700000000+i UTC, subject `[minor] feature` at i=1 and `[patch] update i` otherwise (substitute i). Run `git tag -a 1.0.0 HEAD~N -m 1.0.0`, set branch.main.remote to . and branch.main.merge to refs/heads/main, exclude .tagger locally. Remove settings before timing.

Temporary Gradle task used System.nanoTime around ProcessBuilder start, merged output capture and exit, setting PWD to cwd. Fixed row order per round. Fresh processes, OS caches warm after parity checks, no persistent compilation cache requested. Node reads the binary and creates WebAssembly.Module and Instance on every launch. Binaryen optimization is build work. First invocation of each series shown separately, then median [min–max] of five in ms. All calculations returned 1.1.0-SNAPSHOT. Git control runs only `git --no-pager log '--format=%H%n%ae%n%ce%n%aI%n%P%n%B%n--------!--------' HEAD ^1.0.0`, excluding status and describe.

| Command | First version / 3 / 2000 | --version | calculate-version 3 | calculate-version 2000 |
|---|---|---|---|---|
| Native | 10 / 33.6 / 53.6 | 8 [7.5–9.5] | 34.3 [32.3–38.7] | 55.7 [51–59.1] |
| JVM | 311.1 / 362.5 / 489.9 | 296.8 [291.3–341.1] | 415.6 [390.5–520.8] | 418.8 [382.4–463.3] |
| JS | 119.7 / 144.7 / 167.2 | 110.8 [107.7–114.6] | 138.3 [134.4–144.7] | 164.3 [159.4–180.9] |
| wasmJs optimized | 116.5 / 136.5 / 170.2 | 107 [106.2–108.5] | 131 [129.3–136] | 168.5 [167.8–185.1] |
| wasmJs plain | 164 / 176 / 214.1 | 145 [141.6–150.1] | 175.2 [168.4–191.8] | 217.2 [214.4–223.1] |
| Git log | — / 9.5 / 18.3 | — | 9.6 [8.5–10.1] | 18.7 [17.9–27.1] |

Bare controls in ms, first then median [range]: `node -e ''` 69.5 then 64.7 [62.7–65.8], `java -version` 31.1 then 31.7 [29.8–33.6], `/usr/bin/true` 5.1 then 4 [3.7–4.6].

Build with `./gradlew <tasks> -Pversion=5.8.0 --no-build-cache --console=plain`. Prefix clean for standalone or :command-line-tools:tagger-cli:clean for CLI modules, change to 5.8.1 without clean, repeat unchanged. Native change and repeat used the reverse direction with -Dorg.gradle.jvmargs=-Xmx2050m after a cache lock retry. Gradle durations in seconds, single observations with concurrent builds, varying daemon state and shared outputs. Wasm excludes npm staging, JVM excludes zip creation. Logical file bytes including help and installed npm dependencies, excluding host runtimes, Git and native debug symbols. JS generated package includes maps and uses @js-joda/core 6.3.2 (7,902,945 bytes versus 3,986,212 on Wasm).

| Tasks | Clean / change / repeat | Artifact bytes | Installed bytes |
|---|---|---|---|
| -p experiments/tagger-native installTagger | 55 / 55 / 0.766 | kexe 5,397,336 | 5,401,158 |
| :command-line-tools:tagger-cli:installJvmDist | 35 / 10 / 0.661 | zip 7,607,970 | 8,141,714 |
| :command-line-tools:tagger-cli:jsCliTar | 20 / 10 / 1 | tgz 772,362 | 12,087,392 |
| -p experiments/wasm installTagger optimized | 16 / 14 / 0.460 | wasm 1,140,263 | 5,143,064 |
| Same, plain | 11 / 6 / 0.813 | wasm 3,401,982 | 7,404,783 |

Closeout review traced host calls, shared assertions, installation inputs and timing boundaries. Kept both optimizer results and separated dependency size to avoid attributing packaging effects to Wasm. No maintained probe, new convention or delivery card.
