# TOOL-127 — Preserve subproject dependency fingerprints under isolation

**Work card protocol: 5**

## Goal

Support Fingerprint consumers using Gradle Isolated Projects without requiring this repository to enable isolation.

## Flow

1. **Application** — Apply `com.zegreatrob.tools.fingerprint` at the root. With Isolated Projects, apply it in each selected child too. Otherwise [FingerprintPlugin](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/FingerprintPlugin.kt) installs the internal input plugin in children automatically.
2. **Project inputs** — FingerprintInputsPlugin exposes indexFingerprintInputs as a verification variant. Each child lists its non-test compile classpaths, main sources and published artifacts after their producers run. The index uses local file URIs and stays out of the build cache.
3. **Root hash** — The root selects child paths by includedProjects name (all by default), resolves their indexes and adds the original files to [FingerprintTask](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/FingerprintTask.kt). The existing digest includes root inputs and changes with :app dependencies.
4. **Included builds** — [AggregateFingerprintsTask](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/AggregateFingerprintsTask.kt) still combines the root hash with explicitly configured included builds.

## Constraints and acceptance evidence

Reproduce with `FingerprintDependencyFunctionalTest.root fingerprint reflects changes in subprojects` from [TOOL-124](TOOL-124-evaluate-gradle-isolated-projects.md). Apply the plugin by ID and exercise fresh and reused consumer graphs with isolation off and on. Verify the observable result in both modes, with strict isolation and no reported violations in the opt-in run.

## Outcome

Gradle 9.9.4 TestKit consumers pass with isolation off and on. Repository defaults and fingerprint format are unchanged.

## Execution log

- 2026-12-18 — Gradle 9.9.4 rejected the isolated consumer before reuse. FingerprintPlugin.kt:62 selects all projects and reads child configurations during task creation.
- 2026-12-18 — Reproduced the failure with strict cache checks. The original multi-project test ran only with isolation disabled. As in [TOOL-126](TOOL-126-dashboard-summary-isolation.md), the project plugin runs too late for a settings lifecycle hook.
- 2026-12-18 — Independent compatibility review (about 30 seconds, token usage unavailable) changed the patch. Direct file variants omitted generated sources on a clean build. A failing Java fixture confirmed the omission. The index defers enumeration and tracks paths while the root tracks contents.
- 2026-12-18 — Whole-change Kotlin and Gradle review traced producer dependencies, project selection and task inputs. Testmints review strengthened the aggregate assertion and checked that cache reuse recreates deleted output.

## Test walkthrough

1. **Application** — [FingerprintDependencyFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/FingerprintDependencyFunctionalTest.kt) pairs root-only application with explicit child application under isolation. [cachedFingerprint](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/FingerprintFunctionalTestBase.kt) requires strict cache storage, deletes the output and checks reuse and identical regenerated hashes for each graph.
2. **Project inputs** — `generated child sources reach the root manifest on a clean isolated build` checks the generated Java path in the first manifest.
3. **Root hash** — `root fingerprint reflects changes in subprojects` adds coroutines to :app. `fingerprint ignores unconfigured subprojects` checks stability after editing :ignored-lib and a different hash after editing :app. Both have isolated counterparts.
4. **Included builds** — [FingerprintAggregateFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/FingerprintAggregateFunctionalTest.kt) checks the exact SHA-256 of the sorted, joined local and included hashes in both versions of `aggregateFingerprints combines hashes from included builds`.
