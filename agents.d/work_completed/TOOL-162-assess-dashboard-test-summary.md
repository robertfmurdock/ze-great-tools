# TOOL-162 — Assess Dashboard Test Summary for the January major release

**Work card protocol: 6**

## Goal

A team looking at test results from several parts of a project wants to know how many tests passed, failed or were skipped and whether the picture is complete.
Give RoB ranked advice for January 2027. Keeping current behavior is a valid finding.

## Pass 1 — Imagine

Start a fresh subagent with no inherited conversation (`fork_turns="none"`). Send only the quoted brief below. Omit the title, card, repository context and your own suggestions.

> A team looking at test results from several parts of a project wants to know how many tests passed, failed or were skipped and whether the picture is complete.
>
> Use only this brief. No tools, research or file access. Challenge the premise if you like. Dream up a few genuinely different experiences, including one where the job disappears or no dedicated tool exists. Show what the person does and sees. Which is most exciting? Which is simplest? Feel free to invent possibilities. Label assumptions about people and avoid claims about existing products. Keep it short.

Record the initial ideas in the execution log before evaluating them. Keep the original framing visible even if the investigation changes your mind.

## Pass 2 — Investigate

Use evidence already at hand, like repository examples, CI workflows, tests and documented commitments. No user testing needed. Where visibility ends, label your assumptions and keep going. A missing example here tells us little about outside users.

Compare the sketches with today’s experience. Where does work disappear, and where does it move to another person or into the implementation? Keep promising ideas that are impractical today with a note on what would have to change. Only recommendations go to implementation cards.

Treat these questions as optional leads. Can a build owner provide trustworthy test totals with fewer places to register reports and dependencies? What if adding a build to the dashboard took no extra reporting configuration? How would a reader notice that an entire shard was missing?

## Flow

Follow the [plugin guide](../../tools-plugins/dashboard-test-summary/README.md) and run `./gradlew check dashboardTestSummary --continue` in a fixture. Trace enabled test XML through project counts and `dashboardTestSummaryCounts` into `build/dashboard/test-summary.json`, then the Actions artifact a dashboard reads.

## Constraints and acceptance evidence

