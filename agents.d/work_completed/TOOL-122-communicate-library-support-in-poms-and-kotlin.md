# TOOL-122 — Communicate library support in Maven descriptions and Kotlin diagnostics

**Work card protocol: 5**

## Goal

Let a developer deciding whether to depend on a published artifact recognize its supported uses, then warn a Kotlin caller who reaches into implementation code. Apply the [supported API boundaries](../context/TOOL_DESIGN.md#supported-api-boundaries) reviewed in [TOOL-121](../work_completed/TOOL-121-review-and-correct-public-api-boundaries.md). Keep existing coordinates, dependency resolution and supported calls intact.

## Flow

1. A developer inspects the Maven POM before adding a dependency. The description says what the artifact does and who should use it. For example, `work-cards-core` directs users to the plugin or CLI and explains that standalone use is unsupported. `digger-json` advertises contribution parsing and writing.
2. A Kotlin developer calls a public implementation declaration such as `MessageDigger.digIntoMessage`. A warning from `@InternalToolsApi` explains that the API can change without notice. The developer can choose a supported entry point or explicitly opt in. The dependency itself still resolves normally.
3. A developer uses the [Digger format API](../../tools/digger-plugin/README.md#read-and-write-contributions-in-kotlin) or configures a Gradle task. These paths need no opt-in. Repository adapters opt in where they intentionally use implementation code.

## Constraints and acceptance evidence

- Review the published intermediate modules from TOOL-121. Distinguish implementation-only artifacts from mixed ones. Describe the supported subset of `digger-json` and the role of `digger-model`. Preserve useful plugin descriptions and marker metadata. Keep each description with its owning module and avoid inferring support from artifact names.
- Generate POMs locally with a representative release version. Inspect actual descriptions for each affected publication, including Kotlin Multiplatform root, JVM and JS variants. Compare coordinates, scopes and dependencies with the baseline. No remote publication is needed.
- Prefer Kotlin `internal` or `private` where possible. Use a shared `@RequiresOptIn(level = RequiresOptIn.Level.WARNING)` marker for public declarations needed across module boundaries. Start with one real consumer and choose a marker owner that avoids cycles and unrelated dependencies. Keep opt-ins scoped to intentional callers. Avoid global suppression.
- Trace exposed types before annotating. Protect `ListWorkCardsTask.status`, Digger's `Contribution` and codecs, Tagger's result types and existing migration paths. Preserve existing deprecation diagnostics. Document that warnings can fail builds treating warnings as errors and that Kotlin opt-in does not restrict Java or artifact resolution.
- Compile a separate Kotlin consumer against the produced artifacts on JVM and JS. Show the same implementation call compiles silently before the change, warns afterward with the intended message, and compiles cleanly with explicit opt-in. Verify supported contribution round trips without opt-in and run a Gradle Kotlin DSL consumer with typed Work Cards status. Check the diagnostic itself so a successful compile cannot mask a missing warning.
- Run adapter tests and `./gradlew check -q --console=plain`. Follow [tooling lifetime](../context/TOOLING_LIFETIME.md) for one-off consumer probes.

## Outcome

Maven descriptions identify the supported uses. Kotlin callers can opt in to implementation APIs as described in the [library guidance](../../README.md#kotlin-library-support). No remote publication.

## Component map and test walkthrough

1. **Maven discovery.** Each library configures its own publications, including [Work Cards](../../tools/work-cards-core/build.gradle.kts), [Digger JSON](../../tools/digger-json/build.gradle.kts) and [model](../../tools/digger-model/build.gradle.kts). Compared isolated unsigned Maven local publications at `-Pversion=4.2.1` against `041512fd`. Descriptions changed on 32 of 47 existing POMs (ten root/JVM/JS sets and two Gradle bundles). XML comparison preserved coordinates, existing dependencies and scopes, plugin markers and BOMs. Five libraries add tools-annotations (runtime on roots, compile on variants).
2. **Kotlin implementation call.** [InternalToolsApi](../../tools/tools-annotations/src/commonMain/kotlin/com/zegreatrob/tools/InternalToolsApi.kt) supplies a binary warning marker. The two guides, convention-config, git-adapter and work-cards-core expose it through API dependencies. Digger and Tagger inherit it. Individual caller files opt in. A separate Kotlin 2.4.21 JVM/JS build calling [MessageDigger](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/MessageDigger.kt) compiled silently before, then reported “This implementation API is unsupported and may change without notice” on both construction and digIntoMessage. Function opt-in passed with warnings as errors. The same targets warned on direct GitAdapter and TaggerCore construction and retained the storyId and completion deprecations.
3. **Supported use.** A separate test without opt-in round-tripped a contribution and list on JVM and Node with warnings as errors. [ContributionParserTest](../../tools-tests/digger-json-test/src/commonTest/kotlin/com/zegreatrob/tools/digger/json/ContributionParserTest.kt) checks full equality in canRoundTripSuccessfully and canRoundTripListSuccessfully. An external Kotlin DSL build set [ListWorkCardsTask.status](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/ListWorkCardsTask.kt) to ARCHIVED and printed the archived fixture. Tagger snapshot reasons and lastVersionAndTag compiled silently. [AdditionalTasksFunctionalTest](../../tools-tests/tagger-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/tagger/AdditionalTasksFunctionalTest.kt) checks the legacy and replacement queries against the same tag in versionAndReportTasksReadTheConfiguredRepository.

## Execution log

- 2026-12-18 — At `91525456`, the [publishing convention](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/publish.gradle.kts) uses the project name as the description. [Work Cards core](../../tools/work-cards-core/build.gradle.kts) overrides it with a feature summary that omits the support boundary. Both paths need review. POM descriptions address discovery and Kotlin warnings address use.

- 2026-12-18 — A dedicated [annotation module](../../tools/tools-annotations/build.gradle.kts) avoids cycles and pulling Git or serialization into unrelated guide consumers. The [tools build](../../tools/build.gradle.kts) includes it in fingerprinting and release discovery. Kept the supported contribution codecs, result types, status enum and legacy getter path clear. Concrete Git exceptions used only within git-adapter became internal.
- Whole-change review covered Gradle publication and API dependencies, Testmints assertions, opt-in scope, README inspections and local links. Independent compatibility review found silent standalone construction and changed the patch to mark only the [GitAdapter](../../tools/git-adapter/src/commonMain/kotlin/com/zegreatrob/tools/adapter/git/GitAdapter.kt) and [TaggerCore](../../tools/tagger-core/src/commonMain/kotlin/com/zegreatrob/tools/tagger/core/TaggerCore.kt) constructors on the legacy path. Review timing and tokens unavailable.
- The macOS FSEvents startup message displaced the expected version in four Tagger TestKit assertions. All four passed with file watching disabled in the generated TestKit home and a fresh daemon. No test assertions changed.
