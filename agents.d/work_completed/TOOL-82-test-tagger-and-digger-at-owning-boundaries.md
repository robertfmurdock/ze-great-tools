# TOOL-82 — Shorten checks by testing Tagger and Digger decisions directly

**Work card protocol: 4**

## Goal

Reduce the time to run `./gradlew check` after changes invalidate the Tagger or Digger test suites. Preserve evidence for supported JVM and JS behavior, CLI and Gradle wiring, and Gradle task lifecycle contracts. Follows [TOOL-81](../work_completed/TOOL-81-check-runtime-without-losing-confidence.md), which reduced the cost of individual TestKit builds.

## Flow

- Tagger and Digger CLI commands and Gradle tasks read convention files from the configured repository. Their loaders resolve file precedence. The entry points apply explicit overrides before calculating a version or contribution.
- Tagger reads Git commits after the previous tag and passes them to the increment decision. The entry points report the resulting version and any warnings or failures.
- TestKit executes the Digger contribution and Tagger release tasks with real plugins, covering changed Git state, build-cache behavior, repeat export after a settings change, configuration-cache reuse, and publication ordering after retry.

## Outcome

The same-checkout forced check fell from 270.71 s to 162.05 s, a reduction of 108.66 s (40%). The regular full check passed. Comparisons use warm dependencies and the same `./gradlew check -q --console=plain --profile --rerun-tasks --no-build-cache` invocation. Wall time comes from elapsed process time. Functional and CLI task times come from Gradle profiles and can overlap. Class times come from test XML. The timings are single observations per slice, and the intermediate runs show machine and suite variation.

| Measurement | Baseline | Loader tests | Increment tests | TestKit classpaths |
| --- | ---: | ---: | ---: | ---: |
| Full check wall time | 270.71 s | 278.55 s | 314.41 s | 162.05 s |
| Digger plugin functional task | 122.33 s | 112.68 s | 143.47 s | 51.79 s |
| Tagger plugin functional task | 118.63 s | 123.36 s | 137.01 s | 91.98 s |
| Digger CLI JVM task | 44.51 s | 49.31 s | 66.52 s | 40.63 s |
| Digger CLI JS task | 40.33 s | 41.96 s | 58.96 s | 35.43 s |
| Tagger CLI JVM task | 50.22 s | 57.48 s | 80.12 s | 41.40 s |
| Tagger CLI JS task | 42.82 s | 47.34 s | 65.73 s | 33.60 s |
| Digger freshness class | 67.71 s | 57.48 s | 66.01 s | 3.41 s |
| Tagger additional tasks class | 54.77 s | 54.75 s | 67.75 s | 24.83 s |

The fixture changes gave the clearest reduction. The loader and increment moves reduced expensive invocations and isolated decisions in JVM and JS tests. The intermediate full runs did not establish a wall-time saving from those moves in isolation.

## Component map

- The Digger CLI and Gradle contribution task pass repository file contents into [`loadDiggerConfig`](../../tools/digger-json/src/commonMain/kotlin/com/zegreatrob/tools/digger/json/DiggerConfig.kt). The loader merges `.digger`, commit conventions from `.tagger`, and shared settings in descending precedence. The [Tagger loader](../../tools/tagger-json/src/commonMain/kotlin/com/zegreatrob/tools/tagger/json/ConventionFiles.kt) merges commit conventions from `.digger` with shared settings. The entry points apply explicit overrides.
- Tagger's [`calculateNextVersion`](../../tools/tagger-core/src/commonMain/kotlin/com/zegreatrob/tools/tagger/core/ChangeType.kt) reads the Git range from the previous tag to HEAD and passes the commits, implicit-patch setting, and case-insensitive regex to `findAppropriateIncrement`. The core selects the increment from commit subjects. The caller turns it into a version and applies snapshot rules.
- [Digger freshness](../../tools-tests/digger-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/digger/ContributionFreshnessFunctionalTest.kt) and [Tagger release lifecycle](../../tools-tests/tagger-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/tagger/AdditionalTasksFunctionalTest.kt) run actual Gradle tasks through TestKit. They reuse the existing plugin-under-test classpaths. Tagger’s release dry run still applies both plugins through the included build.

