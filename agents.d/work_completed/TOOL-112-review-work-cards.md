# TOOL-112 — Review Work Cards source and test cost

**Work card protocol: 5**

## Goal

Review all Work Cards CLI, Gradle plugin, shared core, build and test sources for readability, idiomatic Kotlin, repository norms, Testmints evidence and Gradle practices. Identify duplication by reason to change and measure testing cost. Preserve public behavior.

## Flow

Question → source and test evidence → measured cost → findings → decisions. Follow commands and tasks through shared operations to files and reports.

## Constraints and acceptance evidence

Trace representative success and failure assertions, compare shared rules with independent adapter choices, and use Gradle test reports to locate expensive work. Local timings describe this checkout only. Verify any edits with scoped tests and repository check.

## Outcome

Reviewed the five modules at b3d33fd1. Prioritize [lost links](../work/TOOL-113-work-card-link-destinations.md) and [test sensitivity](../work/TOOL-114-work-card-list-evidence.md). Separate changes cover [test turnaround](../work/TOOL-115-work-card-test-performance.md), [Gradle wiring](../work/TOOL-116-work-card-gradle-test-wiring.md) and [core readability](../work/TOOL-117-work-card-list-readability.md). This investigation changes no executable code.

## Execution log

- Selected the CLI, core, plugin, shared specs and TestKit consumer as the review boundary. Included platform file operations, launchers, fixtures and module build scripts.
- Ran the five test tasks twice and profiled the second run. Checked Gradle's configuration report and exercised generated Markdown in a temporary workspace.
- Distinguished the documented exclusion of spaces from the loss of parenthesized paths without spaces. Split the latter into a defect card.

## Component map and findings

### High priority — links lost before a move

