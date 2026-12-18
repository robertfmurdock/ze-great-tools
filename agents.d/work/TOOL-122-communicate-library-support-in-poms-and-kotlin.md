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

## Plan

1. Capture current POMs, reconcile overrides with the support inventory and ship verified descriptions across affected publications.
2. Prove the warning and opt-in with Digger, including the supported JSON path. Carry the marker through the remaining justified cross-module APIs and their callers. Document supported alternatives and verify consumers.

## Execution log

- 2026-12-18 — At `91525456`, the [publishing convention](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/publish.gradle.kts) uses the project name as the description. [Work Cards core](../../tools/work-cards-core/build.gradle.kts) overrides it with a feature summary that omits the support boundary. Both paths need review. POM descriptions address discovery and Kotlin warnings address use.