## Test walkthrough

- Digger's [`CurrentContributionTestSpec`](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/CurrentContributionTestSpec.kt) checks the returned contribution. `sharedFileConfiguresDiggerOnlySettings` checks the extracted story ID from a shared file, and `explicitRegexOverridesDiggerFile` checks that the override produces a minor contribution. Tagger’s [`CalculateVersionConventionFileTestSpec`](../../tools-tests/tagger-test/src/commonMain/kotlin/com/zegreatrob/tools/tagger/CalculateVersionConventionFileTestSpec.kt) checks the resulting version in `sharedFileConfiguresCommitConventions` and `configuredRegexTakesPrecedenceOverDiggerFile`. Both shared specs retain duplicate shared-file and malformed JSON diagnostics.
- The [Digger loader tests](../../tools-tests/digger-json-test/src/commonTest/kotlin/com/zegreatrob/tools/digger/json/DiggerConfigTest.kt) check the selected story-ID or minor regex in each competing pair. Tagger’s [`diggerFileOverridesSharedMinorRegex`](../../tools/tagger-json/src/commonTest/kotlin/com/zegreatrob/tools/tagger/json/ConventionFilesTest.kt) checks the selected minor regex. Deliberately reversing the loaders' precedence returned the competing values and failed all four assertions.
- Tagger’s [`versionUsesOnlyCommitsAfterThePreviousTag`](../../tools-tests/tagger-test/src/commonMain/kotlin/com/zegreatrob/tools/tagger/CalculateVersionTestSpec.kt) expects `1.2.4` with a major marker on the tagged commit and patch markers after it. The same shared spec retains the already-tagged HEAD case, implicit-patch option mapping, and custom and unified regex behavior. [`VersionIncrementTest`](../../tools/tagger-core/src/commonTest/kotlin/com/zegreatrob/tools/tagger/core/VersionIncrementTest.kt) checks subject-only classification, competing change types, and the implicit patch contribution of an unlabeled commit alongside an explicit none. Reading the full message, reversing priority, and removing the implicit patch mapping made the four assertions fail.
- Digger’s `contributionTasksReflectNewCommitWithBuildCacheEnabled` and `contributionTasksReflectTagAddedAtSameHead` still compare real Gradle output after Git changes against a forced rerun. `allContributionDataDoesNotRestoreStaleCachedOutput` checks changed label output after deleting the original file with the build cache enabled. `contributionTasksExportOnEveryInvocation` checks both exports after the next run. Tagger’s `generatedDraftSettingControlsReleaseCreation` and `generatedReleaseAssetIsUploaded` check configuration-cache reuse and the resulting command arguments. `githubReleaseWaitsForDistributionsAndRunsAfterPublicationRetry` checks the failed attempt, successful retry, and ordered publication events. `releaseDryRunAvoidsImplicitGitHeadDependency` applies both plugins through composite resolution and checks the dry-run diagnostics.

## Execution log

- Origin: TOOL-81 follow-up identified file-loader seams, a Tagger increment extraction, and expensive TestKit lifecycle fixtures. The forced same-checkout baseline ran on `54a97349`.
- Moved four file-order cases into the loaders. Kept malformed JSON and duplicate shared-file cases at the entry points to retain evidence for surfaced diagnostics. Both loaders passed on JVM and JS after restoring the original precedence.
- Moved four increment scenarios into Tagger core after separating the Git read from the decision. Strengthened the shared range test with a major marker on the tagged commit. The retained entry-point specs continue to exercise option mapping and platform-specific regex behavior.
- Migrated five Digger freshness cases and eight Tagger additional-task cases to injected classpaths. Retained the composite release dry run and kept functional suite ordering because the included builds can still write artifacts used by the injected suites. The first forced run with the fixture changes reported one Digger functional failure. Its XML was overwritten before inspection, so the cause is unverified. Subsequent reports and the complete forced rerun passed.
- Independent Testmints and refactor review found one minor fixture issue. Synthetic commit IDs now distinguish the competing commits. The regular full check passed on the resulting tree.
