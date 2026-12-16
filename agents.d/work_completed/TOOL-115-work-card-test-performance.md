# TOOL-115 — Reduce Work Cards CLI test turnaround

**Work card protocol: 5**

## Goal

Shorten the JVM CLI test path while keeping shared behavior coverage and real distribution checks on JVM and Node.

## Flow

Gradle installs both distributions. Up to three JVM test workers share the installed launcher and run separate classes. JVM and Node scenarios still start a fresh CLI process per invocation in the scenario workspace.

## Constraints and acceptance evidence

Compare repeated warm Gradle profiles with the same tasks, machine and test selection before and after. Report elapsed task and build times, discovery and any change in isolation. Verify that broken launchers and ignored settings still fail checks. Avoid timing assertions.

## Outcome

Keep three forks. Warm local builds fell from about 50 seconds to 19 seconds with the same packaged coverage. No in-process adapter needed.

## Execution log

- [TOOL-112](TOOL-112-review-work-cards.md) measured 53.65 seconds in JVM CLI tests during a 54.38 second parallel run.
- Build scheduling only. The existing packaged suites exercise the contract. Use repeated profiles for elapsed time because a timing assertion would be machine-dependent and a fork-count assertion would only test configuration.
- 2026-12-16, same machine and warm daemon, baseline c9220046. Ran `./gradlew :command-line-tools:work-cards-cli:jvmTest --rerun :command-line-tools:work-cards-cli:jsNodeTest --rerun --profile -q --console=plain`. Successful profiles in seconds, tasks overlap. Excluded one failed profile per configuration (Gradle null TaskState) and the first run after recompiling the build script.

| Fork limit | JVM | Node | Build |
| --- | ---: | ---: | ---: |
| 1 | 51.424 | 18.722 | 53.343 |
| 1 | 49.095 | 18.722 | 49.825 |
| 3 | 18.375 | 17.898 | 19.035 |
| 3 | 18.266 | 17.794 | 19.022 |

- Concurrent JVM test workers and their CLI children sampled at 210 vs 618 MiB summed RSS. Snapshots include shared pages and do not measure peak usage. The comparison measures overlapping packaged calls, not startup alone or CI performance.
- Sorted XML case names and classes matched across runs (145 JVM, 146 Node). Both targets failed with missing launcher paths and with settings lookup redirected to an absent file. Reverted both probes.

## Closeout review

- Gradle review of the [CLI build](../../command-line-tools/work-cards-cli/build.gradle.kts#L73) found only the worker limit changed. The lazy task still consumes installJvmDist, and jsNodeTest still consumes installNodeCli. No publication changes.
- Testmints review traced [workspaceOptionLooksOutsideWorkingDirectory and missingCardFailsOnStderrWithNonzeroExit](../../command-line-tools/work-cards-cli/src/commonTest/kotlin/com/zegreatrob/tools/workcards/cli/WorkCardsCliTest.kt#L27) through [ProcessBuilder](../../command-line-tools/work-cards-cli/src/jvmTest/kotlin/com/zegreatrob/tools/workcards/cli/CliRun.jvm.kt) and [spawnSync](../../command-line-tools/work-cards-cli/src/jsTest/kotlin/com/zegreatrob/tools/workcards/cli/CliRun.js.kt). Both assert exact streams and exit status. Missing executables failed at launch.
- [archivedListsOnlyArchivedCards](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCardsTestSpec.kt#L61) uses a fresh temporary workspace with teardown. The [settings adapter](../../command-line-tools/work-cards-cli/src/commonTest/kotlin/com/zegreatrob/tools/workcards/cli/ListWorkCardsSettingsFileCliTest.kt) invokes bare list. Ignoring settings returned one active card instead of two archived cards. No fixture or assertion changes needed.