[CLI list](../../command-line-tools/work-cards-cli/src/commonMain/kotlin/com/zegreatrob/tools/workcards/cli/ListWorkCards.kt) and [Gradle tasks](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/WorkCardsPlugin.kt) use [core listing](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCards.kt#L193). Save list output for `agents.d/work/ART-1-(draft).md` as README.md. Both installed JVM and npm launchers reported no incoming links for ART-1. With an angle-wrapped sibling link ending in `.md#goal`, JVM explain reported only `agents.d/work/ART-1-(draft`.

[Outgoing](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/FindWorkCard.kt#L32) and [incoming](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/IncomingReferences.kt#L34) regexes both consume the inner closing parenthesis as the delimiter. Share recognition of the destination. Keep root-relative handling, workspace containment and matching previous locations with their respective readers.

### Medium priority — listing readability and Kotlin style

- ListWorkCards.kt lines 76–137 mix validation, traversal, extraction and display defaults. Replace Boolean takeIf chains with an exhaustive selection. Pass a successful filename match forward instead of matching twice and throwing an unreachable error. NextWorkCard.kt needs the same prefix and digits but can skip unrelated prefixes before overflow checks. Preserve lookup of the original spelling.
- Filtering extracts the selected field again for every survivor. Reuse its nullable result, delay other fields until acceptance, and keep missing labels out of comparisons and completion ordering. Separate private extraction and Markdown helpers. Moving public top-level functions to new files would change JVM owners. Keep compatibility overloads and exact decimal comparison.
- Keep the short stateful scans for Git status/path pairs and fenced headings. Their state spans tokens or lines. Field patterns use a narrower exact section rule. Combining them with explain's heading parser would change behavior.
- Keep Clikt settings and Gradle property binding independent. The CLI owns flag precedence and terminal rendering. Gradle owns lazy task registration and option metadata. Shared field validation, skill prose and install decisions already live in core. Preserve separate example commands, platform file operations and explicit task declarations. A common command superclass would obscure those differences.

### Test walkthrough and sensitivity

- [TestKit](../../tools-tests/work-cards-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/workcards/WorkCardsPluginFunctionalTest.kt) exercises a real consumer. `listingTaskWithFieldReusesConfigurationCacheAndRunsAloneWithJavaApplied` checks reuse, the single task path and actual fallback output. Keep this integrated check.
- [List spec](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCardsTestSpec.kt#L208) `unknownStatusFails` accepts any failure with neither directory present. Silently defaulting to active would still pass. The TestKit list adapter also catches arbitrary runner exceptions. Arrange valid directories and check status-specific evidence. The settings adapter passes status as a flag. The core adapter does its own enum conversion. Neither demonstrates rejection by the settings reader. The separate core numeric sort test repeats a subset of `defaultsToActiveAndSortsByNumericCardNumber`.
- Both CLI field adapters discard exit status on report paths. A process printing expected output before failing would pass. Check success before comparing text. [Field spec](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCardFieldsTestSpec.kt) `filterUsesExactExtractedValueAndExcludesMissing` deliberately collides fallback and actual text. `oldestArchiveEntryUsesLatestMoveAndIgnoresLaterEdits` distinguishes re-entry, edits and uncommitted files. Keep those discriminating fixtures.
- Listing's `titlePunctuationIsEscapedAndLinkTargetsWithSpacesOrParenthesesAreWrapped` checks only emission. [Incoming](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/IncomingReferencesTestSpec.kt) `findsLinksAcrossWorkspaceIncludingPreviousLocation` checks both locations and anchors. [Explain](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ExplainWorkCardTestSpec.kt) `selectedSectionKeepsNestedLinesAndOnlyTheirLocalReferences` checks line numbers and scope. Neither consumes a parenthesized destination.

### Testing performance

Local Gradle profile, 2026-12-16. Run each task with its own `--rerun` in one invocation with `--profile`. Tasks overlap. Elapsed build time was 54.38 s.

| Included build and module | Task | Seconds |
| --- | --- | ---: |
| command-line-tools/work-cards-cli | jvmTest | 53.65 |
| command-line-tools/work-cards-cli | jsNodeTest | 21.74 |
| tools-tests/work-cards-plugin-test | functionalTest | 12.21 |
| tools-tests/work-cards-test | jvmTest | 1.34 |
| tools-tests/work-cards-test | jsNodeTest | 1.03 |

[JVM launcher](../../command-line-tools/work-cards-cli/src/jvmTest/kotlin/com/zegreatrob/tools/workcards/cli/CliRun.jvm.kt) starts a process per invocation. JVM CLI case times summed to 52.86 and 52.89 s, with no single case over a second. Repeated startup is a candidate, not an isolated measurement. Compare bounded parallelism first. Preserve packaged coverage and use task timings because Node XML rounded most direct core cases to zero. No CI speedup inferred.

### Gradle review

Bundled Gradle 9.9.0-nightly guidance dated 2026-09-23. Module scope only. Two high-priority catalog findings, both latent. No observed build failure.

- [TestKit build line 16](../../tools-tests/work-cards-plugin-test/build.gradle.kts#L16) declares testedPlugin without [variant attributes](https://docs.gradle.org/current/userguide/best_practices_dependencies.html#use_attributes_on_configurations). Gradle resolvableConfigurations marked it (n). Request JVM runtime attributes to avoid ambiguous selection. Line 38 also uses eager withType configuration where configureEach suffices.
- [CLI build line 109](../../command-line-tools/work-cards-cli/build.gradle.kts#L109) reads nodeConsumer.get() during configuration. [Defer resolution](https://docs.gradle.org/current/userguide/best_practices_tasks.html#avoid_provider_get_outside_task_action) until execution and verify the actual launcher path. Passing a provider directly to a string environment API can stringify it. Keep the install task input.
- Keep untracked console tasks and install's current-file check. The check lifecycle dependency aggregates verification. Registration stays lazy and the extension supplies properties directly.

## Closeout

Reviewed the card set against source and test results. The defect, test evidence, performance experiment, build wiring and internal refactor can proceed independently. No release, CI or repository-wide build audit was attempted.