Apply all [TOOL-155 assessment criteria](TOOL-155-plan-january-major-release-assessments.md#constraints-and-acceptance-evidence) to this workflow. Treat these leads as questions.

- Compare explicit `includedCounts` plus task dependencies with a custom `reports` provider and with uploading raw XML for downstream aggregation. Can the producer supply ordering and location once? Check included builds, isolated projects, downloaded shards and what a downstream reader cannot infer.
- Trace Gradle/JVM discovery separately from merging and schema v1 output. Contrast failed assertions with missing or stale XML and a rerun with a new attempt ID. Show when totals remain usable, when no summary is safer and why a local report cannot stand in for Actions evidence.
- Identify which decisions and scenarios could stand alone in common Kotlin and which require Gradle or the host. Justify keeping JVM-only code where appropriate. Read a representative test and show how its setup and assertions expose or obscure the caller’s risk.

## Outcome

**Advice for January 2027 — keep the public contract.** The biggest unknown is what a team expects the number to cover. A local root dry run at 1e506833 scheduled :tools-plugins:test but only three included counts producers, excluding tools-plugins. Even here “all of check” and “participating reports” differ. The adjacent ze-great-dashboard checkout at 50dc129 enables test_results for Dashboard, not Tools, in boards/ze-great-team.yaml lines 61–77. Neither deployed boards nor outside users were surveyed. A commitment to every check task would put defining and reconciling the roster first. Evidence of dynamic matrices with no stable paths would weaken the second recommendation.

| Rank and decision for RoB | Benefit and risk | Complexity removed now | Effort and migration |
| --- | --- | --- | --- |
| 1. [Pair each build with its file](../work/TOOL-175-bind-included-dashboard-counts.md) | Every composite like ours avoids independent lists drifting and quietly reusing old results | Three paths and three dependencies become three names and one mapping | Small Gradle and TestKit change. Opt-in script edit, retain overrides |
| 2. [Document required shards](../work/TOOL-176-dashboard-required-shards.md) | High for known matrices, demand here uncertain. Missing failures become actionable paths | Reuse collector checks instead of writing a validator. Owner still supplies expected names | Small guide and fixture exercise. Opt-in CI layout change |
| 3. Keep explicit participation, JVM plugin and v1 | Protect custom runners, isolated projects and current readers | No second parser, settings hook or protocol transition | No migration |

Both gains are available on the current major. Removing either existing input would save little and strand custom producers. No removal gain or [TOOL-156](../work/TOOL-156-january-major-removals.md) candidate identified. No adoption approved.

## Evidence and component map

1. **Which tests count?** The [root](../../build.gradle.kts#L45) selects tools, tools-tests and command-line-tools separately from check’s broader dependencies. The [project plugin](../../tools-plugins/dashboard-test-summary/src/main/kotlin/com/zegreatrob/tools/dashboard/DashboardTestSummaryPlugin.kt) filters enabled AbstractTestTask instances requiring XML, binds configured output locations to their tasks and adds reports. A custom task’s output provider can carry both path and producer. A downloaded file has no task edge. Without isolation the root applies the plugin to children. Under isolation every child, even an empty one, needs the verification variant. [TOOL-126](TOOL-126-dashboard-summary-isolation.md) records actual illegal child access and missing variant failures.
2. **What crosses a build?** [CollectJUnitCounts](../../tools-plugins/dashboard-test-summary/src/main/kotlin/com/zegreatrob/tools/dashboard/DashboardTestSummaryTasks.kt) deduplicates canonical paths within a project. [JUnitCounts](../../tools-plugins/dashboard-test-summary/src/main/kotlin/com/zegreatrob/tools/dashboard/JUnitCounts.kt) rejects DOCTYPE and unexpected roots, counts testcase elements regardless of suite totals and gives failure/error precedence over skipped or a skip property. project-test-counts.json travels by verification variant to collectDashboardBuildTestCounts. An included root’s dashboardTestSummaryCounts merges local and registered counts into build/dashboard/build-test-counts.json. Both merge tasks target that same path. The outer writer consumes local plus included files directly. Counts carry report count and outcomes, no source IDs. Register a shared producer once at the top. Two nested aggregates containing it cannot be disentangled.
3. **What can a reader trust?** The writer requires at least one report, even if it contains zero cases. It derives total from outcomes. Local v1 lacks identity. Actions requires positive run ID and attempt and nonblank SHA. The [workflow](../../.github/workflows/main.yml#L120) always attempts ci-evidence upload of just test-summary.json and errors on absence. In the adjacent checkout, docs/board-configuration.md lines 424–464 make reading opt-in. packages/server/src/workflow-artifact-summary.ts accepts one configured entry with 64 KiB limits and validates v1. adapters/github-test-evidence.ts matches one artifact and all three run fields, reports counts separately from workflow success and rejects mismatches. This verifies the envelope only. No live upload or deployed display checked.

## Fixture and test walkthrough

Disposable Gradle 9.9.4 composite using checkout plugin, base root with a downloaded pass and skip, included Java build with one JUnit 4 assertion. Used the Flow command, then varied one boundary at a time.

- Local failure returned a failed build. Root project and local build each reported two cases, producer project and build one failure. Final JSON had total 3, passed 1, failed 1, skipped 1 without identity.
- Fixed the assertion but removed the separate dependsOn. Simulated Actions run 42, SHA abc, attempt 1 succeeded with the old failure. Pairing the file with builtBy on attempt 2 yielded 2 passed, 0 failed, 1 skipped. Changing attempt alone cannot refresh inputs. Resolving the conventional path from IncludedBuild.projectDir also worked under isolation with cache storage and reuse. Including tools-plugins source directly failed isolation at its own subprojects group assignment. Used its TestKit classpath to isolate the consumer.
- Removing the explicitly named download failed collection with its path and cleared the previous summary. Restoring it recovered. With a directory containing A (pass and skip) and B (failure), removing B changed 4 cases with one failure to 3 with none, both builds green. XML alone does not fail a build. An absent discovered directory can contribute zero alongside others. A stale file still present in an eligible location can count. Clear runs as a task dependency, so an early configuration failure offers no cleanup guarantee.
- [DashboardTestSummaryTest](../../tools-plugins/dashboard-test-summary/src/test/kotlin/com/zegreatrob/tools/dashboard/DashboardTestSummaryTest.kt#L67) — “a failing included test contributes its XML while the build fails” visibly injects Assert.fail, calls buildAndFail and checks both the specific failed task and exact 1 pass plus 1 failure. Dropping failed XML breaks equality. The companion crash test seeds old XML and attempt 1 JSON, crashes before writing and checks the message and file absence. That catches stale upload even with valid root evidence. The helper hides the root pass and attempt 2. Reading setup as “one healthy root plus crashed producer on retry” explains why simply counting surviving XML is unsafe. “ignores stale XML when a test task disables XML reporting” checks just the root pass. The two shared-build cache scenarios prove one shared skip with explicit top-level registration, without exercising overlapping nested totals.

## Alternatives and ownership

- The live change line saves navigation if CI supplies expected jobs, lifecycle events and incremental results. Today one final artifact supports a final line with completeness unknown. Roll call needs stable shard IDs, owners and an expected set independent of arrivals. Rewind additionally needs retained per-attempt contributions and retry matching. A smaller total alone cannot distinguish a fix from disappearance.
- Zero registration by scanning all included builds would rope in build infrastructure, miss custom output paths and assume every build supplies the task. [TOOL-62](TOOL-62-dashboard-test-summary.md) records the settings approach’s version catalog friction. The local variant already transports a producer and location together within one build. Across builds the task reference gives ordering, while the conventional path still belongs to the caller. A producer-published variant across composites would need reliable substitution and unique coordinates for arbitrary builds. No evidence here that callers can promise either.
- Uploading raw XML avoids local reduction for CI-only teams. It moves parsing, duplicate handling and storage to a new reader, loses local parity and still needs an independent roster and attempt binding. It cannot pass the current single-JSON reader. Conversely, a CI owner with only a go/no-go decision could use job status alone, losing counts and skipped outcomes.
- Common Kotlin could own outcome precedence over normalized flags, addition, zero reports versus zero cases, identity validation and v1 encoding. Shared cases could cover conflicting flags, a split sum and local versus retry JSON. Keep Gradle task graph, variants, cache and TestKit on JVM, DOM hardening and file traversal at the host boundary, environment lookup and artifact selection with their hosts. Only one producer adapter here needs these rules. Revisit commonMain and JVM/Node scenarios if another producer appears. The TypeScript reader validates received evidence independently.

## Execution log

- 2026-12-20 — Independent brief only, before investigation. Assume a team deciding whether to proceed and someone who knows the expected parts. Simplest, the job disappears into a live line on the change. “Waiting for mobile. 842 passed, 2 failed, 16 skipped across 5 of 6 parts.” Click to distinguish running from never started. Or take roll at stand-up with counts or “No report received” on each part’s tile and an owner behind each gap. Most exciting, rewind a run to see failures fall from 12 to 2 because a retry fixed three and seven vanished with a report. Without a roster, “5 parts reported · completeness unknown.”

- 2026-12-20 — Fixture and reader inspection separated run identity from input freshness. Reused existing Gradle wiring and explicit report validation in the two proposals. Whole-change review checked the guide, source, Testmints scenarios, workflow, consumer and cards against the observations. No behavior or test changes. RoB retains the adoption decision.
