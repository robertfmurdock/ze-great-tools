# TOOL-116 — Make Work Cards test inputs explicit and lazy

**Work card protocol: 5**

## Goal

Resolve a JVM runtime for TestKit and defer CLI launcher path resolution until the test needs it.

## Flow

Gradle resolves testedPlugin into pluginUnderTestMetadata for functionalTest. Separately, installNodeCli provides the installed executable to jsNodeTest.

## Constraints and acceptance evidence

Inspect resolvableConfigurations and dependencyInsight for JVM runtime selection. Run TestKit against that classpath. Confirm the installed Node executable runs with configuration cache reuse and a real path. Keep task dependencies inferred from inputs.

## Outcome

TestKit explicitly requests a standard JVM runtime. Test tasks use configureEach and the Node test resolves its launcher at execution.

## Execution log

- [TOOL-112](../work_completed/TOOL-112-review-work-cards.md) confirmed missing attributes in Gradle's report. Current tests pass.
- Implementation notes — Before editing, dependencyInsight selected jvmRuntimeElements for work-cards-core with every Requested cell blank. The CLI read nodeConsumer during configuration. These are test build settings with no shipped output change. Use Gradle reports and the existing packaged and TestKit tests because another application test would also pass with implicit selection and eager lookup.
- Gradle and Testmints review found both producer dependencies still inferred from inputs. The existing process test fails on spawn errors and checks exact output, so it detects a stringified provider.

## Component map and test walkthrough

- [functionalTest](../../tools-tests/work-cards-plugin-test/build.gradle.kts) consumes pluginUnderTestMetadata. resolvableConfigurations and dependencyInsight showed testedPlugin requesting library, standard-jvm and java-runtime, selecting plugin runtimeElements and core jvmRuntimeElements. Generated metadata included work-cards-plugin.jar and work-cards-core-jvm.jar. The forced TestKit run passed, including [referencesTaskReusesConfigurationCache](../../tools-tests/work-cards-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/workcards/WorkCardsPluginFunctionalTest.kt), which checks reuse and the incoming references heading on a second invocation.
- [jsNodeTest](../../command-line-tools/work-cards-cli/build.gradle.kts) takes installNodeCli outputs and sets WORK_CARDS_LAUNCHER in doFirst. Both forced runs passed, the second with configuration cache reuse. [searchesRealMarkdownButSkipsLinkedFilesAndDirectories](../../command-line-tools/work-cards-cli/src/commonTest/kotlin/com/zegreatrob/tools/workcards/cli/IncomingReferencesCliTest.kt) checks exit zero, the single expected match and empty stderr after [spawnSync](../../command-line-tools/work-cards-cli/src/jsTest/kotlin/com/zegreatrob/tools/workcards/cli/CliRun.js.kt) runs the installed node_modules/.bin/work-cards link from a temporary workspace.
