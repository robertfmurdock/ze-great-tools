# TOOL-128 — Investigate explicit GitHub Checks instrumentation under isolation

**Work card protocol: 5**

## Goal

Decide whether consumers opting into Gradle Isolated Projects can preserve live task visibility in one GitHub check by explicitly instrumenting participating projects and included builds. Recommend whether [TOOL-125](../work/TOOL-125-github-checks-isolation.md) should offer this setup or wait for upstream support.

## Outcome

Wait for a supported start source for TOOL-125. Explicit participation worked for the requested overlap under strict isolation, including cache reuse. It requires launcher cooperation and loses live coverage when the root reporter starts too late. Keep TOOL-125 blocked on its single-application contract. This experiment shipped no plugin changes.

## Flow and component map

1. **Consumer** — In a disposable copy, run [ChecksTest.includedWorkSharesOneCheckWithSameNamedRootWorkOnFreshAndReusedGraphs](../../tools/github-checks-plugin/src/test/kotlin/com/zegreatrob/tools/checks/ChecksTest.kt#L189) with Gradle 9.9.4. Use `./gradlew :tools:github-checks-plugin:test --tests '*ChecksTest.includedWork*'`. Keep the inner runner's `--configuration-cache --parallel --max-workers=3 allWork` and add `--isolated-projects` for strict runs. Capture runner output, request bodies and receipt milliseconds.
2. **Local starts** — For explicit runs replace graph traversal in [GitHubChecksPlugin](../../tools/github-checks-plugin/src/main/kotlin/com/zegreatrob/tools/checks/GitHubChecksPlugin.kt) with root-local `tasks.configureEach`, `usesService` and an always-true `onlyIf` calling `service.get().started(path)` for tasks with actions. Apply Checks once by ID. Register a second binary project plugin in the temporary module and apply `plugins { id 'probe.observer' }` in other/build.gradle via TestKit's plugin classpath. Each additional participating project needs that convention. It captures `project.gradle.buildPath.removeSuffix(":") + task.path` locally and uses the same predicate pattern to write that path to a unique temporary file and rename it with a .ready suffix. No task actions changed.
3. **Root reporter** — Before each build the launcher creates a private empty directory, passes its absolute path as PROBE_DIR via withEnvironment and deletes it recursively in finally. Read it at execution time. Only file contents cross builds. Ignore marker I/O failures and always allow execution. At each [Reporter](../../tools/github-checks-plugin/src/main/kotlin/com/zegreatrob/tools/checks/Reporter.kt) update, scan ready files inside synchronized [Activity.summary](../../tools/github-checks-plugin/src/main/kotlin/com/zegreatrob/tools/checks/Activity.kt). Insert unseen paths once using marker age for elapsed time. Track completed descriptor.taskPath values in record and exclude them on every scan so retained markers cannot revive finished work. Keep the root completion listener, check creation and finish flow unchanged.
4. **HTTP result** — Compare the local API's request times with the unchanged task actions' wall clocks. Inspect raw active keys too because final rendering hides running rows and the test parses paths into a set.

## Evidence walkthrough

- **Consumer** — The original root-only consumer passed without isolation. With strict isolation Gradle rejected access to tasks created by other projects and discarded the cache entry. With explicit participation both parallel invocations succeeded, stored then reused the entry and reported no isolation problems.
- **Local starts** — Each explicit invocation used a different directory with exactly one ready record for `:other:work`. Both directories were gone after teardown. Both actions printed the same start millisecond within each run.
- **Root reporter** — Raw active keys went from both paths to only `:work` to empty on both explicit runs. In a fresh strict control removing only the observer, the directory stayed empty. The first PATCH at +10017 ms showed only `:work` while included work ran until +12579 ms. Its completion still appeared at +20028 ms and all three finished successfully.
- **HTTP result** — In each pair one POST per invocation produced distinct external IDs and three PATCHes to /1 then /5 respectively. In all four runs the first update showed both paths once, the next showed only `:work` and one executed `:other:work`, and the last showed no running rows, success and one execution each for those paths and `:allWork`. Times below are milliseconds from task start.

| Consumer | Both PATCH | Included end | Root-only PATCH | Root end | Final PATCH |
| --- | ---: | ---: | ---: | ---: | ---: |
| Baseline fresh | 10013 | 12516 | 20022 | 22513 | 22537 |
| Baseline reused | 10007 | 12505 | 20016 | 22505 | 22514 |
| Strict explicit fresh | 10017 | 12514 | 20024 | 22516 | 22534 |
| Strict explicit reused | 10008 | 12505 | 20016 | 22505 | 22518 |

## Limits

Remove only the root work dependency from allWork with the observer enabled. In a fresh strict run the included marker existed, but the assertion requiring a live PATCH during the action failed. The first POST arrived **157 ms after** the included task ended. The sole PATCH reported two completions and success. The lazy root service had no early root task to start it. A file can buffer a start but cannot wake that service.

This rules out this setup as a general replacement. It does not establish that every transport fails. Untested cases include independent plugin resolution outside TestKit, skipped tasks and predicate ordering, concurrent invocations, interrupted cleanup and marker overhead at scale. The launcher must supply a fresh shared directory even on cache hits.

## Execution log

- 2026-12-18 — TOOL-125 found that the root plugin cannot attach start predicates to foreign tasks under strict isolation. Explicit participation could avoid that access. Whether independent builds can deliver starts to one reporter remains open.

- 2026-12-18 — Confirmed the overlap and omission controls above. The included-only control changed the recommendation to wait. TestMints review checked receipt ordering, duplicate rows and raw state. Gradle and refactor review traced local predicates through the file handoff and lazy service lifecycle. Kept the evidence only.
