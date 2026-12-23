# Selective publication ideas

Keep one Tagger version per release. For selective publication, consumers import the [Tools BOM](../tools/tools-bom/build.gradle.kts) and omit versions on covered dependencies. Each constraint points to the version actually published for that module. Consumers should not assume every module exists at the repository version.

The [consumer trial](work_completed/TOOL-138-selective-release-consumers.md) resolved the updated Certifier implementation and the retained Fingerprint implementation together using only the BOM for their versions. Gradle’s plugins block still needs a published version for each plugin ID because project BOM constraints do not select plugin markers.

Before rollout, check that the BOM covers the dependencies consumers should declare directly and decide how users find the applicable BOM when its constraints stay unchanged. [Local upload estimates](work_completed/TOOL-137-central-publication-savings.md) and [registry history](work_completed/TOOL-139-confirmed-publication-history.md) address separate questions. Full publication remains the default.

## Tools as a Fingerprint customer

The [dogfooding review](failure-log.md#tool-271) found two places where replacing Tools code with the [protected selective workflow](work_completed/TOOL-249-selective-release-workflow.md) would change release behavior. Evaluate them independently.

**Version selection.** [Tools preview](../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PreviewPublication.kt) uses [Fingerprint planning](../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationPlan.kt) to advance changed publications and then advance anything that references an advanced version. Maven discovery can find a new module while [selective staging checks](../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationEvidence.kt) still require matching inventories and available retained files. Tools can add a module, retire one if no surviving reference needs it, and retain a verified deferred origin. [TOOL-273](work_completed/TOOL-273-fingerprint-tools-planning.md) records the replay against both selectors. [TOOL-275](work_completed/TOOL-275-tools-selective-publication.md) takes the remaining planning and assignment work through the one-declaration, two-request consumer example.

**Delivery order.** The protected workflow verifies registry delivery before promoting the GitHub release. [Tools distribution](context/GITHUB_ACTIONS_PLAYBOOK.md#stable-distribution) publishes the immutable GitHub release with its signed recovery archive first. During a [quota pause](context/GITHUB_ACTIONS_PLAYBOOK.md#deferred-tools-delivery), even a later release that selects nothing new may need to deliver those original bytes. Explicit deferral proves neither registry availability nor an interrupted upload. An ambiguous attempt requires investigation. [TOOL-274](work_completed/TOOL-274-fingerprint-tools-distribution.md) uses Fingerprint to choose Central staging bytes and Portal retries from published archives and per-origin history.

## Comparison baseline

Use the previous tag and its published GitHub release as the baseline. Selective planning requires a complete, compatible publication fingerprint manifest and version record for that tag. Registry delivery follows GitHub publication. The record describes intent. [Distribution history](context/GITHUB_ACTIONS_PLAYBOOK.md#stable-distribution) supplies separate evidence of channel completion.

- With a valid baseline, plan selectively. For Tools, distinguish [explicitly deferred origins](#tools-as-a-fingerprint-customer) from successful deliveries. Block deployment when a retained origin has neither verified success nor a verified deferral on its channel. Never expand the upload to compensate for uncertain delivery.
- On the first release, or when the previous release is confirmed absent, unpublished or missing required assets, plan a full Tools publication at the next eligible fresh stable version. Do the same for malformed, incomplete or incompatible baseline data, including unknown versions. Record the reason. The resulting complete release becomes the next baseline.
- If access, an outage or an interrupted transfer leaves the baseline uncertain, retry or stop. A failed download or ambiguous 404 alone cannot justify a full upload.

The [release workflow](../.github/workflows/main.yml) asks Tagger for the previous version once and confirms the release listing and asset sizes. Since [TOOL-272](work_completed/TOOL-272-plugin-release-orchestration.md), Fingerprint retrieves the additional version record during comparison when the fingerprints differ. Preserve the [original retrieval guarantees](work_completed/TOOL-152-previous-release-assets.md). Use a fresh directory per attempt and expose each file only after its download succeeds. Each consumer interprets its own files.

## Fingerprint plugin

- [TOOL-142](work_completed/TOOL-142-publication-fingerprints.md) generates a portable manifest of Maven publication files.
- [TOOL-147](work_completed/TOOL-147-compare-publication-fingerprints.md) compares two saved manifests and explains file differences without rebuilding.

## This repository’s release process

- [TOOL-146](work_completed/TOOL-146-release-fingerprint-assets.md) packages the manifest, retrieves the previous GitHub release asset and shows the comparison in CI.
- [TOOL-143](work_completed/TOOL-143-release-publication-versions.md) records the applicable module, BOM and plugin versions in GitHub Releases.
- [TOOL-144](work_completed/TOOL-144-preview-selective-publication.md) owns all selection decisions. It emits one plan and renders the preview from it.
- [TOOL-148](work_completed/TOOL-148-rehearse-selective-publication.md) applies the plan locally, generates metadata and verifies consumers.
- [TOOL-145](work_completed/TOOL-145-selective-maven-release.md) wires the same plan into stable deployment and verifies rollback.
- [TOOL-141](work_completed/TOOL-141-retry-maven-publication.md) covers retaining original publication files and retrying missing deployments during an incident.

## Could another Gradle build use this planner?

The pitch is a Gradle plugin that lets a monorepo publish only the modules needed to deliver a change to consumers. In the [Work Cards trial](work_completed/TOOL-148-rehearse-selective-publication.md), a core change needed a new plugin publication and marker even though the implementation JAR was identical. A planner could explain that chain and assign versions consistently across plugin markers, BOM constraints and multiplatform variants.

One option is a standalone planner with optional integrations. The main coupling risk is requiring consumers to adopt our entire release process to use it.

- Accept a candidate version from Tagger or the build’s own versioning system.
- Accept publication comparisons through a documented format that Fingerprint or another producer can supply. Decide which format to support before exposing it as a public API.
- Combine those comparisons with the dependency graph and previous version record. Produce one plan showing which coordinates advance or retain their versions and why. Check generated metadata against that plan.
- Leave previous-release retrieval, CI orchestration and registry uploads to the consuming build.

### What can a planner infer from published constraints?

**Action Mint needed no extra dependency list for planning.** The [plugin BOM recipe](../docs/fingerprint-plugin-bom.md) made the processor reachable from the plugin marker. A release owner still has to decide whether every changed constraint should reach plugin users. Under that policy a JVM processor edit advanced five Maven coordinates and retained 30.

#### Deriving the assignments

The [earlier rehearsal](#testmints-release-rehearsal) supplied versions by hand across the wider TestMints release. For this trial I used a disposable copy with the feature BOM in `libraries` and Action Mint in `plugins`. I selected the four library projects (including the processor), feature BOM and plugin for Fingerprint, including all their publications. This excludes the umbrella BOM and other plugins. The plugin used one BOM coordinate for its published platform dependency and generated template.

1. Stage those 35 coordinates at 1.2.3 in a file repository. Save the group and artifact to version map and each build's `generatePublicationFingerprints` manifest. Make the platform available to the plugin build.
2. Add a constant in the processor's JVM source set. Run [comparePublicationFingerprints](../tools/fingerprint-plugin/README.md#compare-saved-maven-publications) in each build against its saved manifest at 1.2.3 with the same default targets. Both reports were complete. Only the JVM processor's JAR, sources JAR and module metadata changed.
3. Join the candidate inventories by group and artifact. For each owner, read its generated POM dependencies (including managed imports and constraints) and module component, variant dependencies, constraints and `available-at` links. Keep references to inventory members. Check their versions against the comparison inventory. Seed the advance set with changed coordinates and repeatedly add any owner referencing a member until the set stops growing. Record the first reason for each addition. Assign 1.2.4 to that set and copy other versions from the prior map.

| Advance in discovery order | Evidence in the candidate |
| --- | --- |
| `action-processor-jvm` | Three changed file roles |
| `action-processor` | Root module redirects to JVM via `available-at` |
| `action-mint-bom` | Managed dependency and module constraint on the processor root |
| `action-mint-plugin` | POM import and module platform dependency on the BOM |
| `com.zegreatrob.testmints.action-mint.gradle.plugin` | Marker POM depends on the implementation |

The marker lives in the plugin ID group. The other four use `com.zegreatrob.testmints`. The names above are outputs. The [Tools selection loop](../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PreviewPublication.kt) works across these groups. Its [reader](../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PublicationPayload.kt) filters targets to `com.zegreatrob.tools` and resolves project paths below one directory. The probe used inventory membership and the owning build, project and publication instead. It exercised fixed versions and stable membership. An omitted inventory member can look external.

Following constraints cost **three additional publications** beyond the processor pair. The BOM exposes the update to platform users. The implementation and marker deliver it to users selecting the new plugin by ID. Consumers who never request processing get no processor benefit. The reverse walk leaves the BOM's other inputs alone. All ten publications each of `action`, `action-async` and `action-annotation` stayed at 1.2.3.

#### Checking the plan

I manually applied the map to project versions, BOM constraints and the plugin's generated BOM input. I staged only the processor pair and platform, then the plugin pair. Starting with the 1.2.4 marker and the repository alone, a forward walk recovered all 35 assigned versions. A separate Gradle 9.9.4 build applied the plugin by ID without substitution or a consumer BOM. Both `jsCompileClasspath` and `jvmRuntimeClasspath` selected the three libraries at 1.2.3. The JVM runtime omitted the processor. `kspKotlinJvm` ran with `action-processor-jvm-1.2.4.jar` on `kspKotlinJvmProcessorClasspath`.

In a repository copy I removed the platform import and module dependency from the implementation while leaving the generated code intact. Discovery stopped after two coordinates and failed the expected-map check. The same consumer still ran KSP and resolved the same files. This forced omission shows [check sensitivity](../docs/fingerprint-plugin-bom.md#5-verify-two-independent-contracts). Only the producer can say which dependencies the plugin ought to expose. Publishing the same platform coordinate used by the template restores that handoff.

For an unchanged rerun I saved the edited comparison manifests and compared again at 1.2.3. All 35 were unchanged. With 1.2.5 offered, the plan reproduced the mixed map exactly. Checking comparison descriptors against delivered versions initially rejected the BOM at 1.2.3. Use the comparison versions for that check and the assigned versions for staged metadata.

Compared with hand assignment this removes the need to trace four dependent advances each time. It adds descriptor reading and a graph walk. The producer still selects inventory, declares four constraints and the platform, chooses configuration requests, saves both records, applies versions and stages in dependency order. [TOOL-242](work_completed/TOOL-242-stage-selective-plugin-update.md) delivers an opt-in Gradle capability to generate the plan, apply assignments and stage the additions. TestMints supplies the acceptance scenario. Hosted delivery, conflicting constraints and adoption remain open.

### Assigning versions to existing constraints

**[Policy for existing constraints](context/TOOL_DESIGN.md#selective-publication-of-generated-dependency-requests).** Use `publicationDependency()` when declaring release-managed constraints that supply generated requests. An early callback can update both readers, but the producer already has a single place to express ownership. In the Action Mint plugin subproject, import `com.zegreatrob.tools.publicationDependency` and change the notation in the four-module loop once.

```kotlin
dependencies.constraints.add("runtimeOnly", publicationDependency("com.zegreatrob.testmints:$module"))
```

Keep the returned constraints as the source for `copyTemplates`. Keep the [usual inventory, planning and staging steps](../docs/fingerprint-plugin-bom.md#6-plan-and-stage-a-selective-update-locally). Each new managed module belongs in the loop and publication inventory. No second version table, template edits, consumer BOM or extra release command. The helper uses the included **root** version outside staging. Verify that matches the producer's ordinary default before migrating. Already migrated callers gain nothing from a callback here.

#### What each reader saw

Offline Gradle 9.9.4, local Fingerprint built at `2b215ccc`, disposable TestMints `edb570b0` copy. Selected Action, Async, Annotation, Processor and Action Mint including its marker, default targets. Used the fixture override only to seed the local repository. Paired its actual versions with comparison inventories at 1.4 in a synthetic previous directory. Omitted signing registration and the Plugin Publish plugin for the unsigned comparison and staging runs because disabling sign tasks alone left missing signature inputs. Refreshed the implementation comparison after that change. No hosted release or signing evidence.

An ordinary helper publication and planning used 1.4 for all four requests. Adding one JVM processor source and offering 1.6 advanced processor JVM → processor root → implementation → marker. The other 30 coordinates retained their versions. Unlike the fixture's independently assigned 1.5 processor, the planner gives every advance the same candidate. Reused that plan against fresh copies of the seed, forcing template configuration immediately after declaration.

| Producer choice | Template snapshot in Action, Async, Annotation, Processor order | First observable result |
| --- | --- | --- |
| Keep project-version notation | 1.6 throughout | Staging rejected the implementation POM's Action 1.6, expected 1.0 |
| Helper in the loop | 1.0, 1.1, 1.2, 1.6 | Metadata and consumers passed |
| Register `runtimeOnly.dependencyConstraints.all` before adding constraints | 1.0, 1.1, 1.2, 1.6 | Same results and byte-identical implementation JAR |
| Apply the same assignments after realizing `copyTemplates` | 1.6 throughout | Metadata passed. JVM compile classpath resolution failed on all three missing 1.6 libraries |

[Included-root staging](../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/RootSelectivePublication.kt) sets project versions and [assignments](../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/StageSelectivePublication.kt) after root evaluation, before child scripts. The probe installed the listener in the plugin child only with a nonempty map, selected the group and loop names, looked up each coordinate and called `version { require(target) }`. The returned objects already showed assigned values. The template copies strings when its configuration action runs. Later mutations reached publication descriptors but left those strings in generated Kotlin unchanged.

From the marker, POM-only and module-preferred walks each recovered the four direct constraints. Following both formats including multiplatform redirects matched all 34 plan entries even in the late case. Separately, for both successful paths a standalone consumer applied the ID directly and in a child after root `apply false`, without substitution or a BOM. JVM compile/runtime and JS compile selected 1.0, 1.1 and 1.2. JVM KSP resolved processor 1.6 and generated `AddDispatcherExecuteKt.kt`. JVM runtime excluded the processor. After promoting the plan and inventories, offering 1.7 unchanged retained all 34 and staged no publications.

#### Where selection fails

An inventory-and-project-version filter mapped both a managed Action 1.6 and an intentional fixed Action 1.6 to 1.0. On `strictly("1.6")`, calling `require("1.0")` also cleared strictness. A different group with the same artifact stayed untouched. An absent managed coordinate looked equally external and silently stayed at 1.6. The helper failed during configuration naming the missing assignment. [Descriptor verification](../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationReferences.kt) ignores unknown coordinates and checks internal versions, so even an explicitly excluded internal pin that disagrees with the plan needs policy reconciliation before publishing.

A configuration-wide opt-in saves the notation edit only if the producer reserves that configuration for managed constraints and keeps future pins out. Otherwise it needs explicit membership, rejection of unsupported rich versions and missing assignments, and installation before any reader snapshots values. Selecting each declaration already costs the helper edit. For this producer there is no remaining integration gap that warrants another API. Keep the consumer check alongside metadata verification whichever path supplies the versions.

### Declaring generated requests from scratch

**For a new producer, group fixed runtime constraints by where the plugin adds them.** Each module has one entry. The release owner can follow it from the marker and the plugin author controls its destination. Keep a shared platform when other consumers use its alignment. A direct dependency is appropriate when the plugin itself needs the library at runtime.

#### Producer changes from TestMints af213ca

Before migration, the published plugin convention used `rootProject.version` as the `copyTemplates` input and `TESTMINTS_BOM_VERSION` replacement. Both templates exposed `PluginVersions.bomVersion`. Action Mint interpolated it into three common main requests and one processor request. Mint Logs repeated one request at four sites. Neither implementation published those relationships.

For every option keep the [root and CI changes](../docs/fingerprint-plugin-bom.md#what-changed-in-the-testmints-rehearsal). Upgrade Fingerprint on all three roots. Keep the included builds and eleven library source projects. Select those eleven and the umbrella in the library publication inventory, both plugin projects including markers in the plugin inventory. Replace both umbrella plugin version strings with `api(publicationDependency("com.zegreatrob.testmints:<plugin-artifact>"))`. Keep the umbrella's existing library constraints. Give plugin resolution of staged libraries or platforms access to the staging repository in plugin build settings. Constraints alone need no artifacts to generate the strings.

In the shared convention keep the Copy task, UTF-8, template directory, output and generated source wiring. Remove the old input and filter. Add this producer-local function in convention Kotlin source and import it in both plugin builds.

```kotlin
fun Project.requests(tokens: Map<String, String>) {
    tasks.named("copyTemplates", Copy::class.java).configure {
        inputs.property("requests", tokens)
        filter(mapOf("tokens" to tokens), ReplaceTokens::class.java)
    }
}
```

Use Gradle's `Project`, `org.gradle.api.tasks.Copy` and Ant's `org.apache.tools.ant.filters.ReplaceTokens`. In each plugin build import `com.zegreatrob.tools.publicationDependency` and declare the managed requests before task realization. This small adapter reads only the constraints it adds. It never resolves the classpath. Comma separation here assumes fixed coordinates without commas.

```kotlin
fun managed(vararg names: String) = names.joinToString(",") { name ->
    val c = dependencies.constraints.add("runtimeOnly", publicationDependency("com.zegreatrob.testmints:$name"))
    "${c.group}:${c.name}:${c.version}"
}

// action-mint-plugin/build.gradle.kts
requests(mapOf(
    "MAIN" to managed("action", "action-async", "action-annotation"),
    "KSP" to managed("action-processor")
))

// mint-logs-plugin/build.gradle.kts instead
requests(mapOf("LOGS" to managed("mint-logs")))
```

In Action Mint's `PluginVersions.kt` template replace the version with `val main = "@MAIN@".split(',')` and `val processor = "@KSP@"`. Inside the existing Kotlin Multiplatform callback use these two routes.

```kotlin
configurations.matching { it.name.startsWith("ksp") && it.name != "ksp" }.all {
    dependencies.add(project.dependencies.create(PluginVersions.processor))
}
PluginVersions.main.forEach { dependencies.add("commonMainImplementation", it) }
```

Mint Logs needs just `val logs = "@LOGS@"`. Pass `PluginVersions.logs` to JVM `testImplementation`, JS `hooks` and both JS and JVM test source set implementation calls. Keep hook extraction and test setup unchanged.

#### What changes with the alternatives?

| Choice | Initial difference from the grouped example | Adding an already inventoried module |
| --- | --- | --- |
| Grouped constraints | Zero new publications. Five names across two scripts, no repeated request list. The probe repeated the small adapter in each script. | Append one name for common main. No convention, template or plugin edit. The scalar KSP and Logs examples need a split and loop when growing into lists. A new destination needs its own wiring. |
| [Action Mint platform](../docs/fingerprint-plugin-bom.md#2-use-the-same-coordinate-twice) | Add one project to library settings and inventory, one Java platform Maven publication and four API project constraints. Use one assigned BOM coordinate for both implementation platform and template. Add the platform to common main and each KSP graph, retaining all four names as versionless requests. | Add a platform constraint and a plugin request. The platform cannot tell the plugin which members to request or where. An existing shared platform saves the project and publication setup. |
| Mint Logs direct | Zero new publications. Replace the constraint with `val logs = publicationDependency("com.zegreatrob.testmints:mint-logs")`, `dependencies { runtimeOnly(logs) }` and `requests(mapOf("LOGS" to logs))`. Same four consumer sites. | A second library needs another dependency and a way to pass and consume it. The direct approach still loads every requested library into the plugin classpath. |

A new publication also needs inventory coverage in every design. The umbrella's membership serves its own consumers. Reusing a broad platform solely for discovery would also connect unrelated changes to the plugin.

#### Discovery and execution checks

Offline Gradle 9.9.4, disposable copies of the [TOOL-249 producer](work_completed/TOOL-249-selective-release-workflow.md) and local TestMints fixture artifacts. Compared both pairs from the same producer using the same token map mechanism. Supplied the helper's assignment map directly and published a local platform with the equivalent four fixed constraints. Versions below identify independent fixtures, not a single planned release. No signing, hosting or sibling edits.

- **Discovery.** Both markers had POMs pointing to implementations. For Action Mint 2.1 the implementation POM's dependency management and runtime module constraints exposed Action 1.0, Async 1.1, Annotation 1.2 and Processor 1.5 directly. For 2.3 the POM import and module platform dependency led through BOM 2.0 to the same four. Mint Logs 2.1 exposed `mint-logs:1.2.3` as a constraint in both. Direct 2.3 exposed `mint-logs-jvm` in the runtime POM and the multiplatform root in module dependencies. [Fingerprint reads both](../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationReferences.kt).
- **Execution.** A separate Kotlin 2.5.0 build applied both IDs without substitution or a consumer BOM. Clean `verifyAction` runs resolved the three versions on JVM and JS compile classpaths, processor 1.5 on JVM KSP, generated `AddDispatcherExecuteKt.kt` and excluded the processor from JVM runtime. Inspected JVM and JS test compile files and JS hooks for Mint Logs 1.2.3. Only the direct variant pulled Mint Logs, Standard and Report JVM artifacts into `buildEnvironment`. This checks resolution, not browser execution.
- **Drift.** Action Mint 2.2 hard-coded processor 1.3 in the template while publishing 1.5. Both metadata paths still said 1.5. KSP and JVM compilation succeeded. Only comparing the actual processor classpath with 1.5 in `verifyAction` caught the old, available version.
- **Isolation.** Adding Standard to MAIN at fixed plugin version reran Action Mint's copy, compile and JAR tasks. All three Mint Logs tasks stayed up to date. For actual processor selection reuse [the constraint plan](#what-each-reader-saw) and [the platform release](work_completed/TOOL-249-selective-release-workflow.md#execution-log). Both advanced the processor pair and Action Mint pair. The full platform run also advanced the feature and umbrella BOMs, retained Mint Logs and ran its Kotlin compilation during planning with its JAR up to date. The smaller constraint plan excluded Mint Logs and the umbrella. The [full grouped rehearsal](#releasing-the-two-plugins-independently) below checks both together.

### Releasing the two plugins independently

**Both plugins can advance independently with the shared umbrella.** The first switch costs two plugin releases. After that a processor edit reaches only Action Mint, a logging edit reaches only Mint Logs and a Minspy edit reaches neither. The umbrella advances with each changed set. This is a local adoption rehearsal. RoB owns the decision to migrate TestMints.

#### One-time changes

Start at TestMints `af213ca516adf244a4d9a59bc5d2d96f28cc0ccd`, Gradle 9.9.4, macOS arm64, default targets. Use a fixed absolute source path across clean exports because KLIBs contain checkout paths. I used the packaged Fingerprint JAR from the Tools workspace at `0a84af76` (SHA-1 `2febb1cf0b5b7985b0154450c9f76f00a030014d`). Keep the repositories and release assets outside the export.

1. **Inventory before migration.** Upgrade Fingerprint 5.11.1 in all three version catalogs (root, libraries and plugins) to the same build containing the [root workflow](../docs/fingerprint-plugin-bom.md#run-the-composite-release-from-a-clean-checkout). The fixture loaded the JAR on each buildscript classpath and applied the ID directly. Keep root settings, included builds, library settings and source fingerprint lists. Set library `publicationProjects` to the existing eleven names plus `testmints-bom`. Exclude `test-balloon-example`. Set plugin `publicationProjects` to `action-mint-plugin` and `mint-logs-plugin`. Keep pluginMaven and both markers. Add `maven { url = uri("../../repo") }` in plugin settings under dependency resolution for staged artifacts. Constraints themselves require no library download.
2. **Root and umbrella.** Use the linked root call after `fingerprintConfig`, with persistent sibling directories `repo`, `central` and `portal`. Use the [draft assets and publication wiring](../docs/fingerprint-plugin-bom.md#deliver-selected-publications-to-local-destinations). Preserve the digest and manifest. In `libraries/testmints-bom/build.gradle.kts` retain all eleven project constraints and switch the two plugin strings to the explicit helper as [shown above](#producer-changes-from-testmints-af213ca). No second platform or new publications.
3. **Bootstrap once.** Keep the old templates and plugin code. Publish uniform 1.2.3 to the local Central repository. I requested `:<build>:<project>:publishAllPublicationsToCentralRepository` for all 14 selected projects in one invocation. Copy the same repository to staging and both implementation and marker trees to the Portal snapshot. Run `./gradlew --offline --no-configuration-cache -Pversion=1.2.3 captureUniformRelease --uniform-version=1.2.3`. Capture verified 474 Central files and 12 Portal files. Put `build/uniform.record` as `release.record` and `build/delivery.tsv` under the simulated published tag 1.2.3.
4. **Switch producers.** Apply the [convention, build scripts, templates and plugin code](#producer-changes-from-testmints-af213ca) together. The same map drives the Copy input and filter. Each build script owns its requests. Subsequent edits to an existing library need no version changes in either plugin. Add a managed main dependency once to MAIN. A new destination also needs a token and consuming code.

#### Stable release loop

In `.github/workflows/main.yml` keep the previous tag in `GITHUB_ENV`, reuse it for diagnostics, preserve aggregate comparison and Tagger calculation, and [export alongside stable verification](../docs/fingerprint-plugin-bom.md#run-the-composite-release-from-a-clean-checkout). Keep snapshots separate. Plan before the approval gate and use the explicit pause decision when paused. Seven top-level Gradle requests including results collection, one more than the ordinary six without the repeat diagnostic lookup. A full uncached check adds five Mint Logs and three signing TestKit builds by source inspection.

For a local replay use a fresh source copy for every row. Supply the previous published tag and a fresh stable candidate. Use separate CI steps or load the two exported values between commands as below. A local stand-in for `gh release view` returns `false` for isDraft only for published tags. Its download operation copies the requested asset from that tag's directory.

```sh
export GITHUB_ENV="$PWD/../env-$TAGGER_VERSION"
./gradlew --offline --no-configuration-cache -PpreviousTag="$PREVIOUS_VERSION" \
  -Pversion="$TAGGER_VERSION" exportSelectiveComparison
# Local simulation only, using a fresh file written by the export task
set -a
. "$GITHUB_ENV"
set +a
./gradlew --offline --no-configuration-cache -PpreviousTag="$PREVIOUS_VERSION" \
  -Pversion="${FINGERPRINT_COMPARISON_VERSION:?}" planSelectivePublication --candidate="$TAGGER_VERSION"
./gradlew --offline --no-configuration-cache -PpreviousTag="$PREVIOUS_VERSION" \
  -Pversion="$TAGGER_VERSION" -PselectiveDelivery=approved release
```

After successful local publish, copy `build/selective/{release.record,delivery.tsv}` into the candidate's published directory for the next export. The fixture used a Copy finalizer for this handoff. Each export returned 1.2.3 and the previous record's digest. No assignment files edited or plans carried forward.

#### Planned and delivered versions

Each row inherits everything omitted. All versions share the prefix `1.2.`. A pair means implementation and marker. Columns show the versions an independent consumer should request after delivery.

| Candidate and edit | Maven advances (staging and Central) | Portal projects | Action pair | Processor | Logs pair | Logs library | Minspy | Umbrella |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 3 uniform | 107 seeded | both seeded | 3 | 3 | 3 | 3 | 3 | 3 |
| 4 migrate | 5 | both | 4 | 3 | 4 | 3 | 3 | 4 |
| 5 processor JVM | 5 | Action | 5 | 5 | 4 | 3 | 3 | 5 |
| 6 logging common | 13 | Logs | 5 | 5 | 6 | 6 | 3 | 6 |
| 7 Minspy common | 11 | none | 5 | 5 | 6 | 6 | 7 | 7 |
| 8 unchanged | 0 | none | 5 | 5 | 6 | 6 | 7 | 7 |

To reproduce the edits, append a distinct `internal const val` set to 2 in turn to JVM `ActionMintProcessorProvider.kt`, common `StructuredLoggingTestMintsReporter.kt` and common `SpyData.kt`. Keep earlier edits. Reuse the last source unchanged for 8.

The exact inventory uses group `com.zegreatrob.testmints`. Expand each of `action`, `action-async`, `action-annotation`, `async`, `minassert`, `mindiff`, `minspy`, `mint-logs`, `report` and `standard` to the unsuffixed artifact plus suffixes `-iosarm64`, `-iossimulatorarm64`, `-js`, `-jvm`, `-linuxarm64`, `-linuxx64`, `-macosarm64`, `-mingwx64` and `-wasm-js`. The eight families outside the table stay at 1.2.3, including all three Action main requests. Processor means `action-processor` and `action-processor-jvm`. Add `testmints-bom`, `action-mint-plugin`, `mint-logs-plugin` and markers `<id>:<id>.gradle.plugin` for `com.zegreatrob.testmints.action-mint` and `com.zegreatrob.testmints.logs.mint-logs`.

#### How to verify the result

- Compare all 107 rows of `build/selective/plan.tsv` with the published record, the expected map above and the exact POM paths at each destination and staging. Check file hashes in the proof and every Gradle module `available-at` version and target path. In 5 only JVM processor files changed directly. The root followed its JVM redirect, Action Mint followed the root, the marker followed the implementation and the umbrella followed the processor. In 6 and 7 all ten publications of the edited family changed. Count executed uploads separately from producers. Even in 6, Action Mint's Copy and JAR ran during planning and release with compilation restored from cache.
- For each plugin follow the marker POM to its implementation. Compare the five requests across POM dependency management and Gradle module constraints with the record. Check both paths again after every change. Read generated library versions independently of the plugin version. Check all 13 umbrella constraints in both formats as well.
- In a separate Kotlin 2.5.0 build restrict TestMints modules and IDs to the local Central snapshot. Apply both IDs at the table versions without substitution. Configure JVM and JS Node. On each clean run assert the three Action versions on both compile classpaths, check `kspKotlinJvmProcessorClasspath` for the exact processor and exclude root and target processor from JVM runtime. Compile an annotated `Add` calling its generated `wrap()`. Check `AddDispatcherExecuteKt.kt`. Resolve the Mint Logs JVM JAR and JS KLIB at the expected version on test compile classpaths and the JS KLIB on `hooks`. Process JS test resources and inspect both browser Mocha and Karma scripts. No consumer BOM on these paths.
- Independently resolve a JVM runtime configuration with the umbrella platform plus versionless implementation modules, processor, Mint Logs and Minspy. Assert all five selected versions before resolving files. The four clean consumer runs and both metadata paths matched the table. The [stale processor control](#discovery-and-execution-checks) explains why compilation alone cannot establish this.

#### Cost and limits

The rehearsal used two successful bootstrap requests, five sets of export, plan and release, and four separate consumer requests. Zero nested Gradle requests. Two failed bootstrap selectors (root task absent, example unpublished) and two failed release attempts brought the actual total to 25. The processor run hit a Kotlin/Native cache lock after four staging uploads. Reusing the plan and staging with a writable disposable `KONAN_DATA_DIR` uploaded only the missing umbrella to staging and delivered all five. Use a writable native cache from the start.

These are local results. The fixture used file repositories named Central, a Portal task copying implementation and marker bytes, a simulated published-tag directory, disabled Git and GitHub actions and Sonatype close, and omitted signing and contribution reporting. It simulated an unpaused gate and supplied stable candidates even on replay. Preserve real gates. Verification ran only the export portion of the CI build. This leaves aggregate policy, the full TestMints suite, relocation, browser execution, signatures, hosted credentials, publication and remote visibility unverified. No extra assignment handoff or Tools change was needed to repeat the local flow.

#### Fresh runners and checkout paths

**Checkout portability is required.** RoB approved this requirement on 2026-12-22 in [TOOL-256](work_completed/TOOL-256-selective-checkout-relocation.md). The fixed path below is a local control. [Portable output and source lookup](work_completed/TOOL-262-portable-klib-output.md) landed locally in TestMints. The [broad release](work_completed/TOOL-261-selective-js-packaging.md) passed locally. RoB owns migration. Preserve the [verification aggregate](work_completed/TOOL-260-selective-aggregate-handoff.md) from **before** selective assignment.

The TestMints revision above uses `ubuntu-latest`, checkout v7 with no path override, Zulu 21 and setup-gradle caching. [GitHub hosted VM paths can change](https://docs.github.com/en/actions/reference/runners/github-hosted-runners#file-systems). [Azure checkout](https://learn.microsoft.com/en-us/azure/devops/pipelines/yaml-schema/steps-checkout?view=azure-pipelines) starts at the [agent workspace](https://learn.microsoft.com/en-us/azure/devops/pipelines/agents/agents?view=azure-devops). [GitLab](https://docs.gitlab.com/ci/runners/configure_runners/) defaults to unique subpaths. [CircleCI](https://circleci.com/docs/reference/configuration-reference/) accepts an explicit absolute working directory. A relative checkout setting alone cannot pin a variable parent. An isolated container with a fixed mount could do so. Check the actual physical root before comparison and stop on drift before approving publication. No hosted runner or container was tested.

**Replay.** Use the grouped fixture above, offline, unsigned, Gradle 9.9.4 on macOS arm64 with Corretto 22, Kotlin 2.5.0 and default targets. Use `--no-configuration-cache --no-build-cache` throughout, a writable Native distribution and ordinary dependency caches. Start each row with no project outputs, Gradle project state, previous plan or assignment files. A and B were `/private/tmp/t256.DEfH/runner{1,2}/work/testmints/testmints`. The sibling roots model a one-character parent change while keeping the workspace suffix fixed. They do not estimate how often a provider moves a checkout.

1. At A capture 1.2.3 and deliver the grouped migration at 1.2.4. Copy the external repositories, published record, proof and aggregate pair for B. Both copies verified all 474 Central and 12 Portal hashes. The 1.2.4 record SHA-256 was `97e519321c27b5cc6c36536064e05eaef579f717747b49393260dd03bcfcd062`.
2. Run `compareAggregateFingerprints -Pversion=1.2.4 -PfingerprintCompareToFile=<absolute saved digest path>` before export. Independently force candidate 1.2.5 through the stable loop at comparison version 1.2.3. For the edit append `internal const val processorRevision = 2` to the JVM provider above.

| Clean input | Aggregate SHA-256 at 1.2.4 | Direct + referenced advances | Portal projects planned |
| --- | --- | --- | --- |
| A | `ed20491a162aeacf53982b4f556eee58c1157018dbc7c0aa9c20fc3f8166b085` | 0 + 0 | none |
| B | `4cc7388add90e1224f8aa484aa5e076f7f0da1b82697070dac24d042b4f07be6` | 80 + 25 | both |
| A edited | `8c8910d967b93786e253c3fddb13991c304cd9e99e3accf4ba392e2adb5f68fe` | 1 + 4 | Action |
| B edited | `ec54d0a1d69c071929e55b6f8723898c3567de318e8737d90f3212dc3c83838b` | 81 + 26 | both |

**Two independent causes.** The release task regenerated the 1.2.4 aggregate at mixed versions (`e6fbb8f3ff8e8ee3a87f277c7fd58190ffcbedb2bb84f57c1232cec51dff0d59`). All four comparisons failed on digest inequality. CI would pass false to Tagger's force-snapshot option, leaving stable eligibility to the other gates. Even A differed in 104 artifact and ten classpath rows plus both generated PluginVersions sources. Retained libraries use 1.2.3 filenames and generated requests in release, while clean comparison uses 1.2.4 everywhere. Both plugin JAR hashes changed. The uniform publication inventories still retained all 107.

Moving A to B changed 88 aggregate KLIB rows (including eight for the unpublished example) and ten `classpath|main` rows. Of 474 publication files exactly 80 KLIBs and their 80 Gradle modules differed. In all ten families above every target except JVM and the root changed. All 80 archives differed in `default/ir/strings.knt`, eight also in the inline-function string table and 20 in the manifest. The string tables differed only by the runner digit. JS manifest IR and KLIB fingerprints and module file checksums illustrate the downstream effect. Action JS at 1.2.3 went from 9,318 bytes (`bc004e3e…`) to 9,316 (`47dcafc3…`). The roots follow target redirects and JVM publications reference their roots. Add both plugin pairs and the umbrella. Only the processor pair stays put. Editing the provider at either path adds exactly its source and JVM JAR to the aggregate differences and changes JVM binary, sources JAR and module in the publication inventory. Follow the processor references above. B therefore requests 105 extra Maven publications unchanged or 102 extra edited, with two or one extra Portal projects respectively.

**What actually ran.** At B the edited release staged 34 (Action, Action Annotation and Action Async families, processor and Action plugin pairs), then Kotlin's Minspy `jsPublicPackageJson` could not find `jsMain` in the npm resolution map. Zero Central or Portal uploads. Serial retry failed at Async even with package tasks requested first. Forced rerun failed at the example. Stop before promotion. These are partial local staging results, not evidence that a broad migration can ship.

**Repeatable same-path handoff.** At A start from 1.2.4 repositories and the edit. Run `aggregateFingerprints -Pversion=1.2.5` during candidate verification before planning. Save both aggregate files outside build outputs, bind them to this candidate and use that exact pair for the published tag alongside the successful selective record and proof. Never take the later mixed aggregate (`1b84a29999574aa4ce5281f78523cfc40e27b3c62b6838912b7d13ad11af9f8f`). Run the usual export, plan and approved local release. Five staging and five Central uploads, Action alone on Portal, 18 new Central and six Portal proof files. Both edit runs produced the same plan and record digest `b2bca45ce59d1c1ae256fcd41569e07509e74c90b2469382b788de30850ee80f`. The independent mixed consumer above passed at row 5 including generated dispatcher and both JS resources.

From fresh edited sources at A, compare at 1.2.5. The saved pair gave `66ceba3996014e48fe6a7e0d7281051445381871116e815c96a0828112b7937a` again, so CI would force a snapshot. Forcing 1.2.6 anyway exported 1.2.3 and the 1.2.5 record digest, retained all 107 and executed zero staging, Central or Portal uploads. All proof hashes matched. This used local files for the handoff, no manifest edits. Hosted attachment wiring, the full suite and Tagger execution remain outside the trial.

**Cache and compiler probes.** With a fresh shared Gradle build cache populated at A, B restored 133 comparison tasks, reproduced A's clean digest and retained all 107. Its Action JS KLIB still named runner1. There was no checkout warning. A separate cache containing an older fixture path even selected 105 during migration instead of five. Keep release compilation free of foreign cached outputs. A cache hit cannot establish relocation safety.

In a separate uncached probe set `-Xklib-relative-path-base=<absolute libraries root>` on main JS, Wasm JS and six Native target compilations. Both roots produced `84a0c9d4a7e50f82ff4916f4070253550e61278194f953d6ad2fe9d719c6aa02` at 1.2.4 and byte-identical library and plugin inventories and plans for fresh candidate 1.2.7. Action.kt now started at `action/src/`. Against the original record both selected 105, so switching has a substantial one-time cost. This initial probe established byte equality only. See the [portable replay](#portable-testmints-replay) for delivery and debugger evidence.

### Signed selective release

**Local verdict.** Ordinary signing worked for first delivery, retry with intact signing outputs and unchanged replay. A retry that regenerated signatures failed. Neither capture nor delivery proof establishes authenticity. Treat a green release as insufficient for signed acceptance.

#### Reproduce with local destinations

1. Use the [same export, packaged JAR and simulated services](#one-time-changes) with grouped constraints already installed. Keep the source path fixed and use a writable native cache. Restore the original TestMints `publication-signing.gradle.kts` and remove the fixture's `Sign` disables. Use a private disposable GnuPG home. Supply the base64 of the armored secret key in `ORG_GRADLE_PROJECT_signingKey` and its passphrase in `ORG_GRADLE_PROJECT_signingPassword` to all builds. Export only its public key to a dedicated trusted keyring. Never put the secret in release assets.
2. Bootstrap all 14 projects at 1.2.4 as above, including the staging copy and both Portal pairs. Capture and save the two assets under 1.2.4. For each proof row check the record digest, payload SHA-256 and corresponding staging bytes. Independently require a detached signature for each payload at each location. Run `gpgv --keyring /absolute/path/trusted.gpg "$file.asc" "$file"` with only the expected key trusted. Check inventory coverage before trusting the list. Stop on any missing pair, wrong signer or failed check, before promoting or reusing a release.
3. From a fresh export add the JVM processor constant and run the [stable loop](#stable-release-loop) with previous 1.2.4 and candidate 1.2.5. Check the delivered set again. For the interruption variant use a separate baseline copy, one worker and a one-shot failure before the second Selective upload. Repeat only the approved release command after the failure clears.
4. Preserve the workspace, Gradle task history, generated payloads and original signing outputs, entire staging and destination trees, previous assets, exported values and `build/selective` including local evidence. Keep the same signing key available for remaining tasks and trusted public keys for all versions. Stop on a candidate conflict. Do not delete evidence or overwrite staged versions to force progress. From a fresh copy use the verified 1.2.5 assets for unchanged candidate 1.2.6. Comparison stays at 1.2.4.

#### What the checks established

- **Inventory.** Both uniform runs and the direct, resumed and unchanged releases passed independent verification. Central had 107 POMs, 105 modules, 171 JARs including classified artifacts, 80 KLIBs and 11 Kotlin tooling JSON files. Each had a signature. Portal covered six JARs, four POMs and two modules. Staging signatures matched destination copies. Repository indexes and checksum sidecars were outside this set.
- **Selection.** The five advance rows matched the [unsigned processor run](#planned-and-delivered-versions) exactly. The processor root redirected to JVM 1.2.5. Action Mint requested processor 1.2.5 and main libraries 1.2.4. Its marker, implementation and the umbrella advanced with the processor pair. Logs stayed at 1.2.4. Unlike the migration sequence, all 102 retained coordinates started at 1.2.4. Five Central uploads (18 payloads) and one Action Portal request (six payloads) matched the plan and record.
- **Retry.** After the JVM upload, Gradle kept its signing task up to date and skipped that upload on retry. Four staging uploads remained. Hashes and modification times of completed and retained version files were unchanged. Repeating the completed request and planning and releasing unchanged 1.2.6 both made zero uploads and left version files untouched.
- **Signing time.** Rebuilding the baseline changed all 474 Central signatures with identical payloads and identical delivery proof. Direct and resumed 1.2.5 also had identical proof despite 18 different new Central signatures. On another interruption, removing just the producer JVM JAR signature forced Gradle to sign again one second later. All five payload hashes matched and all five signature hashes changed. Both JAR signatures verified with the same key. [Local candidate evidence](../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/StagedCandidate.kt) hashes upload inputs and staged files, so the JVM upload predicate refused reuse before delivery.
- **Acceptance gap.** [Publication inventories](../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationFingerprintsTask.kt) omit detached signatures. [Delivery verification](../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/DeliveryEvidence.kt) follows those roles. Removing the Central Logs implementation JAR signature passed uniform capture. On unchanged 1.2.6, removing it or replacing it with the POM signature separately passed planning and approved release with unchanged proof. Only independent verification caught those defects. Appending data to the JAR itself failed planning at the Central delivery hash check. A simulated Portal copy cannot establish hosted signing behavior.

### TestMints release rehearsal

At TestMints `af213ca5`, start with the release owner’s two questions. Which projects need a new version? Which versions can the next consumer actually fetch? A GitHub draft can answer the first. During the Central quota pause it gives no assurance about the second.

#### Keep the release gates

In `.github/workflows/main.yml`, `previousVersion` identifies the aggregate to download. CI compares at that previous version, diffs the log on mismatch and passes the match flag to `calculateVersion` as `taggerForceSnapshot`. It runs `assemble check` and then a separate `release` with the exported `TAGGER_VERSION`. Keep Tagger’s master and snapshot rules. The root assembles the aggregate over libraries and plugins. Tagger is configured for a draft with digest and log. Release finalizes with publish and contribution data. Stable root publish skips both builds before 2027-01-01 UTC. Otherwise each included publish aggregates project publication and finalizes with Sonatype close/release. Plugins also selects Portal tasks for stable versions. Stable unpaused GitHub release publication depends on publish and both closes.

For selective stable delivery, extend the [four-file setup](fingerprint-dogfooding.md#covering-the-release-graph) with a fifth asset, for example `versions.tsv`. Keep the full comparison inputs even when uploading one project. Use the aggregate digest, manifest log, project TSV and publication TSV from one candidate. Include the BOM in libraries and collect both builds’ Maven rows. Keep a build identifier with project paths. In the version file record the release, inventory digest, producer build/project, group, artifact, assigned version, reason and destinations. List marker IDs explicitly so users can read the plugin version independently of the BOM. For example, after the library-only step below:

```kotlin
plugins { id("com.zegreatrob.testmints.action-mint") version "1.2.4" }
dependencies {
    "jvmMainImplementation"(platform("com.zegreatrob.testmints:testmints-bom:1.2.5"))
    "jvmMainImplementation"("com.zegreatrob.testmints:minspy")
}
```

On the next run retrieve the last **delivered** assignments and their matching comparison inputs. Check destination evidence separately from the GitHub tag. For a genuine first release advance everything. For missing or uncertain delivery reconcile the registry entries or use a fresh version for a full release before resuming retention. Never infer delivery from a paused release. Keep snapshot policy independent.

#### Local recipe and measurements

**Follow-up** — [TestMints #706](https://github.com/robertfmurdock/testmints/issues/706) proposes a [plugin-specific platform](../docs/fingerprint-plugin-bom.md) when changing the plugin is in scope. One generated coordinate worked in the consumer and exposed the dependency chain in published metadata. This adds a platform publication and avoids teaching a planner about four generated references. The measurements below predate that experiment.

**For the original plugin design**, use a build-local assignment file and exact template values if retaining unaffected versions is the priority. Grouping is the smallest source patch and works with today’s Action Mint template. It costs 30 extra publications on a processor edit. Both choices need the same release record, selection of publish tasks, two explicit cross-build BOM versions and a consumer check. No adoption decision follows from this trial.

Reproduce in a disposable export of that revision on macOS with its Gradle 9.9.4 wrapper, default targets and no configuration cache. The local probe removed the signing block from `publication-signing.gradle.kts`, disabled remaining `Sign` tasks and used only file-repository tasks. Leave signing and credentials alone in real delivery. Append this to both included roots, using a common absolute directory. The probe passed the map as `-Pkeep-<project>=<assigned>` for all 14 producers, including advancing projects. For the initial uniform run supply 1.2.3 throughout. In ordinary non-selective builds keep the existing version defaults.

```kotlin
subprojects {
    val assigned = providers.gradleProperty("keep-$name")
    version = assigned.orElse(rootProject.version.toString()).get()
    pluginManager.withPlugin("maven-publish") {
        extensions.configure<PublishingExtension> {
            repositories.maven { name = "Probe"; url = uri("/absolute/probe") }
        }
    }
}
```

Set versions before publications capture coordinates. In the trial the assignment ran directly in `subprojects` before plugin application, falling back to the root for non-producers. In selective mode require a complete producer map. In `libraries/testmints-bom` keep the eleven project constraints. Replace the two root-version strings inside `constraints`:

```kotlin
for (id in listOf("mint-logs-plugin", "action-mint-plugin")) {
    api("com.zegreatrob.testmints:$id:${providers.gradleProperty("keep-$id").get()}")
}
```

For grouping, assign action, action-async, action-annotation, action-processor and action-mint-plugin together. Pair mint-logs with mint-logs-plugin separately. During delivery feed the group version to `copyTemplates` even when regenerating a retained plugin. The stock root token works when building only the advancing group. For exact assignments, replace the single filter map and version input in the published plugin convention:

```kotlin
val ids = if (project.name == "action-mint-plugin")
    listOf("action", "action-async", "action-annotation", "action-processor")
else listOf("mint-logs")
val values = ids.associateWith { providers.gradleProperty("keep-$it").get() }
// In copyTemplates
inputs.property("versions", values)
// In its existing from block
filter<org.apache.tools.ant.filters.ReplaceTokens>("tokens" to values)
```

Use `val processor = "@action-processor@"` and analogous fields for the other three in Action Mint’s `PluginVersions.kt`. Read each field at its matching dependency in `action-mint.gradle.kts`. Use `@mint-logs@` for Mint Logs’ existing field. The probe passed all five tokens to both templates. Scoping them as above avoids invalidating the other template. Budget for a one-time plugin rebuild when migrating the template. For the comparison below the exact conversion was included in B’s Action Mint build. Mint Logs stayed at A.

Run `./gradlew --no-configuration-cache -Pversion=1.2.3` with the map and one task per producer, e.g. `:libraries:action:publishAllPublicationsToProbeRepository` and `:plugins:action-mint-plugin:publishAllPublicationsToProbeRepository`. The 13 constrained projects plus the BOM give the complete producer list. Fork A’s directory for each trial. Repeat with the new root version and **only** the listed advancing projects’ tasks. Keep prior values for every omitted project. B adds `internal const val releaseProbe = 4` to ActionMintProcessor.kt. C keeps B and adds `internal const val minspyProbe = 5` in minspy’s commonMain Kotlin directory.

| State | New Maven publications | Observed plugin / BOM | KSP JVM / three Action JS and JVM variants / Minspy / Standard |
| --- | ---: | --- | --- |
| A, first release | 107 | 1.2.3 / 1.2.3 | all 1.2.3 |
| B, grouped | 35 | 1.2.4 / 1.2.4 | 1.2.4 / 1.2.4 / 1.2.3 / 1.2.3 |
| B, exact | 5 | 1.2.4 / 1.2.4 | 1.2.4 / 1.2.3 / 1.2.3 / 1.2.3 |
| C, either | 11 | 1.2.4 / 1.2.5 | as B / as B / 1.2.5 / 1.2.3 |
| C again | 0 | same as C | same as C |

B needs the processor root and JVM publication, implementation, marker and BOM. Grouping adds three projects with ten publications each. C advances just Minspy’s ten and the BOM. Its use in Action tests creates no published dependency. The marker POM names the implementation. The implementation declares Kotlin and KSP dependencies. Only plugin execution requests the four TestMints libraries. The BOM constrains implementations, not plugin IDs. Action Async depends on Action and Annotation depends on both. For each staged POM and module file check internal versions against that stage’s map, including dependency management, constraints, component and available-at URLs. All matched in both trees, including the two POM-only markers at A and one at B.

#### Independent consumer

In a separate Gradle build put the file repository first in both pluginManagement and dependencyResolutionManagement. Exclude `com[.]zegreatrob[.]testmints.*` by group regex from all other repositories (Plugin Portal and Maven Central). Use no included builds. Run `./gradlew -p /path/to/consumer --no-configuration-cache observe` with these sample C values, substituting the table’s versions for A and B:

```kotlin
plugins {
    kotlin("multiplatform") version "2.5.0"
    id("com.zegreatrob.testmints.action-mint") version "1.2.4"
}
kotlin {
    jvm()
    js { nodejs() }
}
val probe by configurations.creating {
    extendsFrom(configurations.getByName("kspJvm"))
    attributes {
        attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
    }
}
dependencies {
    "jvmMainImplementation"(platform("com.zegreatrob.testmints:testmints-bom:1.2.5"))
    "jvmMainImplementation"("com.zegreatrob.testmints:minspy")
    "jvmMainImplementation"("com.zegreatrob.testmints:standard")
    "jvmMainImplementation"("com.zegreatrob.testmints:action-processor")
}
tasks.register("observe") {
    doLast {
        for (n in listOf("probe","jsCompileClasspath","jvmRuntimeClasspath")) {
            val c = configurations.getByName(n)
            println(n + " " + c.resolve().filter { "/testmints/" in it.path }.map { it.name })
            println(c.incoming.resolutionResult.allComponents.map { it.id.displayName }.filter { "testmints" in it })
        }
    }
}
```

The probe inherits kspJvm without a BOM, and JS also resolves independently of the JVM platform. Withholding action-processor-jvm 1.2.4 in exact C failed probe resolution at that coordinate. Restoring it restored resolution. This control establishes sensitivity. It does not show a production outage. No KSP processing, native consumer, hosted signing, Portal, Central or GitHub delivery was exercised.

#### Running the next comparison

1. Compare like versions. In the disposable build use Fingerprint in root, libraries and plugins (locally cached 9.9.1 for this measurement), `fingerprintConfig { publicationProjects.set(emptySet()) }` in libraries, and run `:libraries:generatePublicationFingerprints :plugins:generatePublicationFingerprints`. Keep the two output TSVs separate for comparison. For one draft inventory combine rows under one matching header, retaining build paths. Use the exact template setup on both sides. Replay A, B and C at uniform 1.2.3 including tokens and BOM strings. Compare digest by build, project, publication, coordinate, extension and classifier. Of 474 files, only three processor JVM rows changed for B (JAR, sources, module), then 32 Minspy rows for C. Both C inventories repeated byte-for-byte. Replaying A at uniform 1.2.4 instead changed 107 POMs, 105 modules and both plugins’ main and source JARs. A raw comparison across release numbers would advance everything.
2. In CI use the previous release number for that uniform comparison and generate the next uniform baseline at the calculated candidate in assemble. Keep those outputs separate from the mixed-version delivery invocation. The inventory describes the comparison build. The version file describes delivery. The trial manually carried the map and compared rows, with no live release orchestration.
3. For a local plan mark changed projects, then repeatedly mark any project referencing a marked one until stable. Include project-wide variants, the two template relationships above and the BOM. In grouped mode also mark every member of a touched group. In exact mode propagate from each referenced library to its plugin. Give marked projects the new version and look up every other project in the last delivered map. For C this retains B’s plugin and processor even though the release number advances. With no changed rows keep C’s map and stage nothing. Review additions or removals against the producer list. Pass the saved map into release before configuration, verify generated references and run the consumer before upload. Replace the included roots’ blanket publish dependencies with selected project/destination tasks, including stable Portal work for advancing plugins only. Preserve ordering and close only active staging repositories. These CI changes are a design, not deployed tasks.
4. The smallest shared option would reuse the fixed-point selection in [PreviewPublication](../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PreviewPublication.kt) and reference checks in [PublicationPayload](../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PublicationPayload.kt). Supply changed rows, prior assignments, candidate, producer membership, internal coordinates and generated edges. Return decisions with reasons, rejecting missing assignments and inconsistent internal versions. Today the reader assumes the Tools group and layout. Sharing would remove the manual dependency walk and repeated metadata checks, but still needs the same two template declarations, version application, inventory collection, recording, CI gates and registry mapping. The examples needed only two direct change decisions and the same BOM rule. Start locally. Reconsider extraction if tracking graph changes by hand becomes recurring work. This trial used Fingerprint and did not establish demand for a standalone API.

## Should release fingerprinting become a shared plugin?

### Release cycle review

**2026-12-21.** A maintainer can use the [public task](../tools/fingerprint-plugin/README.md#compare-a-release) for a boolean snapshot override if the previous digest is trusted and the selected inputs cover the release decision. The guide explains the parts. The customer still has to connect the audit, version decision and next baseline. In particular, a green comparison step proves neither equality nor publication coverage. I recommend a worked example first. The maintainer owns documentation, API and workflow decisions.

The [Tools workflow](../.github/workflows/main.yml#L57-L115) at `ad93324c` downloaded individual files. Jsmints `afb9729d` still uses two files and Fingerprint 5.11.1. Below are **four-file adoption examples** using the [single-task substitutions](#single-task-rehearsal), with existing release policies. The older estimates and prototypes below describe earlier designs. No customer migration or published plugin version is assumed.

#### From a trusted tag to the next baseline

1. **Select once.** Use full history, fixed refs, compatible Fingerprint versions throughout the composite and default targets throughout comparison and candidate generation. Keep producers enabled. In [Tools](../build.gradle.kts#L328-L336) include command-line-tools, tools and tools-plugins for production inputs. Keep the explicit task dependency and deferred file for `includedPublicationManifest("tools")`. Only Tools supplies the Maven inventory. Linux CLI preparation and checks have their own target. In Jsmints include libraries and plugins, apply the [four selection lines](#consumer-patches) including only `bom` in dependency-bom and feed the root inventory into the aggregate. Adding Maven changes the digest. Establish a like-for-like baseline before interpreting differences.
2. **Check scope independently.** Run the [audit](../tools/fingerprint-plugin/README.md#audit-maven-publication-coverage) at adoption and after selection or publishing changes. Compare the intended repository graph with the inventory. The [Jsmints dry run](fingerprint-dogfooding.md#jsmints-coverage-audit) verified 140 files across 31 publications using explicit included entry points during the root pause. The Tools candidate below had 228 Maven rows. A count alone cannot verify coverage. Neither inventory attests to signing, Portal uploads or execution-time decisions. A [new enabled publication absent on both sides](fingerprint-dogfooding.md#composite-replay) matched even with all reports requested.
3. **Resolve and compare.** Initialize `FINGERPRINT_MATCHES_PREVIOUS` to false for each decision. Run `./gradlew -q previousVersion` once. Trust the repository and release source independently of tag syntax. Accept the numeric triple in these workflows. Only a successful empty tag listing confirms first release on null. Otherwise leave unresolved history uncertain. Skip retrieval in both cases. Tools records confirmed absence for planning. For a trusted previous tag run the applicable command below in its own tolerant step with authenticated gh. Tools exports a fresh empty absolute directory and the tag for later steps. Jsmints needs neither after comparison.
4. **Calculate separately.** In a required step pass true only for this successful comparison's export. With Actions give the comparison an id, e.g. `id: compare`, and use `-PtaggerForceSnapshot=${{ steps.compare.outcome == 'success' && env.FINGERPRINT_MATCHES_PREVIOUS == 'true' }}` on `./gradlew calculateVersion -PexportToGithub=true`. This suggested guard handles a late failure after export. A repeated comparison in the same job also needs a fresh false default. Keep the release branch and detached-head rules. Stop on calculation failure. Use the exported `TAGGER_VERSION` for the candidate.

```sh
# Tools
./gradlew -q --continue -Pversion="$PREVIOUS_VERSION" :compareRelease --github --directory="$PREVIOUS_ASSETS" --reports=all --export-match
# Jsmints
./gradlew -q --continue -Pversion="$previous" :compareRelease --github --reports=all --export-match
```

| Previous-version observation | Decision and next handoff |
| --- | --- |
| Unchanged, valid equal digest | Only the digest is requested. True forces snapshot. No new stable baseline. Tools skips the planned save. Jsmints still attempts its tolerant upload against the calculated tag. |
| Selected POM description edited | Difference. Unchanged log and project report can coexist with a changed Maven POM. False leaves Tagger free to choose stable or snapshot. For stable use the handoff below. |
| Digest missing or malformed | Unavailable also exits zero. False follows the same calculation and handoff rules as difference. Siblings are attempted independently. Missing project data can still leave a usable Maven report for Tools. |
| Current producer fails with old outputs present | With `--continue` the build fails and stale outputs cannot authorize a match. Configuration failure can prevent retrieval entirely. Tolerate only the comparison. Required candidate generation must succeed before delivery. |

**Tools stable.** Run [planPublication](context/GITHUB_ACTIONS_PLAYBOOK.md#planned-tools-publication) after comparison and CLI collection. Preserve `build/candidate` through mixed-version builds. Keep the separate versions retry, release listing and [evidence checks](../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/archive/ReleaseEvidence.kt). A listed but incomplete Maven transfer blocks planning even when comparison was optional. The [receipt](../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/archive/ArchiveRelease.kt) binds the exact four names and bytes to sources and dashboard evidence. Keep the project header check and pass that saved tree to Tagger alongside other assets. Failed required validation or upload blocks draft publication. Use the uniform saved inventory for the next comparison, keeping publication versions separate.

**Jsmints stable.** Run `./gradlew assemble check -Pversion="$TAGGER_VERSION"` then the existing release at that version. Assemble runs the aggregate. Preserve those outputs through release and use the [four explicit paths](#candidate-attachment-rehearsal) in the separate best-effort upload. There is no equivalent receipt. A wildcard can omit a missing file silently. A failed upload leaves the release standing and the remote set uncertain. Only reuse a digest with trusted provenance. Missing diagnostics alone cannot veto an equal digest. The [partial replacement](#partial-replacement) probe assumes conflicting files already exist. See [normal reruns](#normal-reruns) for reachability.

**Evidence and limits.** The [edit and failure controls](#candidate-handoff-evidence) and [single-task runs](#single-task-rehearsal) cover file changes, incomplete reports and readback, including Jsmints 5.18.3. To check the intervening decision I used fresh local clones on main and master, the Jsmints four-file Gradle patch and the same local JAR as the handoff trial. Run previousVersion and then calculateVersion twice with separate scratch GITHUB_ENV files, literal false and true respectively, offline with scans and configuration cache disabled.

| Checkout | Previous | False | True |
| --- | --- | --- | --- |
| Tools ad93324c | 5.18.2 | 5.19.0 | 5.19.0-SNAPSHOT (FORCED) |
| Jsmints afb9729d | 6.19.14 | 6.19.14-SNAPSHOT (DIRTY, NO_NEW_VERSION) | Same version, also FORCED |

Use the actual tag lookup for each clone. Earlier trial versions are local inputs, including the opposite pairing in the [consumer patches](#consumer-patches). The Jsmints patch dirtied the clone. It cannot predict a clean release. At the exported Tools stable version I ran the save then `./gradlew -q -Pversion=5.19.0 :compareRelease --directory="$PWD/build/candidate" --reports=all --export-match`. Both TSV headers named 5.19.0 and default. The exact saved handoff matched and exported true. These are separate local observations, with no hosted Actions, credentials, uploads or publication.

#### Partial replacement

**Can the next run trust a match after a failed upload?** Only if the digest belongs to the released files. A complete old set and an old digest with fresh reports both forced a snapshot for the wrong checkout. Even requesting all reports cannot detect this on a match.

**Local readback, 2026-12-21.** Repeat the [Java sample](#start-with-a-saved-digest) with its Maven provider and the [handoff JAR](#candidate-handoff-evidence) (`42675e1f8c6a`). Use two copies at 1.2.4, default targets, offline with configuration cache disabled. A has POM description `one`. B changes only that description to `two`. Assume **B was released** and A is an older attempt at the same tag. Run `./gradlew -Pversion=1.2.4 :aggregateFingerprints` in each. Digest prefixes were A `d57bdbfa8ac9` and B `37dbc2a21445`. The log and project TSV were byte-identical. Only the POM row changed in the publication TSV.

Copy the [four named outputs](#candidate-attachment-rehearsal) into a separate directory per row, taking the digest and three reports from the indicated builds. Omit files marked absent. From each checkout run `exportFile=$(mktemp) && GITHUB_ENV="$exportFile" ./gradlew -q -Pversion=1.2.4 :compareRelease --directory="$dir" --reports=all --export-match` and inspect `"$exportFile"`. All 16 runs exited zero. Only **match** wrote `FINGERPRINT_MATCHES_PREVIOUS=true` and skipped reports. Other cells show the outcome and Maven explanation. Present logs and project reports always said unchanged.

| Digest | Reports | Checkout A (different from release) | Checkout B (same as release) |
| --- | --- | --- | --- |
| B | B | difference, changed POM | match |
| A | A | match | difference, changed POM |
| A | B | match | difference, unchanged |
| B | A | difference, unchanged | match |
| A | absent | match | difference, all reports missing |
| B | absent | difference, all reports missing | match |
| absent | B | unavailable, changed POM | unavailable, unchanged |
| absent | absent | unavailable, all reports missing | unavailable, all reports missing |

With A’s digest, A gets an unwarranted override and B loses the override. False leaves ordinary version calculation in control. With B’s digest and A’s reports the decision is correct for both, but A’s comparison hides the only change. The [reader](../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/ReleaseComparison.kt#L104-L116) compares each report independently on a non-match. A report cannot establish which digest belongs to the tag.

**Retry choices for the maintainer.** The existing single best-effort upload leaves release success independent of attachment failure. Retrying identical B bytes over B or absent files can leave gaps without introducing a stale value. This assumes no other writer or prior A files. The smallest precaution is to retry from the preserved release outputs only. If provenance is uncertain, skip the override for that tag until the baseline is verified. This keeps the interface and upload policy, but requires retaining the files and communicating suspect tags to the next run.

For an automated guard, the caller could save B’s expected digest against the tag in a trusted release record independent of the upload. Stage the previous digest once, verify it against that record and run local comparison on those same bytes only on success. Missing records or mismatches leave the default false, including for legacy tags without a backfill. This adds durable storage, lookup and staging to the workflow. Reports still need separate verification if their accuracy matters. Upload failure remains tolerable and the four filenames and reader stay compatible. No option was adopted.

These directories model possible reader inputs. No remote requests were made. The experiment establishes neither upload ordering nor which mixtures a failed `--clobber` can leave on GitHub.

#### Cost across the cycle

Count each selected nonblank line once using the [setup ranges](#what-the-customer-maintains) and [single-task patches](#single-task-rehearsal). Move six checkout/token lines per customer to Actions. Include the existing candidate and delivery command lines omitted there (Tools workflow 136, 138–139, 143, 183–184 and Jsmints 88, 100). Count pins in Gradle. Exclude temporary resolver lines, unrelated job setup, internals of existing planning, receipt and publishing code. The proposed step id above adds one Actions line per workflow beyond these controls.

| Stable path with resolved tag, difference or unavailable digest | Gradle | Actions | Local helpers | Total | Temporary resolver | Wrapper launches |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Tools | 122 | 48 | 0 | 170 | 0 | 9 |
| Jsmints | 38 | 33 | 0 | 71 | 12 | 5 |

These are selected integration totals, not savings. Tools keeps 14 Actions lines for the versions retry step alone and six added command lines for existing release policy. Jsmints keeps nine for best-effort upload and two build/release commands. Both launch lookup, comparison and calculation once regardless of result. Tools stable adds CLI inputs, save, preview, versions, check and distribution. Snapshot adds check and release only. Jsmints adds build and release on either path plus one non-Gradle upload. Exclude browser setup, smoke checks and the separate two-command audit. Skipping comparison saves one launch.

Each workflow chooses the Maven producer once and report depth once. Tools reuses the inventory binding in its collection but separately enumerates four required names in the receipt. Jsmints repeats the plugin pin in three catalogs and spells out four upload paths. Each passes the previous version to comparison once. Tools also passes it to preview. The candidate appears in six Tools stable commands (including preview) and three Jsmints commands including upload. These repetitions cross process boundaries. A Gradle file collection cannot remove them.

#### Tools adoption at TOOL-228

The [live workflow](../.github/workflows/main.yml#L57-L115) replaces the manual reader at `1c132920`. Under the cycle counting rules above, the root loses six nonblank hook lines (128 → 122 Gradle setup lines including the other builds). Actions drops from 78 to 51. Count 24, 57–121 and 137 before, 24, 57–93 and 109 after (66 → 39 nonblank lines), plus the same six setup and six policy lines. Total customer code falls from 206 to 173. The three lines above the 170 estimate give the comparison an id and split its command across lines. No helper or recurring verification work added.

| Trusted tag, lookup through required calculation | Executed Actions steps | Gradle launches | Cycle launches including delivery |
| --- | ---: | ---: | ---: |
| Match → snapshot | 3 → 3 | 3 → 3 | 5 → 5 |
| Non-match → stable | 7 → 3 | 4 → 3 | 10 → 9 |
| Non-match → snapshot | 7 → 3 | 4 → 3 | 6 → 5 |

The job declares 27 steps instead of 31. Comparison passes the previous version to Gradle once instead of twice on non-match. One report selection replaces four named downloads, three comparator calls and a shell diff. Fingerprint retries each failed download once (previously Maven only), promotes complete transfers atomically and reports added/removed log entries with counts, losing unified context and ordering. A difference can now finish successfully. Only a successful export of true forces a snapshot. See the [local replay](work_completed/TOOL-228-use-compare-release.md#execution-log).

Shell still resolves history, reserves the shared directory, retries the separate versions record and checks the release listing. Stable preview still needs the previous version, and candidate generation still needs the calculated version. Producer selection, receipt filenames and the six candidate arguments above remain unchanged. The counts measure orchestration, not hosted duration.

#### Ranked advice

1. **Keep the API and connect the examples.** Replace the reader's reconstruction of the two version contexts, fresh flag, audit trigger and handoff with one worked guide. Zero runtime lines saved, no API commitment. Highest safety value given the observed hidden publication and false-to-snapshot result. Preserve customer trust, selection and release gates.
2. **Check partial replacement before proposing upload changes.** A frozen copy or receipt could detect local drift, but cannot establish remote completeness. At equal coverage and failure policy the [attachment trial](#candidate-attachment-rehearsal) replaces one Tools source line with one, or adds four Gradle lines to Jsmints while retaining explicit paths. A local helper adds nine more. A shared staging API would commit to names and overwrite rules. Keep direct providers unless renamed outputs or demonstrated drift justify that cost. Moving Jsmints upload into Tagger changes failure policy.
3. **Defer portable results for these callers.** Neither branches on difference versus unavailable. For a caller that does, the [optional file proposal](#portable-comparison-results) could replace console parsing or a Gradle writer with a token read. It still needs a fresh path and exit check and commits to a format and completion contract. No such API is needed for the example. Keep the existing comparison task over customer helpers. The earlier 59-line helpers also changed log presentation, so their size is not an exact equivalent-behavior saving.

#### Declarative adoption

**TOOL-229, 2026-12-21.** **Revised advice for January 2027.** Investigate making selected Maven files part of the aggregate by default, with a production-only opt-out. RoB asked us to design for the approaching major and incubate changes now. The original ranking gave too much weight to retaining the current default. The safety gain is removing a silent omission even when the audit passes. The [January assessment](#january-maven-default) now recommends a conditional switch. A maintainer needs two independent answers. Does the digest consume the intended inventory? Does that inventory cover the enabled release graph? Either check can pass while the other fails. The maintainer owns any adoption decision.

##### Minimum customer edits

Count nonblank changed lines including braces, using compact blocks throughout. Assume existing stable build names, Java publication and repository. Keep existing release commands separate. The following is runnable Kotlin DSL with a compatible marker version substituted. For Java start with the guide minus Fingerprint and add two lines in `build.gradle.kts` (four with the guide's expanded provider block). No settings or catalog edits.

```diff
 plugins {
     java
     `maven-publish`
+    id("com.zegreatrob.tools.fingerprint") version "<version>"
 }
+tasks.aggregateFingerprints { publicationManifest.set(tasks.generatePublicationFingerprints.flatMap { it.manifest }) }
```

For a composite, move the existing Java sample to build `lib`, keep its resource and name it lib. Start with an empty root build named sample that already has `includeBuild("lib")`. Make these additions instead.

```diff
# build.gradle.kts
+plugins { id("com.zegreatrob.tools.fingerprint") version "<version>" }
+fingerprintConfig { includedBuilds.set(setOf("lib")) }
+tasks.aggregateFingerprints { publicationManifest.set(tasks.generatePublicationFingerprints.flatMap { it.manifest }) }
# lib/build.gradle.kts inside plugins
+    id("com.zegreatrob.tools.fingerprint") version "<version>"
```

Three root lines and one lib line. Both settings files unchanged. From an empty composite add the one settings include too. The plugin version appears twice because Gradle resolves each build separately. A shared catalog can own the pin if already imported. Settings makes lib available, Fingerprint opts it into both selections, and the independent publish command names it again. Including every settings build would also pull in unrelated build logic.

For **Jsmints** at `afb9729d`, keep the existing root `includedBuilds = listOf("libraries", "plugins")`, three root applications and ten-name libraries production list. Apply this permanent subset of the [rehearsed patch](#consumer-patches) to the two-file setup.

```diff
# gradle/libs.versions.toml in each of root, libraries and plugins
-com-zegreatrob-tools-fingerprint = "com.zegreatrob.tools.fingerprint:5.11.1"
+com-zegreatrob-tools-fingerprint = "com.zegreatrob.tools.fingerprint:<compatible-version>"
# build.gradle.kts
+tasks.aggregateFingerprints { publicationManifest.set(tasks.generatePublicationFingerprints.flatMap { it.manifest }) }
# libraries/build.gradle.kts
+fingerprintConfig { publicationProjects.set(includedProjects.map { it + setOf("wrapper-processor","jsmints-bom","dependency-bom") }) }
# libraries/dependency-bom/build.gradle.kts inside plugins
+    alias(libs.plugins.com.zegreatrob.tools.fingerprint)
# at file scope
+fingerprintConfig { publicationNames.set(setOf("bom")) }
```

Three one-for-one catalog replacements and 1 + 1 + 2 additions, zero in plugins build or settings. The [coverage replay](fingerprint-dogfooding.md#jsmints-coverage-audit) found 137 files without dependency-bom, 151 including disabled publications, 140 with the filter (31 publications). Widening production to avoid that one selection changes project diagnostics. Keep the delta if new production projects should also publish, otherwise supply a separate explicit set. Empty means all subprojects. Apply the plugin in every selected subproject under Isolated Projects.

Temporary resolution only — [flat directory setup](#start-with-a-saved-digest) adds six lines per fresh settings file (Java 6, composite 12), or four inside each existing Jsmints pluginManagement block (12). Local labels are not release versions.

##### What the declarations control

- [FingerprintPlugin](../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/FingerprintPlugin.kt) selects root and production projects, defaulting to all, and collects local and included production hashes, logs and project rows. [Maven generation](../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationFingerprintsTask.kt) follows the same included builds and defaults publication projects to production selection. Each build owns its selection, each publisher its name filter. Included Maven manifests must use the expected path and compatible headers.
- The [aggregate](../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/AggregateFingerprintsTask.kt) emits the project TSV regardless. The optional provider schedules Maven generation and adds version, label and sorted Maven file evidence to the digest. [Comparison](../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/ReleaseComparison.kt) follows that aggregate's selected file. No second selector or comparison wiring. Equality skips previous reports even with all requested, as [TOOL-220 observed](fingerprint-dogfooding.md#composite-replay).
- [Audit preparation](../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/FingerprintPlugin.kt) takes the root generator directly. With the standard provider these paths converge. A custom aggregate input can diverge. For example, [Tools](../build.gradle.kts) includes three production builds and consumes the tools inventory. Verify the exact producer and inventory against the intended graph before transferring an audit result. Deriving release tasks from the inventory would conceal omissions.

##### Reproduction and results

Tools `cbb3e709`, wrapper 9.9.4, local JAR from `./gradlew :tools:fingerprint-plugin:jar -Pversion=9.229.0`. Commands below assume the consumer working directory. For the replay I used the Tools wrapper with `-p` pointing to each disposable build, `--offline` and the absolute consumer init script path. Use `:lib:publish` in place of `:publish` for the composite. Stop on failure. Save the four files in a fresh absolute directory outside build outputs. Repeat preparation and dry run for each graph probe, keeping version, targets and revision identical within the pair.

```sh
./gradlew -Pversion=1.2.3 :aggregateFingerprints :preparePublicationAudit
./gradlew -Pversion=1.2.3 :publish --dry-run --no-configuration-cache -I "$PWD/build/publication-audit.gradle" -PfingerprintRepository=trial
saved=$(mktemp -d)
cp build/aggregate-fingerprint.txt build/aggregate-fingerprint-manifest.log build/project-fingerprints.tsv build/publication-fingerprints.tsv "$saved/"
./gradlew -Pversion=1.2.3 :compareRelease --directory="$saved" --reports=all
./gradlew -Pversion=1.2.4 :aggregateFingerprints
```

One comparison, one candidate generation after version calculation. Audit adds a separate graph inspection and preparation can join generation or comparison. In Java, aggregate alone already selected the JAR. Maven added metadata, POM, publication indexing and inventory generation. Preparation shared those tasks and wrote the script. The composite also indexed and merged at root. No upload ran.

| Independent probe at 1.2.3, default unless stated | Comparison | Audit |
| --- | --- | --- |
| Java and composite, unchanged | Both matched | Each verified 1 publication / 3 files |
| Java main description one → two | Difference, unchanged log and project, changed POM | Verified 1 / 3 |
| Java without provider in both runs, same edit, prepare separately to supply TSV | Match despite regenerated inventory | Verified 1 / 3 |
| Composite add extra as below, select main only | Match, four files identical to main-only baseline | Failed, missing `:lib : extra example:extra:1.2.3 pom` |
| Remove only the filter, compare to same baseline | Difference, unchanged log and projects, extra POM added | Verified 2 / 4 |
| Original composite, change only labels to jvm | Difference, log unchanged, both TSV comparisons unavailable, Maven data rows identical | Verified 1 / 3 |

```kotlin
// lib/build.gradle.kts
publishing.publications.create<MavenPublication>("extra") { artifactId = "extra" }
fingerprintConfig { publicationNames.set(setOf("main")) }
```

The label probe set `targetSelection.set("jvm")` on root aggregate and both Maven generators. These three assignments describe the target choice. Only the consumer's actual target configuration changes what gets built. Use one shared input for that configuration and labels, passed to every invocation. With default targets the next generation at 1.2.4 produced both TSV headers at 1.2.4 for edited Java and the corrected two-publication composite.

For a content edit keep the previous baseline. Re-audit changes to projects, filters, publications, classifiers, targets, enablement, entry points or destination. A route change alone can retain the baseline if inputs and identities stay equivalent. Establish a fresh trusted stable baseline before relying on equality after adding Maven, changing scope, labels or incompatible formats. A reported difference across scopes is diagnostic only. A disabled publication may justify an exclusion. A passing [dry run](../tools/fingerprint-plugin/README.md#audit-maven-publication-coverage) cannot establish freshness, byte equality, execution predicates, late changes, signing or delivery.

##### Options in order of preference

1. **Evaluate automatic inclusion for January.** In the diffs above delete the standard provider line. Java drops from two additions to one, the composite from four to three and Jsmints from four to three plus the same pin replacements. No commands disappear. Retain explicit custom producers, intentional filters and independent audit. Root Maven plugin detection misses the composite. Deriving the audit graph from selection would hide the very omission it needs to catch.
2. **Keep explicit wiring if the costs outweigh the safety gain.** Universal inclusion schedules inventory work even for nonpublishers and the current contribution changes the digest even for a header-only inventory. The Java trial establishes added tasks. It does not measure the cost on large multiplatform builds. Compare clean and incremental runs and verify that opting out avoids those producers.
3. **Avoid a shorthand solely to save configuration.** Replacing one provider line with one boolean saves zero compact lines. A switch could still earn its place if callers need a stable way to choose behavior across the boundary. A shared label property would still require propagation to each build and actual target configuration.

##### January Maven default

**TOOL-232, 2026-12-21. Advice for RoB.** Make the standard Maven producer a convention on the aggregate in January if the [upgrade checks](work/TOOL-156-january-major-removals.md#fingerprint-maven-inclusion) pass. Keep omission production-only until then. [Incubate with the existing property and worked examples now](work_completed/TOOL-233-fingerprint-maven-convention.md). A second switch would introduce conflicting settings without enabling another migration path. Even after everyone migrates, a new publisher can silently miss a POM edit under explicit wiring. The convention protects that caller, including one publishing only through an included build. Retaining explicit wiring saves inventory work and baseline disruption for unchanged production-only users. I favor the coverage gain given the measured cost and one-line escape. Defer if actual supported consumers cannot pin the old behavior or if larger release graphs show unacceptable producer costs. RoB subsequently [approved the January switch](work/TOOL-156-january-major-removals.md#fingerprint-maven-inclusion).

**Measured cost of explicit wiring.** Tools `a1f3d365`, local JAR built as above with `-Pversion=9.232.0`. In each disposable build toggle only the [standard provider assignment](#minimum-customer-edits) with a Gradle property. Use the same directory, default label, version 1.2.3 and Gradle 9.9.4 offline with build and configuration caches off. Warm scripts and dependencies. Move root and included build output directories aside, run `:aggregateFingerprints`, then immediately repeat. Alternate order. Medians of five pairs in Gradle-reported milliseconds, omitted → explicit. For KMP I repeated the series separately after overlapping probes and a four-second repeat in the first series.

| Consumer | Clean ms | Repeat ms | Actionable tasks | Executed on repeat |
| --- | --- | --- | --- | --- |
| Java with one resource, main publication | 345 → 343 | 337 → 340 | 4 → 8 | 0 → 1 |
| Same Java inputs without Maven Publish | 343 → 343 | 338 → 335 | 4 → 6 | 0 → 0 |
| Fingerprint-only root including lib, Kotlin 2.5.0 JVM and JS Node, one common class, three publications / 13 files | 576 → 594 | 408 → 408 | 15 → 29 | 2 → 7–8 |

- Java added POM, module metadata, index and inventory. Only metadata reran. The nonpublisher added index and inventory. Its header alone changed the digest because the [aggregate](../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/AggregateFingerprintsTask.kt) contributes version and target even with zero rows. Preserve that rule for explicit parity.
- KMP added three source archives, Kotlin tooling metadata, three POMs, three module metadata tasks and index and generation in both builds. On repeat the three module tasks, JVM and JS POMs and sometimes the included index ran again. Production already needed the binaries. Each shared producer ran once per graph. Separate comparison and candidate invocations pay again.
- Sorted task paths for combined `assemble check --dry-run` were identical per pair (use `:lib:assemble :lib:check` in the composite). Callers that already depend on the aggregate inherit its work, including through lifecycle tasks. [Tools](../build.gradle.kts) wires assemble but explicitly selects only the tools manifest. Preserve that selection and its producer dependency independently of the three production builds.
- Treat small timing differences as noise. KMP clean ranges overlapped (557–675 and 578–625 ms). These are local provider costs, with a checkout-path warning for the JS KLIB and file watching unavailable. They cannot predict cold CI, native targets, relocation, the [31-publication graph](fingerprint-dogfooding.md#jsmints-coverage-audit) or an actual major release.

**Consumer migration.** These Kotlin DSL edits work on the trial build. For publishers add the line now, keep it across upgrade and optionally remove it once the convention ships. A caller already using a custom `set` keeps it and its producer wiring. Leave project selection, included builds, publication filters and actual target configuration intact.

```diff
+tasks.aggregateFingerprints { publicationManifest.set(tasks.generatePublicationFingerprints.flatMap { it.manifest }) }
```

For production-only users with no explicit provider, apply this instead before upgrading and keep it. If moving from explicit inclusion remove that assignment too. Clearing a convention leaves explicit values alone.

```diff
+tasks.aggregateFingerprints { publicationManifest.unsetConvention() }
```

Without edits the proposed major would start generating and hashing the selected inventory even for nonpublishers. The plugin would install the convention during task registration before consumer configuration. No root Maven detection. No fallback on producer failure. [Audit preparation](#what-the-declarations-control) still requests the standard generator separately even with an opt-out or custom input.

**Migration checks.** In the disposable root replace the standard assignment's `set` with `convention` before consumer overrides to simulate the proposal. Use the [same commands](#reproduction-and-results) with `--export-match` on Java comparisons and a fresh empty `GITHUB_ENV` per run.

- At 1.2.3 the simulated convention matched the explicit Java and KMP baselines. Java exported true. Clearing the convention with and without the simulated default matched the omitted baseline and skipped Maven producers. Against that same omitted baseline inclusion reported a difference and exported nothing. The selected Java description edit changed only the POM report and prevented export.
- With only main selected, adding extra as above matched both with its trial publish task disabled and enabled. The independent dry run verified 1 / 3 when disabled and failed on the missing extra POM when enabled. The [unwired control](#reproduction-and-results) explains why both checks matter.
- An explicit custom TSV copied from the baseline bypassed standard generation and exported true even after the POM edit. Require a fresh producer and verify the audited inventory is the one consumed. A nonexistent custom input failed aggregation. Redirecting lib's output away from the expected path with no old file failed the root merge and comparison reported unavailable. Never exclude producers or rely on stale outputs. With normal wiring the 1.2.4 KMP candidate regenerated both headers at 1.2.4.
- **Gate the override before comparing.** Follow the [release decision](#from-a-trusted-tag-to-the-next-baseline) only for a trusted stable baseline with equivalent scope, compatible inputs and verified coverage. Otherwise keep force-snapshot false regardless of export, use ordinary version calculation and establish a fresh trusted stable baseline. A wiring-only change can preserve equality at fixed inputs. A real upgrade also changes [pluginVersion in the production digest](../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/FingerprintTask.kt). Simulating just that input with the test hook at 10.0.0 produced a difference and no export despite unchanged Java project and Maven reports. Never mask that input in release builds. No hosted override or publication ran.

###### Publication project selection

**TOOL-237, 2026-12-22. RoB [approved the January 2027 default](work/TOOL-156-january-major-removals.md#fingerprint-maven-inclusion).** Default omitted `publicationProjects` to all subprojects within each selected build in January. Leave production, build selection and publisher filters alone. A production restriction silently hid shipped changes in both rehearsals below. I give that false match more weight than extra indexing or a conservative difference on private files. A collision can also block generation. Pin a subset when private publishers are expensive or impossible to build. Even after migration, new BOMs can escape a maintained list. Neither default infers release intent. Audit independently.

**Caller cost.** Keep the [5.x aggregate assignment](#minimum-customer-edits) in every comparison here. Inheritance costs zero project edits today and one provider assignment to pin it in January. Selecting all costs one empty-set assignment today and zero in January. An explicit list costs one assignment either way and needs maintenance when release membership changes. Use all for the [TestMints graph](fingerprint-dogfooding.md#covering-the-release-graph) and the explicit list for private publishers. For Jsmints the [four additions and three pin replacements](#minimum-customer-edits) still work. Replacing the three-name delta with an empty set also works today. The January selection default removes the need for the project line. Keep both dependency-bom lines. Reaudit new publishers and disabled variants.

**Local evidence.** [Guide replay](work_completed/TOOL-237-fingerprint-publication-selection.md) with the packaged 5.20.0 JAR, Gradle 9.9.4 offline, default targets, fixed path and version 1.2.3. Each row saved its own baseline and matched unchanged with a true export. Last column gives digest prefixes after changing only a platform constraint. Equal exported true even with missing files. Differences reported only the platform module and POM and exported nothing. Project TSVs stayed identical within each consumer.

| Consumer and selection | Maven files and dry-run audit | Baseline → edit |
| --- | --- | --- |
| API production only, inherited | 3, missing both BOM files | 84b37869 → same |
| All or explicit API and BOM | 5 verified | 89acd2b5 → a3c17de0 |
| Add private publisher, all | 8, three extra | e2f7a101 → 8e41ebac |
| Same publisher, explicit API and BOM | 5 verified | 89acd2b5 → a3c17de0 |
| Jsmints afb9729d, inherited ten | 123, missing 17 across wrapper-processor and both BOMs | 053993a1 → same |
| Jsmints all or ten plus three | 140 verified, 31 publications | 772a73d5 → 71c52595 |

Jsmints used the intended Sonatype `:libraries:publish :plugins:publish` dry run during the root pause. Adding one constraint to jsmints-bom exposed the omission. Without the dependency-bom name filter, all produced 151 rows including five extra js and six extra kotlinMultiplatform files. The latter shared the bom coordinate. Aggregation rejected the ambiguity before a baseline could be saved.

**Recurring work.** One warm-daemon `:aggregateFingerprints` pair per Jsmints choice, build and configuration caches off, root and publishing project outputs moved aside then immediate repeat. Inherited, explicit and all took 9/1, 9/2 and 8/1 seconds respectively (238/258/260 actionable, 60/67/66 executed on repeat). The subset added eight BOM tasks and twelve wrapper-processor tasks for descriptors, archives, metadata and indexing. All added only two nonpublisher indexes. Timing resolution and local variation preclude ranking speed or predicting cold CI. In the smaller build the same choices scheduled 13/16/17 tasks, executing 1/2/2 again. All added just one index beyond the subset.

**One-time churn.** At fixed 5.20.0, switching between equivalent selections preserved each digest. Adding missing files changed it before any constraint edit. Separately, with identical five-file Maven TSVs, the local 5.18.3 build and 5.20.0 release JAR gave 14644b79 and 89acd2b5. That compares whole plugin builds. See the isolated plugin-version control above. No major candidate, client migration or remote publication.

### Original proposal

**Recommendation for adoption, 2026-12-21.** Offer one opt-in release comparison task in Fingerprint. A customer should be able to ask “does this checkout match that release, and if it differs, what changed?” without learning the asset filenames, download order, partial-file rules, comparison flags or log paths. Start with digest and log. Enable both inventories from the same entry point. Keep the existing local comparison tasks. The [consumer trial](#consumer-trial-at-2294b47d) separates measured patches from the original estimates below. Neither distribution nor a client migration has been approved.

### Customer code before and after

See the [measured patches](#consumer-patches) and [expanded counts](#what-the-customer-maintains) for the later trial. The following estimates assume a distributed task.

Count nonblank lines in the release workflow and root build, including YAML scaffolding and braces. The count covers only the selected integration lines. Keep existing formatting. Exclude the plugin implementation, catalog pins, credentials, per-project producer selection, unrelated Tagger setup, planning and distribution. Count mixed lines once. Tools at `7648b2cc` and Jsmints at `afb9729d` give these baselines.

| Consumer | Workflow local → shared | Root Gradle local → shared | Total | Net reduction |
| --- | ---: | ---: | ---: | ---: |
| Tools, four files | 60 → 30 | 44 → 38 | 104 → 68 | 36 (35%) |
| Jsmints, digest and log | 29 → 18 | 7 → 7 | 36 → 25 | 11 (31%) |
| Jsmints, four files, both designs estimated | 69 → 20 | 15 → 9 | 84 → 29 | 55 (65%) |

**Tools.** Count [workflow](../.github/workflows/main.yml) lines 24, 57–115 and 137. Keep the false default, previous-version validation and fresh directory (57–70), calculation and candidate save. Replace 72–113 with the four lines below. Move the eight lines of retry logic at 93–100 to the surviving publication-versions step, replacing its YAML alias at 121 with a literal block. That step still needs the same directory and tag. Removing the shared anchor without restoring its body would break stable publication.

```yaml
- name: Compare release fingerprints
  if: ${{ env.PREVIOUS_ASSETS != '' }}
  continue-on-error: true
  run: ./gradlew -q -Pversion="$PREVIOUS_VERSION" compareRelease --github --directory="$PREVIOUS_ASSETS" --reports=all --export-match
```

Count [root build](../build.gradle.kts) lines 1–2, 20, 80, 83, 87, 90, 101–105, 121, 164–174, 284, 323–343 and 347. Only the six-line Actions success hook at 164–169 goes away. Retain the included-build provider, target selection, standalone Maven comparison, saved candidate and upload validation. Only the copy portion of the mixed Sync task counts. Its dashboard and receipt work stays local.

**Jsmints.** Count `.github/workflows/main.yml` lines 58–79 and 101–107 and `build.gradle.kts` lines 12, 31–33 and 124–126. Replace 58–75 with the six lines below, add the one-line false job default from Tools and retain the existing version and upload steps. This assumes a compatible Fingerprint upgrade. It also removes the second lookup and unsafe reuse of previous files. A null or failed lookup leaves the default false and skips retrieval. The guard assumes the same numeric tags as Tools.

```yaml
- name: Compare release fingerprints
  continue-on-error: true
  run: |
    previous=$(./gradlew -q previousVersion)
    [[ "$previous" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || exit 1
    ./gradlew -q -Pversion="$previous" compareRelease --github --reports=log --export-match
```

**Equivalent Jsmints diagnostics.** For a concrete local alternative, copy the Tools workflow selection above, omit first-release planning export and candidate save (−2), substitute Jsmints' four-line version step for two lines (+2) and include its seven-line best-effort upload with two more TSV paths (+9). Copy the six-line success hook. Both alternatives add these two root lines and the same [producer selection](#from-candidate-to-release). With the proposed task change `log` to `all` and add the same two upload paths. This keeps the upload failure policy fixed. The 84-line estimate describes one possible port. A smaller local implementation may be possible. A customer could compress the YAML without removing any responsibilities.

```kotlin
val inventory = tasks.generatePublicationFingerprints.flatMap { it.manifest }
tasks.aggregateFingerprints { publicationManifest.set(inventory) }
```

The larger adoption benefit is the **four-line increase** from 25 to 29 within the measured Jsmints files. Outside that count, a consumer still needs compatible versions across the composite, project and publication selection, and a coverage audit. A new customer with an existing Tagger build would need the comparison step, false default, snapshot flag on calculation, aggregate configuration and a way to attach the generated files. The task cannot infer which artifacts the customer ships.

### Consumer trial at 2294b47d

**Finding, 2026-12-21.** For one Java publication the current plugin needed one plugin line and one additional line to cover Maven files. In a composite, deciding *which* files ship was the harder part. For comparison, moving the shell logic into each customer's build **increased** the selected code in all three trials. Sharing the same implementation could remove that duplication. The earlier 36/11/55 reductions are design estimates. This trial exercised two task names in one invocation and a simulated transport. That revision predated the shared release comparison task.

#### Start with a saved digest

From Tools at `2294b47d` run `./gradlew :tools:fingerprint-plugin:jar -Pversion=9.221.0`. This is a local label. In an empty directory use the Tools wrapper by absolute path (shown as `./gradlew` below), substituting the absolute JAR directory. The six plugin-management lines are local resolution scaffolding. With a compatible published marker use its version and keep just the stable root name.

`settings.gradle.kts`

```kotlin
pluginManagement {
    resolutionStrategy.eachPlugin {
        if (requested.id.id == "com.zegreatrob.tools.fingerprint") useModule("local:fingerprint-plugin:9.221.0")
    }
    repositories { flatDir { dirs("/absolute/path/to/tools/fingerprint-plugin/build/libs") } }
}
rootProject.name = "sample"
```

`build.gradle.kts`

```kotlin
plugins {
    java
    `maven-publish`
    id("com.zegreatrob.tools.fingerprint") version "9.221.0"
}
group = "example"
publishing {
    publications.create<MavenPublication>("main") {
        from(components["java"])
        pom.description.set("one")
    }
    repositories.maven { name = "trial"; url = uri(layout.buildDirectory.dir("repo")) }
}
```

Put `one` with a newline in `src/main/resources/value`. That leaves 12 existing build lines and one settings line, seven local additions, zero deletions. No catalog, credentials, Git history, explicit targets or included builds. Use a fresh directory outside build outputs for each baseline. Stop on failed generation.

```sh
./gradlew aggregateFingerprints -Pversion=1.2.3
d=$(mktemp -d)
cp build/aggregate-fingerprint.txt build/aggregate-fingerprint-manifest.log "$d/"
./gradlew -q compareAggregateFingerprints -Pversion=1.2.3 -PfingerprintCompareToFile="$d/aggregate-fingerprint.txt"
```

Unchanged printed `FINGERPRINT_MATCH=true`. Changing the resource to `two` printed false and failed the task. Restoring the resource and changing only the POM description to `two` matched. Restore both and append this **one** line. The project TSV already comes from the aggregate. The Maven provider selects its producer and adds the inventory to the digest.

```kotlin
tasks.aggregateFingerprints { publicationManifest.set(tasks.generatePublicationFingerprints.flatMap { it.manifest }) }
```

```sh
./gradlew aggregateFingerprints preparePublicationAudit -Pversion=1.2.3
./gradlew publish --dry-run --no-configuration-cache -I build/publication-audit.gradle -PfingerprintRepository=trial -Pversion=1.2.3
d=$(mktemp -d)
cp build/aggregate-fingerprint* build/project-fingerprints.tsv build/publication-fingerprints.tsv "$d/"
# After each independent edit
./gradlew -q --continue -Pversion=1.2.3 compareAggregateFingerprints -PfingerprintCompareToFile="$d/aggregate-fingerprint.txt" \
  compareProjectFingerprints --baseline="$d/project-fingerprints.tsv" \
  comparePublicationFingerprints --baseline="$d/publication-fingerprints.tsv"
```

The [audit](../tools/fingerprint-plugin/README.md#audit-maven-publication-coverage) verified one publication and three files at default targets. Both edits now failed aggregate comparison. The resource changed the project source and JAR, plus Maven JAR and module metadata. The description changed only the POM and left project rows unchanged. This command always requests both reports. A proposed `compareRelease --directory="$d" --reports=all` at the same version could defer them, saving two command lines here. It cannot remove the audit or choose the repository. An automatic Maven switch would save one setup line here and still need a way to select Tools' included producer.

#### Consumer patches

Use full local clones of Tools `2294b47d` and Jsmints `afb9729d`. Each wrapper's `previousVersion` returned `6.19.14` and `5.18.2` respectively. Run `:aggregateFingerprints` at that exact `-Pversion`, default targets, with `--offline --no-scan --no-configuration-cache` as in the trial. Save the two aggregate files above and, where available, both TSVs. Tools' Maven file comes from `tools/build`. The baselines were generated from these checkouts at those versions, without fetching release assets. Keep a separate baseline for each configuration.

These are replacement hunks from disposable copies. The comparison task names below require the temporary helper described under [execution](#comparison-execution). Only the Gradle calls and isolated retry body ran locally. Keep the surrounding YAML at the pinned revisions.

**Tools** — In the [workflow](../.github/workflows/main.yml) keep 57–70 including the first-release export and fresh directory. Replace 72–113 with

```yaml
      - name: Compare release fingerprints
        if: ${{ env.PREVIOUS_ASSETS != '' }}
        continue-on-error: true
        run: ./gradlew -q -Pversion="$PREVIOUS_VERSION" --continue --no-configuration-cache :readyRelease :compareRelease -Preports=all
```

Replace line 121's alias with `run: |` and move 93–100 under it verbatim. Delete [the six-line success hook](../build.gradle.kts#L164-L169). Retain the standalone Maven comparator, target provider and candidate save. No change to Linux preparation or release asset validation.

**Jsmints** — Insert `FINGERPRINT_MATCHES_PREVIOUS: 'false'` in the job env. Replace workflow 58–75 with

```yaml
      - name: Compare release fingerprints
        continue-on-error: true
        run: |
          previous=$(./gradlew -q previousVersion)
          if [[ "$previous" == null ]]; then
            tags=$(git tag --list)
            [[ -z "$tags" ]] || exit 1
            exit 0
          fi
          [[ "$previous" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || exit 1
          assets=$(mktemp -d "$RUNNER_TEMP/release.XXXXXXXX")
          PREVIOUS_ASSETS="$assets" ./gradlew -q -Pversion="$previous" --continue --no-configuration-cache :readyRelease :compareRelease -Preports=log
```

This keeps Fingerprint 5.11.1 for generation. For four files change `log` to `all`, insert the following before upload line 107, and apply the Gradle edits below. Keep `continue-on-error`, `--clobber`, the calculated tag, detached-head policy and separate release step. The existing assemble dependency regenerates at the candidate version. Keep comparison outputs separate from the candidate.

```yaml
            build/project-fingerprints.tsv \
            build/publication-fingerprints.tsv \
```

```diff
# gradle/libs.versions.toml in root, libraries and plugins
-com-zegreatrob-tools-fingerprint = "com.zegreatrob.tools.fingerprint:5.11.1"
+com-zegreatrob-tools-fingerprint = "com.zegreatrob.tools.fingerprint:9.221.0"
# Insert the four inner pluginManagement lines from sample settings in each existing block.
# build.gradle.kts
+tasks.aggregateFingerprints { publicationManifest.set(tasks.generatePublicationFingerprints.flatMap { it.manifest }) }
# libraries/build.gradle.kts
+fingerprintConfig { publicationProjects.set(includedProjects.map { it + setOf("wrapper-processor","jsmints-bom","dependency-bom") }) }
# libraries/dependency-bom/build.gradle.kts inside plugins
+    alias(libs.plugins.com.zegreatrob.tools.fingerprint)
# at file scope
+fingerprintConfig { publicationNames.set(setOf("bom")) }
```

The [Jsmints audit](fingerprint-dogfooding.md#jsmints-coverage-audit) explains why all publications would overcount. Repeating `:preparePublicationAudit` and the documented Sonatype dry run of `:libraries:publish :plugins:publish` at 5.18.2 verified 31 publications and 140 files. Root publication remains subject to the pause. An inventory of the intended graph cannot prove delivery.

#### What the customer maintains

Count nonblank lines including comments and braces. Use Git diff alignment within each file (it aligns Tools' retry loop across steps). Columns are **retained / removed / added** against each shipped checkout. Setup includes existing root build integration, producer selection, credentials and checkout. Workflow covers recurring release logic. The helper column includes all additional root code for the runnable comparison. The last column moves only that helper out of the customer build, holding behavior fixed.

| Consumer | Setup | Workflow | Helper added | Before → local → helper supplied |
| --- | ---: | ---: | ---: | ---: |
| Tools | 128 / 6 / 0 | 28 / 38 / 8 | 59 | 200 → 223 → 164 |
| Jsmints two | 40 / 0 / 0 | 13 / 16 / 11 | 48 | 69 → 112 → 64 |
| Jsmints four | 37 / 3 / 19 | 13 / 16 / 13 | 59 | 69 → 141 → 82 |

Recount from the earlier root ranges (44 and 7) and workflows (60 and 29). Include Tools workflow 116–121 for the versions retry. Additional setup lines are

- Tools workflow 25–26 and 28–31 (6), settings root 8–9, 41, 43–44, 46, tools 2, 34, command-line-tools 2, 34–35, tools-plugins 11 and tools-verification 13 (13), bootstrap [build](../tools-verification/fingerprint-bootstrap/build.gradle.kts) (12), tools build 18, 26–49, 51–53, 87–100 (41), tools-plugins 8, 18–23 (6), command-line-tools 22, 60–62, 81–88 (12). No external Fingerprint pin.
- Jsmints workflow 17–19 and 34–36 (6), settings root 12, 14–15, libraries 13 and plugins 1 (5), three Fingerprint pins and root Tagger pin (4), libraries 9, 54–69 and plugins 8 (18). Tagger stays on 5.11.0.
- Count direct integration only. Exclude publication declarations, generic build infrastructure, unrelated signing and distribution, Tagger policy outside the above ranges and the experiment driver. The four-file increment over two is 29 local lines, including 12 temporary resolver lines, 11 helper lines, four build lines and two upload paths. With a compatible published helper and marker the remaining increment would be six lines plus three pin replacements and the report choice. No four-file Jsmints workflow shipped to delete. Only the local → supplied comparison isolates identical behavior. The shipped paths have different safety and coverage.

#### Comparison execution

The temporary root helper used 46 nonblank lines for readiness, staging, comparison, export and unified log diff, two for a request guard and eleven more for TSV finalizers. The guard limited the helper to explicit `:compareRelease` requests so unrelated configuration needed no staging environment. Reproduce the experiment with the following sequence.

1. Register `readyRelease` depending on the aggregate. Set a per-build success property only in its final action. Request it and an independent `compareRelease` ordered with `mustRunAfter` and `--continue`. A failed dependency would skip a single consuming action. Use aggregate output providers only with that success marker.
2. Copy the saved digest to a unique part in fresh `PREVIOUS_ASSETS`, promoting on success. Check a trimmed 64-character lowercase hex value against fresh output. Only equality appended true to a scratch `GITHUB_ENV` initialized false. On a non-match copy the requested siblings separately, run `diff -u` on fresh logs and gate existing TSV comparator finalizers on successful production and a non-match. Set their baselines to the staged paths. Leave the caller's required calculation and snapshot override unchanged.
3. For transport failures a separate 58-line disposable Gradle driver replayed local reads and simulated two attempts per name. It logged requests and outcomes, discarded failed parts and checked log line differences. It used the same readiness rule. The matrix below combines those runs with direct comparator and finalizer runs.

| Input in each copy | Observed flag and evidence |
| --- | --- |
| Trusted saved files or simulated equal digest | True. No local transfer, only the digest staged in the download simulation. |
| Replace saved digest with 64 zeros and append one old log line | False. Unified diff removed that line. Unmodified inventories explained no change (75 unchanged rows across both Tools reports, 45 in Jsmints). Two-file Jsmints staged only digest and log. |
| Confirmed first release supplied to driver | False, zero requests. Empty tag listing and Tools absence export checked in workflow source only. |
| Different digest, first report missing twice | False. Two-file path had no log. Both four-file paths retained Maven and log despite missing project data. |
| Digest failed twice, or second attempt interrupted after writing matching bytes | False, unavailable. Neither part promoted. All selected reports survived. A short digest also stayed false. |
| Force aggregate failure before its action with prior outputs still present | Nonzero build, false even with matching saved digest. Both task arrangements retained all selected baselines. No stale log diff or current TSV conclusions. |

With the missing-project stage, [comparePreviewInputs](../build.gradle.kts#L176-L192) wrote a complete report for 50 unchanged coordinates while project comparison reported a missing baseline. A Gradle Exec replay of the preserved versions loop with a stubbed gh left partial bytes at attempt one and promoted only attempt two's complete file. Jsmints' upload list was inspected only. A synthetic GH_TOKEN was absent from driver output and staged results.

**Limits.** The file copy stands in for authenticated transport. The driver injected failures, including interrupted writes, without killing a runner. No live tokens, GitHub requests, hosted Actions, configuration-cache proof, Tagger calculation, publication or client changes. The caller still owns trusted provenance, exact version and targets, first-release policy, fresh staging, false default, tolerant comparison, required calculation and candidate regeneration. A shared task would also need sanitized errors, independent retries on real I/O failures and a way to preserve retrieval if production fails. A configuration failure can prevent the entire graph. The two-task result leaves the single-task proposal and distribution decision open.

### Single-task rehearsal

TOOL-223 repeated the [consumer patches](#consumer-patches) in disposable source copies of the same revisions with the recorded versions and default targets. Use the [plugin commands](../tools/fingerprint-plugin/README.md#compare-a-release) with these substitutions in the trial hunks.

- Tools keeps the version and directory step, removes the old success hook and moves the versions retry exactly as above. Replace the comparison command with `./gradlew -q -Pversion="$PREVIOUS_VERSION" --continue :compareRelease --github --directory="$PREVIOUS_ASSETS" --reports=all --export-match`.
- For both Jsmints cases use the trial's three local pin replacements and twelve resolver lines for the new plugin JAR. Keep Tagger unchanged. Replace the last two lines of the comparison script with `./gradlew -q -Pversion="$previous" --continue :compareRelease --github --reports=log --export-match`. For four files, switch to `all` and retain the four selection lines and two upload paths. The separate best-effort upload still uses the calculated tag and `--clobber`.

Nonblank lines by the [trial rules](#what-the-customer-maintains), retained / removed / added. Each comparison uses zero customer helper lines.

| Consumer | Setup | Workflow | Trial with local helper → one task |
| --- | ---: | ---: | ---: |
| Tools | 128 / 6 / 0 | 28 / 38 / 8 | 223 → 164 |
| Jsmints two | 37 / 3 / 15 | 13 / 16 / 10 | 112 → 75 |
| Jsmints four | 37 / 3 / 19 | 13 / 16 / 12 | 141 → 81 |

The two-file trial previously kept the old plugin. Twelve local resolver lines offset part of the 48-line helper saving. Both Jsmints scripts save one directory allocation. Tools compiled the plugin source through its existing bootstrap. These figures measure integration code, excluding plugin implementation. The new log comparison reports added and removed lines with multiplicity, without unified diff context or ordering.

Using offline Gradle with configuration cache disabled and simulated gh, Tools at 6.19.14 compared a zero digest and retried the absent project inventory twice in total. The staged Maven file fed `comparePreviewInputs` (complete, 50 unchanged coordinates). The moved versions loop retried after a partial write and promoted the second file. Jsmints at 5.18.2 requested only the digest on equality and exported true. With four files and a zero digest, all 14 project and 31 publication rows were unchanged. Only the comparison and preview commands and isolated retry body ran. The rehearsals used local baselines and synthetic credentials. They did not run hosted jobs, recalculate versions, upload, or migrate either workflow.

In the [sample](#start-with-a-saved-digest) at 1.2.3, use `compareRelease --directory="$d"` before Maven selection and add `--reports=all` after selection. The resource edit changed source and JAR entries in both cases, plus Maven JAR and module metadata with selection. The POM edit matched by default. With selection it changed only the POM, leaving project and log entries unchanged.

#### Portable comparison results

**Recommendation for the maintainer.** If both a Gradle task and an external pipeline need all three outcomes, offer one opt-in result file. A Gradle reader can consume the same bytes. A build-scoped value avoids stale files inside Gradle, but a separate process still needs a writer and a format. Keep today's interface for callers that only need the console or the Actions flag. No public contract has been adopted.

**Control.** At `ad93324c`, I ran the [current comparison](../tools/fingerprint-plugin/README.md#compare-a-release) in a disposable Java root with the local plugin source, offline Gradle 9.9.4, configuration cache off, version 1.2.3 and default targets. No Maven plugin, Tagger, gh or GitHub variables. Run `./gradlew -Pversion=1.2.3 aggregateFingerprints` and copy only `build/aggregate-fingerprint.txt` outside the checkout. Run `./gradlew -q --continue -Pversion=1.2.3 compareRelease --directory="$saved"` with that copy, then 64 zeros, then `abc`. All exited zero. The console showed match, difference and unavailable respectively. Neither status nor the optional true-only export separates the latter two.

**Where the value becomes available.** In [ReleaseComparison.kt](../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/ReleaseComparison.kt), `compareRelease` records a request. Its preparation finalizer records current paths in the build service only after successful production. The independent report finalizer runs after preparation and compares two distinct readable digests. A reader ordered only after the request can be early. In a scratch copy I returned the existing outcome from `ReleaseRequest.compare` after its normal printing, optional export and explanations. The report stored its lowercase name in `ReleaseRun` and optionally wrote just that token, UTF-8 without a newline. No request left the value absent. No second comparison, paths, credentials or transport diagnostics in the payload. This leaves optional retrieval on the non-match branch.

**Worked callers (prototype only).** The file probe used an absolute `-Presult` path. The native probe exposed `run.map { it.decision }` as an extra property called `releaseDecision`. These scratch names and the internal finalizer name are unsupported. In the Groovy root choose one binding and request both `compareRelease --directory=…` and `readDecision` in that order.

```groovy
def result = file(findProperty('result'))
def readToken = { result.isFile() ? result.text : null }
// Native alternative replaces both lines above with
// def decision = releaseDecision
// def readToken = { decision.orNull }

tasks.register('readDecision') {
    mustRunAfter 'reportReleaseComparison'
    doLast {
        def value = readToken()
        def override = value == 'match'
        println "comparison=$value override=$override"
    }
}
```

Both cost two binding lines and the same seven-line reader, one extra requested task and one ordering rule. Ordering schedules nothing. Read during execution and treat null or unknown values as no usable result. For an external consumer of the native value I added a destination binding and a guarded write in that same task (`if (value != null) bridge.text = value`). The bridge then needs the same precautions as the plugin file. Direct file consumption drops the customer task entirely for external-only use. All options take one Gradle invocation per comparison, zero extra builds. A decision needed during configuration requires a later invocation.

For the pipeline, allocate a private directory **before** launching Gradle. Use the same allocation for the Gradle file reader. Add `readDecision` after the directory argument when using both. Here `saved` is trusted and absolute. The shell preserves failure even when diagnostics are available.

```sh
override=false
run=$(mktemp -d /tmp/comparison.XXXXXXXX) || exit 1
rc=0
./gradlew -q --continue -Pversion=1.2.3 -Presult="$run/result" \
    compareRelease --directory="$saved" || rc=$?
value=none
for token in match difference unavailable; do
    if printf %s "$token" | cmp -s - "$run/result"; then value=$token; break; fi
done
if [ "$rc" -eq 0 ] && [ "$value" = match ]; then override=true; fi
printf 'comparison=%s override=%s\n' "$value" "$override"
exit "$rc"
```

A missing or unrecognized result leaves the local sentinel `none`. Discard the directory after use. The caller still chooses the baseline, version, targets and release policy.

**Observed reads.** The two Gradle readers ran together. After exit the shell read both the direct file and the native bridge. The table uses fresh paths.

| Input | Native / Gradle file | Direct file / bridge after exit | Exit | Pipeline override |
| --- | --- | --- | ---: | --- |
| Saved copy | match / match | match / match | 0 | true |
| 64 zeros, missing log | difference / difference | difference / difference | 0 | false |
| Short digest, missing log | unavailable / unavailable | unavailable / unavailable | 0 | false |
| Matching baseline, aggregate throws in `doFirst` with `--continue` | unavailable / unavailable | unavailable / unavailable | 1 | false |
| Configuration throws | reader never ran | absent / absent | 1 | false |
| Reader alone | null / null | absent / absent | 0 | false |

Both Gradle overrides were true only on equality. The difference retained its missing-log diagnostic. In a separate scratch `GITHUB_ENV` initialized false for each run, `--export-match` appended true only for equality. Difference, malformed digest and equality without opt-in left false alone.

**Why freshness belongs to the caller.** Reusing paths after a match, a difference replaced both files with `difference`. Forcing the aggregate to run and fail after another match replaced both with `unavailable`. Throwing during configuration after a match left **both old matches intact**. No cleanup task ran. Worse, invoking the reader alone on that path exited zero with native null and file `match`, enabling the file override. A fresh path prevents both mistakes even if no task runs. Keep producers enabled. An in-build reader cannot predict later build failures. Gate external effects on successful completion as well as an exact current match.

**Compatibility cost.** Today's interface adds no obligations. A file commits the plugin to option syntax, location, encoding, vocabulary, completion timing and write-failure behavior. I would publish atomically from the report, fail on a requested write error and expose a supported producer-backed file provider for Gradle ordering. A native API instead commits to a provider type, absence semantics, service lifetime and a supported ordering hook. Calling the private finalizer by name would freeze an implementation detail. The rehearsal measured ordinary local writes and explicit ordering only. It did not verify atomic publication, concurrent readers, configuration-cache reuse, a public provider API or live transport.

### Proposed comparison contract

Use the configured project version as the exact GitHub release tag in these examples. The caller resolves it before Gradle configures the build. Keep the same targets for generation and comparison. With `--github` use authenticated gh in the checkout, allocate fresh staging by default or use the caller's fresh directory. Without it read a trusted saved directory locally at the same version. No Tagger dependency. Expose match, difference or unavailable with per-file diagnostics. Only `--export-match` writes the Actions match flag, and only a verified match can set it true. Preserve the existing false default even on task failure.

Use the aggregate output providers and the configured Maven inventory. Download the digest first. On a difference or unavailable digest, explain from the selected reports in the same invocation. Reuse file comparators without launching nested builds. Download independent siblings even if one fails. Leave the successful Maven baseline at the path Tools preview consumes. The [failure cases](#worked-consumer-flow) apply equally to this task. A failed producer can prevent a dependent task from running. A trial needs to verify independent retrieval and diagnostics on that path before claiming parity.

The main cost is owning GitHub reads, retries and compatibility with older assets in Fingerprint. Keep credentials in the environment, network reads uncached and the local file path usable without gh. Defer an upload abstraction. Tools already stages a uniform candidate and Jsmints gets best-effort behavior from its separate upload. An automatic attachment switch would change that failure boundary.

### What runs today

Count from the first previous-version lookup through version calculation, inclusive. Count executed Actions steps and wrapper launches on the ordinary match and mismatch paths. Exclude setup, build, planning and release. Count dedicated upload steps separately. These counts come from source inspection. Runtime was unmeasured.

| Consumer | Match steps / launches | Mismatch steps / launches | Dedicated upload steps |
| --- | --- | --- | --- |
| [Tools workflow](../.github/workflows/main.yml) at `7648b2cc` | 3 / 3 | 7 / 4 | 0 |
| Jsmints `.github/workflows/main.yml` at `afb9729d`, lines 58–107 | 2 / 3 | 3 / 4 | 1 |

- **Tools.** Stage the digest, compare, calculate. On non-match add two TSV downloads, one joint comparison and a log diff. The [root build](../build.gradle.kts) exports true only after aggregate equality. A missing digest leaves the job default false. Of the diagnostic files only the Maven TSV gets two download attempts. The log downloads directly into the fresh directory and the diff follows success.
- **Jsmints.** Check Fingerprint resolves, downloads and compares. Diff Fingerprint Manifest resolves again and downloads the log. Both downloads ignore failures and reuse fixed paths. A prior digest can survive a failed transfer. Generate Version consumes the shell's boolean. The root build pins Fingerprint 5.11.1 and Tagger 5.11.0 via the catalog. No TSV comparison runs. The [coverage rehearsal](fingerprint-dogfooding.md#jsmints-maven-coverage) found three released-file edits that left that aggregate unchanged. Safe transport alone cannot fix missing inputs.

### Worked consumer flow

Suppose the previous tag is `1.2.3`. Both builds use full history and default targets. The following is the local alternative using existing commands, assuming Jsmints upgrades for the four-file case. Each numbered block is one Actions step. Keep the checkout and refs fixed through calculation. Resolving the baseline once does not pin Tagger's own Git queries.

1. **Check.** Set the job default for `FINGERPRINT_MATCHES_PREVIOUS` to false. Capture a successful `./gradlew -q previousVersion` once. Accept a numeric three-part version as in Tools, check null against a successful empty tag listing, and reject anything else. For a valid version set `PREVIOUS_VERSION` and a fresh absolute `PREVIOUS_ASSETS` directory in the current shell and append both to `GITHUB_ENV` for later steps. Stage only `aggregate-fingerprint.txt` from that tag. Run the first command below at the previous version. Tools already exports true in the task's success action. Jsmints would export true on successful comparison. Keep the step tolerant of unavailable inputs.
2. **Explain.** With a resolved baseline and no match, stage `project-fingerprints.tsv`, `publication-fingerprints.tsv` and `aggregate-fingerprint-manifest.log` independently. Run the second command even if one TSV is missing. Compare project rows to locate changes and Maven coordinates, extensions and classifiers to identify affected files. A changed POM can explain a mismatch with unchanged project rows. Diff the two logs with `diff -u` only for a successful download and a current log from this run. Isolate errors so a failed Gradle report cannot skip the log. Preserve the previous Maven file for Tools planning.
3. **Calculate.** Run the third command in a required step. True forces a snapshot. False leaves branch and commit policy to Tagger. Use its exported `TAGGER_VERSION` for subsequent builds. Never upload the comparison run's outputs as the next baseline.

```sh
# Commands within the three steps, with the staged directory bound to d in each reader
./gradlew -q -Pversion="$PREVIOUS_VERSION" -PfingerprintCompareToFile="$d/aggregate-fingerprint.txt" compareAggregateFingerprints
./gradlew -q --continue -Pversion="$PREVIOUS_VERSION" \
  compareProjectFingerprints --baseline="$d/project-fingerprints.tsv" \
  comparePublicationFingerprints --baseline="$d/publication-fingerprints.tsv"
./gradlew calculateVersion -PexportToGithub=true -PtaggerForceSnapshot="$FINGERPRINT_MATCHES_PREVIOUS"
```

**Download rule for both examples.** Actions supplies repository and credentials (Tools uses the job token, Jsmints a PAT). Use read access for retrieval. For each allowlisted name run `gh release download "$PREVIOUS_VERSION" -p "$name" -O "$part"` with a unique part path per attempt. Promote by rename only on success. Retry just the failed name within a bounded budget, never consume part files, and start a new directory on job rerun. Report only tag, asset name and sanitized outcome. Keep tokens out of arguments, Gradle inputs, caches and reports. The [local transfer probes](work_completed/TOOL-152-previous-release-assets.md#evidence-walkthrough) found that a batch could succeed with an omitted file and a failed transfer could leave bytes. Exit status alone cannot distinguish absence from denied access.

| Condition | Tools and proposed four-file Jsmints | Jsmints with only digest and log, using the same safe staging |
| --- | --- | --- |
| Equal complete digest | True, skip all three report downloads | True, skip log |
| Different digest | False, explain with both TSVs and log | False, diff log only |
| First release confirmed | False, skip comparison and reports. Tools records first-release for planning | False, no downloads |
| Optional report missing | Mark that diagnostic unavailable, keep siblings and digest decision | Missing log leaves the decision unchanged |
| Digest download fails | Unavailable, false. Try reports at the known tag, regenerate current inputs as needed | Unavailable, false. Only diff if both logs are current |
| Retry interrupted | Discard partial bytes, keep completed siblings. An unfinished digest cannot match | Same rule even if an older digest would match |

Unknown history or invalid version means unavailable without a fallback to latest. The [aggregate comparator](../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/CompareAggregateFingerprintsTask.kt) compares trimmed strings. A reported mismatch differs from a missing input or failed build. For the proposed flow require a complete SHA-256 digest from the intended release and matching target configuration before accepting equality. The digest alone cannot prove provenance, completeness of producer coverage or target identity. Reject untrusted saved inputs. Locally substitute a known tag's saved files and matching target flags for staging. The [offline Maven comparison](../tools/fingerprint-plugin/README.md#compare-saved-maven-publications) also accepts two saved TSVs. Tools still applies its separate listing, version-record and delivery checks before deploying.

### From candidate to release

If Tagger returns stable `1.2.4`, regenerate at `-Pversion=1.2.4` with the same fingerprint targets.

- **Tools** keeps `main`, draft releases, aggregate builds command-line-tools, tools and tools-plugins, and `includedPublicationManifest("tools")` as the Maven producer. The root binds it to aggregate and comparison. `saveCandidateFingerprints` copies the aggregate outputs and Tools inventory to `build/candidate` before planning. The separate Linux CLI preparation and check use `-PnativeCli=linuxX64`. The uniform save and previous comparison omit that flag. `releaseAndDistribute` supplies the saved files via `tagger.githubReleaseAssets` for planned releases, protecting them from later mixed-version builds. Tagger validates and uploads before draft publication. Snapshots take the separate release path.
- **Jsmints** keeps `master`, detached-head policy, libraries and plugins, and its Maven pause. Today `assemble check` regenerates the aggregate, then `release` runs at the calculated version. A best-effort `gh release upload --clobber` targets that version with the digest and log. For four files, upgrade Fingerprint across the composite, include wrapper-processor and both BOM projects in the libraries publication selection, apply Fingerprint to dependency-bom and select only `bom` there. The [later audit](fingerprint-dogfooding.md#jsmints-coverage-audit) verified 140 files in 31 publications in a rehearsal. Expect a digest transition when adding Maven inputs. Use the following root wiring with compatible current plugins, replacing the upload step if Tagger should own upload failure. To retain best-effort semantics instead, keep the step and add both candidate TSVs.

```kotlin
fingerprintConfig { includedBuilds = listOf("libraries", "plugins") }
val inventory = tasks.generatePublicationFingerprints.flatMap { it.manifest }
tasks.aggregateFingerprints { publicationManifest.set(inventory) }
tagger {
    releaseBranch = "master"
    githubReleaseEnabled.set(true)
    githubReleaseAssets.from(tasks.aggregateFingerprints, inventory)
}
```

#### Safe handoff through retry and readback

##### Normal reruns

**Correction to TOOL-236, 2026-12-21.** For ordinary best-effort comparison, use the trusted release digest for the previous tag and the same selection. If unavailable, leave the override false and calculate normally. Keep Tools’ existing draft verification. The evidence gives no reason to require a second store or identify the GitHub creator for this path.

Both [Tools](../.github/workflows/main.yml#L20-L31) and Jsmints (master, Tagger 5.11.0) group builds by ref, fetch full history and recalculate before release. With the annotated tag visible at HEAD, the [commit range is empty](../tools/tagger-core/src/commonMain/kotlin/com/zegreatrob/tools/tagger/core/ChangeType.kt#L63-L90). Even with forceSnapshot false, [NO_NEW_VERSION](../tools/tagger-core/src/commonMain/kotlin/com/zegreatrob/tools/tagger/core/ChangeType.kt#L158-L182) makes the result a snapshot. Tools takes its [snapshot branch](../.github/workflows/main.yml#L136-L155). Jsmints still attempts its separate upload with the calculated snapshot name. Neither retries the stable upload. A lost response inside one invocation retries gh using the same job's candidate.

**Local control.** Clone Tools at `b0f8b875` with tags through 5.19.0 into a disposable bare remote. In a separate Gradle consumer point current Tagger’s workingDirectory at a clean tracking clone on main. Run `previousVersion calculateVersion -PtaggerForceSnapshot=false` (5.19.0 → 5.20.0), then `tag -Pversion=5.20.0` against that local remote only. Repeat calculation in a fresh clone at the same commit (5.20.0 → 5.20.0-SNAPSHOT). Tagger 5.11.0 on a tracking branch named master returned the same snapshot. Both skipped GitHub creation, upload and publish at that version. No GitHub release existed in this control. A tag identifies the commit even if a job stopped before publication. Recovering an incomplete release is a separate operation.

The [reader probe](#partial-replacement) changed a tracked POM input while holding the version fixed. The [publication probe](#can-tagger-identify-the-publishing-attempt) supplied a stable version and skipped tagging. Neither demonstrated a second stable writer in normal operation. A first upload interrupted on an empty destination can leave gaps. It cannot supply an older digest. To revisit attempt tracking, first show how conflicting bytes reach the same stable destination, for example through a repair that bypasses calculation. The retained-copy and receipt examples below explore that stronger recovery goal.

##### Required draft

Use the [Tagger guide](../tools/tagger-plugin/README.md#required-github-assets) for required paths. In the [TOOL-239 rehearsal](work_completed/TOOL-239-tagger-asset-validation.md#test-walkthrough), a successful build omitted a declared file. With only producer wiring, release pushed the tag and requested a draft before validation failed. A fresh clone calculated a snapshot. With Tools' dependency on validation from `tag`, the same failure left the version available and the repaired retry created, uploaded and published once against a recording gh. If assets need the tag, gate `githubRelease` instead. If they need a draft, keep the upload check and resume only after verifying the existing tag and draft. These checks cover existence, leaving receipt and digest verification necessary here.

Start at the calculated stable version with the [Tools selection](#from-a-trusted-tag-to-the-next-baseline). Call the winning candidate B and an earlier attempt at the same tag A. The three aggregate outputs and the deferred single file from tools form one set. The explicit included task dependency still matters. Here is the entire optional customer edit to follow the aggregate's selected input even if the selection later changes.

```diff
-val fingerprintAssets = files(tasks.aggregateFingerprints, toolsManifest)
+val fingerprintAssets = files(tasks.aggregateFingerprints, tasks.aggregateFingerprints.flatMap { it.publicationManifest })
```

Leave it alone if the named binding is clearer. Both variants feed the same [uniform save](../build.gradle.kts#L100-L121) and live branch. Let `planPublication` run the save once at B and preserve the tree, dashboard record, sources and receipt through check and distribution. Never regenerate the planned upload from the mixed build. The [receipt](../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/archive/ArchiveRelease.kt) checks the exact names and binds local bytes. It cannot survive losing the workspace unless retained with the corresponding inputs.

At checkout `638c56e9` the [root](../build.gradle.kts#L340-L353) gates stable tagging on validation and prepared planning. A tree can silently drop a missing log, so keep the receipt and project header check. [Tagger](../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/tagger/GithubReleaseUploadArguments.kt) lists once and skips existing names. A failure blocks publish. Retrying fills holes but skips A's same-named files. [Tools before publish](../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/Distribution.kt#L378-L397) compares the whole draft name → SHA-256 map with local assets, including unrelated assets. A stale digest, stale report, missing hash or unexpected name blocks publication. This assumes unique names and a stable local tree. Keep writers serialized through verification and publish.

On the next run use the existing [comparison command](#from-a-trusted-tag-to-the-next-baseline) only for a trusted published tag from that process, with unchanged tag binding and immutable assets. The [workflow](../.github/workflows/main.yml#L71-L103) does **not** independently establish these conditions at comparison time. A draft after failure is ineligible. If publication or origin is uncertain, omit `--export-match` and keep the false default. Still stage previous evidence for planning. Quarantine suspected wrong inventories and stop selective planning until resolved. The [listing check](../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/archive/ReleaseEvidence.kt) verifies transfers against the listing but cannot identify the winning attempt. Preserve versions retrieval, listing, absence handling and all planning gates. A stable release with a previous tag needs the checkout inventory captured by comparison.

##### Best effort after release

Start with the [four-file Jsmints example](#candidate-attachment-rehearsal), including its Maven input, successful assemble/check, separate release, tolerant upload even on snapshots and guarded calculation. The actual two-file workflow is a different control. Below, `RUNNER_TEMP` is private to a fresh job. Capture immediately after successful generation before release can overwrite build outputs. Treat capture as optional, just like attachment. Failed generation still blocks release. Use a fresh path per attempt and never reuse a failed capture.

```diff
+      - name: Preserve candidate
+        continue-on-error: true
+        run: |
+          cd "$RUNNER_TEMP"
+          mkdir pending
+          cp "$GITHUB_WORKSPACE"/build/{aggregate-fingerprint.txt,aggregate-fingerprint-manifest.log,project-fingerprints.tsv,publication-fingerprints.tsv} pending/
+          mv pending candidate
       # Existing required release step stays here
       - name: Include fingerprint
         continue-on-error: true
         run: |
+          cd "$RUNNER_TEMP/candidate"
           gh release upload ${{ env.TAGGER_VERSION }} \
-            build/aggregate-fingerprint.txt \
-            build/aggregate-fingerprint-manifest.log \
-            build/project-fingerprints.tsv \
-            build/publication-fingerprints.tsv \
+            aggregate-fingerprint.txt \
+            aggregate-fingerprint-manifest.log \
+            project-fingerprints.tsv \
+            publication-fingerprints.tsv \
             --clobber
```

Use fail-fast Bash with brace expansion. A missing source fails before rename. A wildcard can silently omit that missing file. Protect the captured bytes from subsequent steps. The rename exposes a completed **local** copy only.

**Storage contract for this example.** In the release system retain that copy independently of gh, even on upload failure. Index immutable captures by repository, commit, version, selection/targets and unique run attempt. Bind exactly one to the actual published release identity through trusted publication evidence. A successful no-op rerun against an existing tag must never promote its own capture. On lookup verify that binding and integrity, restore privately read-only, and supply `RELEASE_COPY` only for the resolved previous tag. Missing, expired, ambiguous or tampered evidence yields no path. This is a proposed external capability, absent from the example workflow. No archive write or lookup failure may fail publication. Without it, a reviewer can supply a verified preserved copy or skip comparison. Never use the newest successful job by tag. The diff assumes a fresh stable publication. For an existing tag, skip the stable upload unless the release owner confirms the winning copy, then use that copy for the upload. This check belongs to the external binding work costed below.

```diff
-./gradlew -q --continue -Pversion="$previous" :compareRelease --github --reports=all --export-match
+test -n "${RELEASE_COPY:-}" || exit 0
+./gradlew -q --continue -Pversion="$previous" :compareRelease --directory="$RELEASE_COPY" --reports=all --export-match
```

Keep the fresh false default and step outcome check. This answers whether the checkout matches the release even if the public upload failed. It says nothing about public completeness. To verify delivery, fetch the four exact names into a fresh directory, compare each byte stream to the retained copy and report missing or different names. Retry only from that copy against the confirmed destination, then repeat verification. Keep both operations outside release success. If only protected per-file hashes survive, verify each downloaded file against its own expected hash before admitting it to the reader's directory. Omit rejected reports, never substitute a later download after verification. Hashes alone cannot restore missing bytes.

##### Retained copy on 5.20.0

**Local result, 2026-12-21.** A release owner with a trusted publication record can recover all four files and use the existing reader even after an interrupted upload. A green release job alone leaves the winner unknown. The [Tagger create command](../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/tagger/GithubReleaseCreateArguments.kt) also succeeds when the release already exists and can reconcile a transient failure by finding the release. Neither path proves which attempt created it. The [publish step](../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/TaggerPlugin.kt#L214-L228) can likewise skip. No automatic attempt binding was available here.

For a direct published release, a protected record of the successful create response tied to the executing attempt could supply the release ID. Check the published state, repository, tag and resolved commit independently. For a draft also trace the published ID back to the attempt supplying the bytes. A tag SHA alone cannot distinguish retries of one commit. Without that evidence leave the match false. Workflow adoption remains open.

**Reproduce locally.** Use the [Java sample](#start-with-a-saved-digest) including the Maven provider. Substitute 5.20.0 throughout, using the [release bundle](work_completed/TOOL-233-fingerprint-maven-convention.md) central.zip member `com/zegreatrob/tools/fingerprint-plugin/5.20.0/fingerprint-plugin-5.20.0.jar` (SHA-256 prefix `a2d9563c8759`) in the flat directory. Add `tasks.assemble { dependsOn(tasks.aggregateFingerprints) }` if generation isn't already attached. Run Gradle 9.9.4 offline without configuration cache. Use separate roots for A (`one`) and B (`two`) and fresh copies of their sources for comparison. Keep the resource unchanged.

Each block is a separate Bash step with `-eo pipefail`. Use absolute paths. Supply an empty private `store` per repository and tag, a unique single-word `attempt` and the consumer's `build` directory. This models a serialized, trusted operator. Protect the attempt directories, checksums and winner independently of the workspace and public files. Local permissions alone cannot enforce that trust.

1. Require `./gradlew -Pversion=1.2.4 assemble check` before proceeding. Immediately capture each successful build in an optional step. Continue to the required release step even if capture fails.

```bash
files=(aggregate-fingerprint.txt aggregate-fingerprint-manifest.log project-fingerprints.tsv publication-fingerprints.tsv)
mkdir "$store/$attempt"
cd "$store/$attempt"
mkdir pending
cp "$build"/{aggregate-fingerprint.txt,aggregate-fingerprint-manifest.log,project-fingerprints.tsv,publication-fingerprints.tsv} pending/
cd pending
shasum -a 256 "${files[@]}" > ../sums
cd ..
chmod -R a-w pending sums
mv pending candidate
```

2. After release, only the trusted publisher can supply `result=published` for the actual new publication and the corresponding attempt. In the trial A never published, B published with `identity="sample 1.2.4 42 bbb java-default"` (repository, tag, release ID, commit and selection including targets), C reran A successfully with `result=existing`. These are synthetic inputs. Keep binding optional and separate from release success.

```bash
cd "$store/$attempt"
test "$result" = published
test -d candidate
( set -C; printf '%s %s\n' "$identity" "$attempt" > "$store/winner" )
```

3. For the resolved previous tag supply the independently expected `identity` and `previous=1.2.4`. Use single-word fields and trusted paths. Start with `FINGERPRINT_MATCHES_PREVIOUS=false` and a fresh GitHub environment file. Only honor an appended true after a successful step. Continue normal calculation on failure. Set `wrapper` to the absolute wrapper path and `consumer` to the fresh project.

```bash
files=(aggregate-fingerprint.txt aggregate-fingerprint-manifest.log project-fingerprints.tsv publication-fingerprints.tsv)
read -r repo tag release commit scope attempt < "$store/winner"
test "$repo $tag $release $commit $scope" = "$identity"
saved="$store/$attempt"
copy=$(mktemp -d)
cd "$copy"
cp "$saved"/candidate/{aggregate-fingerprint.txt,aggregate-fingerprint-manifest.log,project-fingerprints.tsv,publication-fingerprints.tsv} .
shasum -a 256 "${files[@]}" | cmp - "$saved/sums"
chmod -R a-w "$copy"
"$wrapper" -p "$consumer" -q --continue -Pversion="$previous" :compareRelease --directory="$copy" --reports=all --export-match
```

For stable attachment or repair repeat step 3 against the confirmed destination identity, replacing the Gradle line with `cp -f "$copy"/* "$public/"` into a separate writable local directory. Model the [tolerant upload](#best-effort-after-release) separately from the audit, `diff -r "$copy" "$public"` on the four downloaded names. For snapshots attempt upload from the completed capture directly and never bind it.

| Probe | Observation |
| --- | --- |
| Override publicationManifest with a missing build file | Aggregate failed validation. A release marker chained with `&&` was absent. |
| Withhold publication TSV after generation | cp failed with three pending files, no candidate. The separate release marker succeeded. |
| Rebuild B at 1.2.5-SNAPSHOT | Live digest changed from `2486e1585a88` to `ec434778c248`. Retained B still verified. Snapshot copy to an absent destination failed tolerably. |
| Rerun C after B | C's bytes matched A (`128eaf8ef72a`). Existing result stopped binding. Even forcing published hit noclobber. Winner stayed B. |
| Change expected ID to 43, hide B, substitute A's digest in B, or hide winner | Each isolated lookup left only false, even for checkout B. Without winner the other captures were still present. |
| Restore intact B | Fresh B appended true. Fresh A stayed false with unchanged log and project and `example:sample:1.2.4 changed \| changed pom`. Only the POM row differed in the inventories. |
| Seed public A, copy only B's digest then fail | Release marker survived. Audit found stale publication TSV, then also a missing project TSV when removed. Retrying all four from restored B matched retained B recursively. |

**Measured customer work.** Against an already wired four-file build, the blocks above contain 10 capture, 4 binding and 10 lookup/comparison lines including repeated names (24 total, 23 additional). The final line replaces the existing compare command. The sample adds one assemble dependency. Inlining the nine restore lines again for upload brings the addition to 32 lines. Counts exclude supplied inputs, step wrappers, existing release and upload commands and provider setup. A stable cycle with verified attachment uses one capture, one bind and two restores (attachment and next comparison), plus one upload and an optional four-file audit. Two Gradle launches here for generation and comparison, one if lookup fails. Publication was a supplied result, so retain the real release invocation and version calculation separately. A manual operator runs capture, verifies and binds the winner, restores for upload, uploads, then looks up and restores for comparison (five actions counting each block once, plus audit). Repair adds restore, retry and audit.

The digest, log, project and Maven files occupied 64 + 216 + 252 + 382 = 914 bytes per attempt. Add 379 checksum bytes per attempt and one 35-byte binding. B alone cost 1,328 bytes, A/B/C together 3,914, excluding filesystem allocation, temporary copies and external publication records. These are small sample payloads. The unresolved cost is obtaining and protecting the binding, including access control, retention and recovery. No hosted storage, remote writes or client edits.

##### Can Tagger identify the publishing attempt?

**For exact attempt attribution**, today's task gives the caller no durable association between a release ID and a capture. This matters if recovery requires that exact capture. See [normal reruns](#normal-reruns) for ordinary comparison. A successful retry can preserve release availability even when attribution is impossible.

**Local replay, 2026-12-21.** Apply Tagger from `:tools:tagger-plugin:pluginUnderTestMetadata` at `35e2b049e207` in a disposable Gradle project. Enable GitHub releases and put a simulated gh first on the Exec tasks' PATH. Run `./gradlew -p "$project" -Pversion=1.2.4 githubRelease -x tag` with the tag assumed present. For the last two rows enable githubReleaseDraft and invoke githubReleasePublish instead, with no assets. Each executed release Exec returned zero and declared no output files. The stand-in held repository sample, tag 1.2.4, ID 42 and commit bbb fixed across histories. The two reset cases intentionally replayed the same responses under different assumptions about who created the release.

| History | gh calls in order | Caller saw |
| --- | --- | --- |
| B creates published release | view fails with `release not found`, create succeeds | Simulated tag URL |
| C retries at bbb | view succeeds | Already exists, skipping creation |
| B creates but loses response | missing, create reports connection reset, view succeeds | Retry diagnostic then same skip |
| B's request never arrives and another attempt creates | Same reset and successful lookup | Identical retry and skip |
| Earlier attempt left a draft | view succeeds, isDraft true, edit --draft=false | Creation skipped, edit succeeded |
| Rerun after publication | view succeeds, isDraft false | Both skipped |

The [create script](../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/tagger/GithubReleaseCreateArguments.kt) prints combined create output on success and discards successful view details. The URL distinguishes the first fixture path but carries no numeric ID. Even a protected trace of these calls cannot distinguish the two resets. [gh release create](https://cli.github.com/manual/gh_release_create) checks remote tag existence with `--verify-tag`. It doesn't compare the tag to the capture's commit. A later [gh release view](https://cli.github.com/manual/gh_release_view) can report databaseId, tagName, isDraft and publishedAt, but a deleted and recreated release could occupy the same URL. The [publish script](../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/TaggerPlugin.kt#L214-L228) can also accept a published state after edit failure. Even an acknowledged edit cannot identify which attempt supplied the draft contents.

**Replay with extra evidence.** Copy the [retained store](#retained-copy-on-5200) without winner. Before release associate B with its capture, checkout bbb and java-default selection. In a separate optional step model the same attempt receiving a [REST create response](https://docs.github.com/en/rest/releases/releases) of `201 sample 1.2.4 42 false` (status, request repository, tag, ID, draft). Require 201, non-draft, matching expected identity and a remote tag peeled to the captured commit. These were supplied facts, including stable refs and trusted attempt identity. No such receipt came from Gradle.

- A write to an unavailable store failed after successful creation. The caller preserved exit zero. With no receipt and no winner, step 3 stopped before Gradle with only false.
- With the receipt and writable store, step 2 recorded `sample 1.2.4 42 bbb java-default B`. Even forcing C through the write hit noclobber. Step 3 on Fingerprint 5.20.0 appended true for B. A retained false and reported changed pom. Expecting aaa stopped lookup before comparison.
- Keep a valid prior binding through every skip or failed retry. With no binding, never guess from the remaining captures. Recheck the published ID, tag, peeled commit and selection at restore. A mismatch leaves normal calculation in place.

**Decision for the maintainer.** Both automated options need the same protected captures, checksums and create-only binding measured above, plus trusted run/attempt metadata and response retention. Protect refs against movement during publication. A later SHA check alone cannot exclude a temporary move. For drafts also retain the ID-to-capture record through any asset changes and verify the same ID became published. Otherwise skip comparison.

| Option | Work beyond capture and restore | Manual selection |
| --- | --- | --- |
| Keep current task alone | One release invocation, no new evidence storage. Without independent evidence skip binding and comparison. | None if accepting fallback. Recovery requires an operator with independent proof to verify and bind once. |
| Caller owns creation | Replace the create operation with one authenticated POST to repos/{owner}/{repo}/releases that retains the 201 body. Caller owns tag checks, retries and reconciliation. Avoid a second creator. | None on verified direct success |
| Tagger exposes evidence (hypothetical) | Same Gradle invocation. Tagger would need to obtain the original response and pass it to the trusted caller separately from release status. A created flag alone loses the ID. | None on verified direct success |

For either automated path budget a remote tag resolution at publication and again at lookup (e.g. `git ls-remote --tags` including peeled refs), a published release lookup by tag at restore and an optional conditional write after creation. A draft adds publication verification by ID. Ambiguous histories still need independent evidence or fallback. No hosted permissions, concurrency guarantees or adoption were tested.

##### What changes on recovery

Use [the 16 observed comparisons](#partial-replacement) at 1.2.4. B is released, A differs only in POM description. Pairs are `-PtaggerForceSnapshot` for checkouts **A / B** with the existing success guard. The middle column uses today's reader on whatever arrived. The last column is a deduction for individually verified remote files with trusted B hashes. A complete trusted local B copy always gives the clean row.

| Remote digest / reports | Without provenance check | After filtering against B |
| --- | --- | --- |
| B / B | false / true, A sees changed POM | same |
| missing / B | false / false, A sees change, B unchanged | same |
| B / missing Maven TSV | false / true, A lacks Maven explanation | same, other reports still usable |
| A / B | true / false, A skips reports, B sees unchanged | false / false, digest unavailable, A sees change |
| B / A | false / true, A sees unchanged | false / true, suppress stale Maven explanation |
| A / A | true / false, B sees change against wrong baseline | false / false, no trusted POM evidence |

The single missing TSV row follows the [reader](../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/ReleaseComparison.kt#L104-L116) and independent report controls. Identical logs and project TSVs remain usable. Without any trusted evidence both inputs are false and no explanation is authoritative. After restoring and verifying B, every row returns to false / true with the changed POM visible to A. False allows normal calculation. A match skips reports, so audit completeness separately. The [overwrite trial](#candidate-handoff-evidence) showed the live digest changed while the saved Tools tree stayed intact. Uploading overwritten live files instead would present an unverified attempt. If capture itself happened too late, discard it.

##### Cost and ranking

The ranking below assumes recovery must work despite conflicting writes and lost workspaces. For [normal reruns](#normal-reruns), the explicit paths alone suffice for best effort.

Count the [cycle totals](#cost-across-the-cycle) with [Tools adoption](#tools-adoption-at-tool-228), adding one Jsmints step id for the guard. Changed lines replace their originals. Exclude comments. These are estimates for the displayed wiring, with existing planner and publisher internals excluded as before. No hosted measurements. Count one manual operation per inspect, restore, repair, rerun or verify action, assuming one conflict and a retained copy.

| Stable path | Gradle / Actions / local helper lines | Gradle launches / separate upload commands | Customer filename occurrences in receipt or outgoing workflow |
| --- | --- | --- | --- |
| Tools either binding | 122 / 51 / 0 | 9 / 0 | 4 receipt entries, no upload list |
| Jsmints raw four, ordinary upload | 38 / 34 / 0 | 5 / 1 | 4 |
| Jsmints retained copy above | 38 / 42 / 0 | 5 / 1 | 8 |
| Jsmints single archive below | 38 / 43 / 0 | 5 / 1 | 8 member mentions plus 2 archive references |

The compact cp line counts once but repeats four names. Capture adds six lines, upload one, lookup guard one. No previous copy saves one Gradle launch. Each policy still chooses one inventory, one report depth and one failure policy. Retention adds a storage choice and a winning-attempt decision. Budget one durable save and one lookup/restore per stable cycle, plus four reads and comparisons per full remote audit. Provider configuration, permissions, retention period, storage volume and recovery automation are **additional, unmeasured**. Zero helper lines does not mean those capabilities exist. If supplied manually add two routine actions to retain/bind and retrieve/validate. Never trade away verification to meet the line count.

1. **Prefer existing four files with independent provenance.** Tools already pays for draft verification. For a hole rerun the supported draft upload/publish path with preserved inputs (one operation including automatic verification). For a conflicting name inspect, explicitly repair the draft under release-owner control, then rerun (three). Add a restore if the workspace was lost. Never automatically delete a published asset. Jsmints can keep comparing from B with zero public repair actions. To repair after interruption restore B, rerun the tolerant upload and verify (three). Without retention, inspect the attempt and withhold the override (two decisions) until independently recovered or superseded. No safe retry from arbitrary regenerated bytes.
2. **Single archive redesign if consumers migrate.** In the same tolerant upload step after cd, replace the six gh lines with the seven below. Keep the external winning-attempt binding and retained directory. Verify the downloaded archive's exact unique regular members and bytes against B before trusting it. One remote read instead of four, same three recovery operations. Even an intact old archive can be wrong. Interrupted replacement can leave no usable archive and loses independent report retrieval.

```sh
tar -cf ../fingerprints.tar \
  aggregate-fingerprint.txt \
  aggregate-fingerprint-manifest.log \
  project-fingerprints.tsv \
  publication-fingerprints.tsv
gh release upload "$TAGGER_VERSION" \
  ../fingerprints.tar --clobber
```

**Third choice. Keep explicit paths alone only with equivalent operational controls.** Freeze outputs through release, independently retain the winning bytes and verify or skip suspect comparisons manually. That costs the same two routine archive actions plus checking the live set before upload and filtering remote downloads before comparison. No line savings over the raw control pay for those checks. A local Sync alone [added four lines](#candidate-attachment-rehearsal). A fifth manifest beside mutable assets can itself be stale. Moving best-effort upload into required Tagger validation would gate release and suppress snapshot attempts. Reject both shortcuts.

**Upgrade rehearsal.** Once, audit the four-file selection, pin compatible plugins across the composite and keep explicit Maven wiring across January's default change. Try the retained-directory diff on 5.x. Compare a trusted 5.x B directory at `-Pversion=1.2.4` with the upgraded reader on unchanged B and the A edit. Require the clean row and check the POM explanation before enabling export. Keep Tools' included inventory and publication versions separate. If evidence is absent, digest semantics changed or coverage differs, disable export for that baseline. The first usable replacement is the next actual stable release generated with the new selection and verified draft or independently bound capture, e.g. 1.2.5 read at 1.2.5 on the following run. A snapshot or unconfirmed retry cannot establish it.

No handoff break recommended, even with migrated readers. A bundle still needs external identity, Tools planning consumes the individual Maven TSV, and removing loose files breaks old readers. Dual delivery adds a fifth asset, a second representation to verify and another upload failure mode. Reconsider only if measured transfer costs justify that change. Keep provider and directory APIs. The [rehearsal](work_completed/TOOL-235-fingerprint-retained-copy.md) measured local retention and left hosted binding open. The examples are design sketches grounded in local evidence and source inspection. No remote order, atomic replacement, hosted retention or major-version interoperability was demonstrated.

#### Candidate attachment rehearsal

**Advice for the maintainer.** Document the provider pattern and keep the existing upload policies. Fingerprint already defines the reader's names and producer defaults. A shared copy operation could enforce those names after customization, but neither default consumer saves code at equivalent behavior. Revisit if customers routinely rename outputs. No API or migration was adopted.

**Provider handoff.** Start after version calculation. In a disposable Java build with a local Maven publication, run at the candidate version and the same targets as the previous comparison. The [archive providers](../tools/fingerprint-plugin/README.md#archive-fingerprints) carry the task dependencies. Pick one source line inside the Sync. For four files first set the aggregate's publication input as in the preceding example.

```kotlin
val a = tasks.aggregateFingerprints
tasks.register<Sync>("stage") {
    from(a.flatMap { it.outputFile }, a.flatMap { it.outputManifestFile })
    // For all four replace the preceding line with
    // from(a, a.flatMap { it.publicationManifest })
    into(layout.buildDirectory.dir("release-fingerprints"))
}
```

For default names Tagger can consume exactly the same arguments directly, e.g. `tagger.githubReleaseAssets.from(a, a.flatMap { it.publicationManifest })`. This appends to other assets. Selecting the aggregate alone gives three outputs. The Maven inventory is an **input**. Reading it back through the aggregate, as [compareRelease](../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/ReleaseComparison.kt) does, avoids a second producer choice. This works for a local publication task and for Tools. It does not infer which diagnostics to ship.

**Alternative.** Replace the source line with `releaseFiles(false)` or `releaseFiles(true)`. This disposable Kotlin build-script helper represents the work a shared API would absorb. It maps names at staging time, before a publisher sees the files.

```kotlin
fun Sync.releaseFiles(all: Boolean) {
    val aggregate = tasks.aggregateFingerprints
    from(aggregate.flatMap { it.outputFile }) { rename { "aggregate-fingerprint.txt" } }
    from(aggregate.flatMap { it.outputManifestFile }) { rename { "aggregate-fingerprint-manifest.log" } }
    if (all) {
        from(aggregate.flatMap { it.projectManifest }) { rename { "project-fingerprints.tsv" } }
        from(aggregate.flatMap { it.publicationManifest }) { rename { "publication-fingerprints.tsv" } }
    }
}
```

**Tools.** In the [root build](../build.gradle.kts#L80-L120) the current collection serves both the live branch and the uniform save. A smaller change than a helper is to replace just the second argument.

```diff
-val fingerprintAssets = files(tasks.aggregateFingerprints, toolsManifest)
+val fingerprintAssets = files(tasks.aggregateFingerprints, tasks.aggregateFingerprints.flatMap { it.publicationManifest })
```

The longer expression reuses the choice but saves no lines. The helper instead replaces `from(fingerprintAssets)` with `releaseFiles(true)` in the save. Keep the live collection for unplanned builds. Keep `includedPublicationManifest("tools")`, its explicit build dependency and deferred single file on the aggregate. The included-build lookup assumes the default location. A moved included file still needs a customer-supplied path and producer. Renaming at staging cannot fix a wrong input.

The [planned branch](../build.gradle.kts#L232-L257) takes the saved tree alongside schemas, CLI downloads and other selected assets. Keep the dashboard record, source inputs, [candidate receipt](../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/archive/ArchiveRelease.kt), project header check and remote verification before draft publication. These protect the plan and the release. A file collection cannot replace them. [Tagger](../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/TaggerPlugin.kt#L143-L209) uses the collection for validation and upload. Tools supplies the job token and requires success. Snapshot versions disable Tagger's GitHub tasks even though producers can still run.

**Jsmints.** In the [consumer patch](#consumer-patches), keep the separate step after release. For two files omit the TSV lines. For four keep the audited selection and the Maven input on the aggregate.

```yaml
- name: Include fingerprint
  continue-on-error: true
  run: |
    gh release upload ${{ env.TAGGER_VERSION }} \
      build/aggregate-fingerprint.txt \
      build/aggregate-fingerprint-manifest.log \
      build/project-fingerprints.tsv \
      build/publication-fingerprints.tsv \
      --clobber
```

With the helper, add the four-line Sync above using the chosen helper call and insert `:stage` alongside `assemble check` in the existing candidate build command. Replace each `build/` prefix above with `build/release-fingerprints/`. Keep the PAT in the job environment. Generation still gates release. A subsequent upload failure is tolerated. The workflow has no snapshot guard on this step, so a missing snapshot release can still cause a tolerated attempt. Moving upload into Tagger would change both failure handling and snapshot behavior.

**Nonblank lines retained / removed / added**, comparing each before and after independently. Count a changed line as one removal and one addition. The nine helper lines are extra once if locally maintained, or zero customer lines if supplied. The standalone Sync comparison counts the task and shared aggregate binding separately from consumer integrations.

| Change | Gradle | Actions | Helper |
| --- | --- | --- | --- |
| Standalone Sync, either set, inline provider choice → helper (drop local a) | 3 / 2 / 1 | 0 / 0 / 0 | +9 |
| Tools collection, save source and planned/live selector → derived collection or helper save | 2 / 1 / 1 | 0 / 0 / 0 | +0 or +9 |
| Jsmints two → four explicit files, same build command | 0 / 0 / 0 | 8 / 0 / 2 | 0 |
| Jsmints two → staged explicit two | 0 / 0 / 4 | 5 / 3 / 3 | +9 |
| Jsmints four → staged explicit four | 0 / 0 / 4 | 5 / 5 / 5 | +9 |
| Jsmints four → staged wildcard | 0 / 0 / 4 | 5 / 5 / 2 | +9 |

Jsmints counts the build command and upload step. A wildcard saves three Actions lines for four files (one for two), but silently changes the list if a file disappears or another appears. Even a supplied helper adds four Gradle lines here. Tools counts only the three attachment lines, with no Actions attachment list. Its planning and validation stay intact. Exclude temporary resolver and plugin pins, producer configuration, incoming comparison, unrelated assets, and the experimental driver throughout. The standalone binding can also disappear with inline task references. It is no reason to ship an API.

#### Candidate handoff evidence

Local offline runs used Tools `465513b7`, Jsmints `afb9729d` with the [single-task rehearsal](#single-task-rehearsal) local plugin JAR (9.221.0, SHA-256 prefix `42675e1f8c6a`) and the same JAR for the Java sample. Default targets, no configuration cache. No release, publish, registry write, credentials or hosted runner. Commands below use the wrapper in the consumer and a clean staging directory.

1. **Names and bytes.** Generate the sample aggregate at 1.2.3, then run `./gradlew -Pversion=1.2.4 :clean :direct :stage` where direct uses the provider line and stage the helper in separate directories. Both sets matched recursively. Use the handoff itself as `--directory` for `./gradlew -Pversion=1.2.4 :compareRelease --directory="$handoff" --reports=log` or `--reports=all`. Both matched unchanged. With a resource edit both logs showed removed and added source and JAR rows. All reports also named the changed project, JAR and module metadata. Restoring the resource and changing only the POM description gave unchanged log and project, changed POM. No baseline repairs.
2. **Names after relocation.** Moving the log to `other/custom.log` left `custom.log` in direct. After the edit the reader reported a missing baseline log. The helper produced the original standard name and bytes and the diff worked. A customer can use just that one rename rule for a customized output.
3. **Composite choices.** At Jsmints 5.18.3 the two explicit paths and then all four matched their respective staged directories byte for byte. Four included 140 Maven rows across 31 publications and matched on readback. At Tools 6.19.15 the real save matched the three root outputs and only the included Tools inventory (228 rows). A separate helper Sync matched the save, including on a repeat with the derived collection diff above. Regenerating at 6.19.14 changed the live digest while the selected saved tree and receipt stayed identical. Reading the saved directory at 6.19.15 matched.
4. **Failure boundaries.** Forcing Maven generation to throw left both two-file paths working without Maven input. With that input, generation failed before staging. A truncated Maven header failed aggregation. In an isolated Tools validation task with the saved tree plus LICENSE, withholding the log removed it from the tree before existence checking. The real receipt function rejected the missing name. A broken project header changed the receipt and failed the copied project check. An Exec stand-in returning 1 failed required delivery and continued under ignored exit status. With one staged TSV removed the stand-in received just three paths. These probes exercise selection and policy separately. Draft ordering, unrelated production assets, tokens, snapshot execution and actual upload errors were inspected by source only.

### Equivalent four-file options

Compare the same four files and leave upload policy fixed. Steps and launches below cover lookup through calculation, match then mismatch. The earlier three-step local example groups workflow steps without extracting code. The measured local port in the table uses the original Tools step boundaries. Counts for proposed tasks assume no hidden Gradle launches.

| Owner | Customer responsibilities | Steps / launches on match → mismatch |
| --- | --- | --- |
| Local wiring | Tools 104 lines, worked Jsmints port 84. Each owns four incoming names, per-file retries, ordering, flags, comparisons and log diff | 3 / 3 → 7 / 4 |
| Tagger retrieval only | Replace gh calls with explicit tag and four names. Both callers still coordinate comparisons, deferred requests and log diff. Requires CLI, .tagger, JVM and Node support for retrieval | 2 / 3 → 3 / 4 if downloads join comparison graphs in grouped steps |
| Fingerprint task | Tools 68 lines, Jsmints 29. Neither names incoming assets or translates comparator failures. Each retains lookup, one report choice, snapshot policy and upload | Tools 3 / 3 → 3 / 3, Jsmints 2 / 3 → 2 / 3 |
| Separate integration plugin | Same task and counts plus at least one plugin declaration per root and a compatible version to manage. Isolates GitHub dependencies but adds another marker, publication and compatibility matrix | Same as Fingerprint |

A separate integration could also resolve Tagger's version. That still requires a handoff before configuring the build at that version. Tools needs the tag, first-release status and directory for other readers. Start with the existing Fingerprint plugin because both consumers already apply it and the release comparison can work with a version supplied by any caller. Revisit isolation if GitHub support would burden ordinary file-only consumers. Hosted runtime and migration costs remain unmeasured.

#### Portable TestMints replay

2026-12-22, [TOOL-262](work_completed/TOOL-262-portable-klib-output.md). Reuse the grouped rehearsal and toolchain above. Local repositories only. In each libraries build supply the absolute libraries directory as the main KLIB relative base on all eight non-JVM targets. Keep ordinary comparison and delivery checks. The first candidate 1.2.7 against grouped 1.2.4 advanced 105 (80 changed and 25 references), retaining only the processor root and JVM. The [temporary package dependencies](work_completed/TOOL-261-selective-js-packaging.md) allowed recovery after 32 staged publications. The next 73 completed staging, then 105 Central uploads and both simulated Portal projects completed. The proof covers 474 Central files and 12 Portal files. Record SHA-256 `d4cae7db46568b1be8c3449916c5be11e20aa53e2e0ad1ca424c9b68e2d9dce2`.

Save the verification pair before planning. Move the producer away. Use clean sources, external repositories and tag assets under different parents. Compare at 1.2.7, export that tag and plan 1.2.8 at 1.2.3. The uncached build and the cache-enabled build both matched `093ab15db2cfb87ef6f1ac3b8426cea26c4e782bd190ff120fcbba5367042b3f`, the complete manifest and both TSV inventories byte for byte. Both releases retained 107 and executed zero staging, Central or Portal uploads. The cached verification first built the same version at the second path with 43 cache hits, then compared there. Do not infer cross-root KLIB task hits from aggregate equality.

**Debugger reproduction.** Link the standard and report JS, Wasm JS and macOS arm64 KLIBs with kotlin-test in a standalone Kotlin 2.5.0 multiplatform consumer. The six probe inputs matched the local 1.2.7 Central KLIBs byte for byte. Place matching Standard sources at `standard/src` under the consumer. Pass a throwing callback to `captureException(work)`, then print `CompoundMintTestException(mapOf("lookup" to exception!!)).message`. Use development executable compile sync for JS and Wasm JS and linkDebugExecutableMacosArm64 for Native.

- Node 26.15.1, maps in `build/compileSync/<target>/main/developmentExecutable/kotlin`. Default JS paths point below the map directory. Set the development link task's sourceMapPrefix to six parent steps and include the consumer root in -source-map-base-dirs. Read the emitted map relative to its URL and sourceRoot. Node SourceMap.findEntry at zero-based lookup.js 35:10 and 41:16 resolved to CaptureException.kt 4 (work call) and 7 (caught value). V8 moved the call breakpoint to 35:6, the caller in Main.kt. Inspector stopped at testmints-standard.js 92:22 and read CompoundMintTestException.kt 11 (message interpolation).
- Default Wasm mapped only Main.kt and NATIVE_IMPLEMENTATIONS.kt. On the Wasm link task add `-Xwasm-source-map-include-mappings-from-unavailable-sources`. That restored mappings but yielded bare filenames. A diagnostic base of / revealed that relative files resolved beneath the Kotlin daemon working directory. Supply that absolute directory and the consumer root, separated by the platform path separator, to -source-map-base-dirs with the same prefix. Inspector stops in lookup.wasm at offsets 361704, 361743 and 344310 mapped to the actual source text at CaptureException.kt 4 and 7 and CompoundMintTestException.kt 11. These offsets belong to this build only. Hardcoding the observed daemon path is unsuitable for rollout.
- From the consumer root use LLDB breakpoint set and source list with -f and -l. CaptureException.kt 7 resolved inside probe as an inlined captureException frame, CompoundMintTestException.kt 11 inside message. Both source listings read the intended statements. Live launch was not established.

**Repeatable local link configuration.** Rebuilt after moving the migration producer away. With `-Pkotlin.compiler.execution.strategy=in-process` the Gradle daemon directory worked in place of the Kotlin daemon path. In this single-project consumer the following options on the two development executable link tasks reproduced the JS reads and Wasm stops above. Calculate the prefix from the output layout for other consumers. Gradle daemon layout and compiler strategy remain consumer assumptions. An empty path entry or dot with the default Kotlin daemon still yielded bare filenames. The Native executable printed the expected failure message outside LLDB. The link emitted missing stdlib cache object warnings, so the LLDB result covers TestMints sources only.

```kotlin
compilerOptions.sourceMapPrefix.set("../../../../../../")
val daemonDir = gradle.gradleUserHomeDir.resolve("daemon/${gradle.gradleVersion}")
compilerOptions.freeCompilerArgs.add("-source-map-base-dirs=$daemonDir${File.pathSeparator}$rootDir")
// Wasm JS link only
compilerOptions.freeCompilerArgs.add("-Xwasm-source-map-include-mappings-from-unavailable-sources")
```

**Processor branch.** Independently from the same 1.2.7 assets, append the JVM provider edit above and verify 1.2.9 before selective assignment. Clean uncached and cache-enabled checkouts matched on the full manifest, aggregate `9c05550b2f2b8490b660df06c67059027772cbbd6744bab67b3216a8b60980f1`, both inventories, plan, proof and record `cde4ad5c9bc51eb6cde4e2de48edb379d2e0b4ccb95adf53607ef7857f539e0c`. Each delivered five to staging and Central, only Action to simulated Portal. Neither this nor the unchanged release needed the temporary package dependencies. Run verifyMixed with pluginVersion, processorVersion and bomVersion 1.2.9, logsVersion, libraryVersion and spyVersion 1.2.7 and the three Action library expectations at 1.2.7. Both compiled AddDispatcherExecuteKt.kt and produced browser-mocha-mint-logs.js and karma-mint-logs.js. The consumer compiled the wrapper and resolved the umbrella, without executing a dispatcher.

#### Debug a published TestMints dependency

2026-12-22, [TOOL-262](work_completed/TOOL-262-portable-klib-output.md). Repeat the callback example above in a fresh Kotlin 2.5.0 consumer with only `implementation("com.zegreatrob.testmints:standard:1.2.7")` in commonMain, resolving the local Central simulation through Gradle metadata. No local TestMints source tree, compiler overrides or file dependencies. JS, Wasm JS and macOS arm64 ran and printed the expected message. Both exception files matched the original bytes in all three target source JARs under `commonMain/com/zegreatrob/testmints/`.

- JS had no embedded text for these files. The three generated positions above pointed at nonexistent files relative to the maps. Replacing `standard/src/commonMain/kotlin/` with `commonMain/` when reading the published JS source JAR recovered lines 4, 7 and 11. This was a manual map read, not automatic IDE attachment.
- LLDB resolved the inline breakpoint but printed no source. Extract the macOS arm64 source JAR and run `settings set target.source-map standard/src/commonMain/kotlin <absolute-extraction-directory>/commonMain`. Both source list commands above printed the expected text without relinking.
- The default Wasm map contained only Main.kt and NATIVE_IMPLEMENTATIONS.kt. Path mapping alone cannot recover absent entries. Adding only `-Xwasm-source-map-include-mappings-from-unavailable-sources` to compileDevelopmentExecutableKotlinWasmJs restored bare filenames. With explicit matching to the two files in the Wasm JS source JAR, Node Inspector stops at offsets 362183, 362222 and 344857 yielded lines 4, 7 and 11. Bare names can collide across dependencies. This control requires a consumer linker option. No producer-only solution demonstrated.

#### One-off debugging from a consumer test

2026-12-22, [TOOL-262](work_completed/TOOL-262-portable-klib-output.md). RoB accepted checking a one-off command with no changes to consumer build files. Local macOS arm64, Kotlin 2.5.0, Gradle 9.9.4, Node 26.15.1. Disposable fixture and init script under `/private/tmp/t262.2u5V` on the rehearsal host. These paths are temporary.

**Who controls Wasm mappings?** Republish the same Standard sources with Report 1.2.7 in a standalone KMP build. Use absolute paths for 1.3.0, a relative base at the producer's parent for 1.3.1 and additionally set `-Xwasm-source-map-include-mappings-from-unavailable-sources` on compileKotlinWasmJs for 1.3.2. These versions exist only in the separate local fixture repository. Clean the consumer between links.

- With 1.3.0 and producer present, the Wasm map named both exception files and LLDB listed both lines. Move the producer away and relink the same dependency. Both Wasm entries disappeared. JS referenced missing files and LLDB still resolved the breakpoint but printed no source.
- The 1.3.1 and 1.3.2 Wasm KLIBs both hashed to `ab5ca418f71db17cf9be467b13e7ad9be79d814ca945cb228fbbc0c0956fcbbd`. The 1.3.2 consumer Wasm map matched the unavailable 1.3.0 map byte for byte. In the installed compiler, SourceMapsInfo reads the link configuration, SourceMapGenerator calls SourceFilePathResolver.getPathRelativeToSourceRootsIfExists and the resolver checks local file availability unless the link opts in. A source JAR alone cannot restore discarded entries.

**Debug session.** From `consumerCheck`, a single-project build with default js, wasmJs and macosArm64 targets and kotlin-test and Standard 1.2.7 on commonTest, run:

```sh
./gradlew --no-configuration-cache -Pkotlin.compiler.execution.strategy=in-process -I ../testmints-debug.gradle debugTestMints --offline --build-cache
```

The disposable init script configures the Wasm test development link only. It adds the unavailable-source option and uses the Gradle daemon directory and project directory as source map bases. The compiler warns about the duplicate base argument and uses the last. The task requests both development test compile sync tasks and the Native debug test link. For each test compile configuration reselect TestMints sources via an artifact view with documentation category, sources type and kotlin-runtime usage, preserving target attributes. Sync commonMain files to `<module>/src/commonMain/kotlin/<package>` relative to each debug directory in `build/debugSources`. Copy JS and Wasm executable trees at their original depth and include the consumer Kotlin sources for Wasm. Start LLDB from the Native source directory with the printed test executable. No global debugger settings or modified consumer scripts.

**Checks.** FailureTest.messageIdentifiesTheFailedPhase captures a callback throwing "probe" and checks the exact compound message naming "lookup". Run Node Inspector on lookup-test.js and import lookup-test.mjs and invoke startUnitTests. Read the map at each generated location and resolve from the actual map URL. In JS, 47:10 and 53:16 mapped to CaptureException.kt 4 and 7. V8 paused at the caller at 47:6, the inline closing brace at 59:20 and the library interpolation at 92:22. Wasm paused at 365535, 365574 and 346539 and read lines 4, 7 and 11. The macOS test passed. LLDB resolved line 7 inside the inlined captureException in the named test and listed both line 7 and the interpolation on line 11. Live launch stalled even with LLDB initialization disabled and was terminated. No IDE auto-attachment or other Native host verified.

Clean replay restored six tasks from cache including the Native link and Wasm test link. The same source reads worked. A subsequent ordinary wasmJsTestTestDevelopmentExecutableCompileSync without the init script relinked and again contained only NATIVE_IMPLEMENTATIONS.kt and FailureTest.kt. This is a proof for commonMain with the fixture's targets and output layout. It does not deliver a maintained command or establish the result for arbitrary source sets.


**Integrated command.** TestMints MINT-11 (`5c13725afdcc9f0c34f3b3184c0983a692921834`) supersedes the disposable script. Use `-I /path/to/testmints/gradle/debug-testmints.gradle` with the options above. Use the printed directories under `build/testmintsDebug`. The task uses available default JS, Wasm JS and host Native test targets and skips empty source selections. The final command reproduced the source reads after a clean cached build. See the TestMints README section “Debug a published dependency”.

### Hosted selective delivery

**2026-12-22 — RoB decided to hold both paths.** Keep ordinary TestMints releases, quota pause and snapshot policy unchanged. Even a library-only change must prove retained plugins. The safe endpoint today is read-only inventory and the [isolated file rehearsal](#stable-release-loop). Stop before invoking a hosted selective `release`, including a paused one. The following recovery actions describe proposed capabilities. No hosted retry command is established.

#### What a new runner actually finds

Public GETs on 2026-12-22, independent of the local fixture. The [12.8.2 release](https://api.github.com/repos/robertfmurdock/testmints/releases/tags/12.8.2) and [12.8.0 release](https://api.github.com/repos/robertfmurdock/testmints/releases/tags/12.8.0) reported immutable and exposed only the aggregate digest and manifest. The [BOM metadata](https://repo.maven.apache.org/maven2/com/zegreatrob/testmints/testmints-bom/maven-metadata.xml) listed 12.8.0 as release. Its POM constrained both implementations at 12.8.0. This makes 12.8.0 a useful sample. Full uniform coverage remains unproven. Neither tag supplies the record or proof. [Immutable releases](https://docs.github.com/en/code-security/concepts/supply-chain-security/immutable-releases) preclude retrofitting the pair.

To reproduce, GET each Maven path from repo.maven.apache.org/maven2 and plugins.gradle.org/m2 following redirects. Use group com.zegreatrob.testmints for action-mint-plugin and mint-logs-plugin. For each ID below use the ID as group and ID.gradle.plugin as artifact. Compare SHA-256 of response bodies and request each .asc separately.

| 12.8.0 plugin ID | Central marker POM SHA-256 prefix | Portal marker POM prefix | Marker .asc HTTP Central / Portal |
| --- | --- | --- | --- |
| com.zegreatrob.testmints.action-mint | d3ecaacfb2 | 2bf1a6ac5d | 200 / 404 |
| com.zegreatrob.testmints.logs.mint-logs | 678c0b0ce9 | 45474b89c3 | 200 / 404 |

Both Portal POMs point to the expected implementation version but omit Central metadata including license and SCM. All ten implementation files (JAR, sources, Javadoc, module and POM per plugin) matched across hosts and returned 200 for signature requests. Portal implementation downloads ended at plugins-artifacts.gradle.org as described in [Gradle mirroring](https://plugins.gradle.org/docs/mirroring). HTTP success establishes neither signer nor execution. These observations cover one version.

[Capture](../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/SelectivePublication.kt) derives assignments from uniform inventories. [DeliveryEvidence](../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/DeliveryEvidence.kt) takes hashes from staging and requires the same bytes at every designated destination. Capture alone cannot authenticate a rebuild against historical inputs. Even unsigned capture cannot reconcile the two marker hashes. [Signed verification](../docs/fingerprint-plugin-bom.md#verify-signed-delivery) additionally requires every detached signature in all locations, including retained versions, and binds record and keyring digests. Copying Central into the Portal snapshot would manufacture evidence. Keep the rule unless RoB approves an alternative.

#### Readiness and recovery by boundary

Code inspected at Tools 420c8763 and TestMints 196a7854 (main.yml, root and both included build scripts, sonatype-publishing convention). Service contracts below consulted 2026-12-22. Read the last column only after the proposed support ships and rollout is authorized.

| Owner and durable identity | Today and last safe step | Proposed resume on a clean runner |
| --- | --- | --- |
| CI reader, trusted tag and commit, read-only gh and public Maven GETs | Check previousVersion against actual delivery. Download aggregate pair for comparison. Stop at absent release.record, missing proof, incompatible files or uncertain tag. No automatic staging restore. | Bootstrap on a future authorized uniform draft with matching verification inventories, signed staging and independent snapshots. Verify capture before attaching four assets. Persist original staging separately. Reject any newer paused or undelivered tag as a selective baseline. |
| Release owner, candidate, approved plan digest, Git ref and signing key | [Root staging](../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/RootSelectivePublication.kt) checks plan and previous delivery before stage → tag → release. Rehearse locally through stage. Paused gates uploads and proof but can still stage, tag and create a draft. Omitting the property restores ordinary behavior. | Persist candidate bytes, decision, expected Git SHA, plan, inventories and receipts before effects. The receipt hashes absolute paths, destinations.tsv records them and release configuration deletes candidate delivery.tsv before revalidation. Preserve independent evidence. Restore identical paths or regenerate and compare against the approved attempt before effects. Recheck approval and pause on every resume. Tagger core returns success without pushing a matching local tag. Read the remote tag, reuse only that SHA, stop on drift or unknown push. Keep signing secrets in trusted CI and authorized public keyring outside the repositories. |
| Central, included build, namespace, candidate and staging repository ID, Portal user token via SONATYPE_USERNAME/PASSWORD | [SelectiveDelivery](../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/SelectiveDelivery.kt) permits only file Maven URLs. Stop before Nexus initialization. Skipping an upload does not guard initialization or close finalizers. | Isolate selected signed files per build. Journal intent before submit and save returned IDs. Inspect the exact repository and deployment, close/release only a complete verified open set, wait through processing, then fetch every assigned payload and signature from Central. Freeze ambiguity or conflict. |
| Gradle Portal, publisher key/secret, project, all declared IDs and version | Stop before publishPlugins. Local guard requires complete advanced group and Maven files. No hosted snapshot reader or compatible marker proof. | After all Central reads pass, submit only advancing groups. Reconcile publisher status and independent marker, implementation and signature reads. Pending review or partial group means wait. Require positive evidence of rejection without publication before retrying the group. Escalate unknown status to publisher support. |
| GitHub, Git push authority and gh token with contents write for draft, release ID, tag SHA, asset IDs and expected hashes | Stop before creating or changing a real draft. [Tagger](../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/TaggerPlugin.kt) validates local assets, [skips uploaded names](../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/tagger/GithubReleaseUploadArguments.kt) and can publish without remote byte comparison. | Locate the same draft by ID with push access. List all pages. Upload only absent names, download and hash all four, verify record and proof against fresh reads and run consumers. Stop on duplicates, incomplete or different bytes. Publish once. Re-read published status, SHA and the bytes of all four assets after success or lost response. Quarantine an incomplete published release. |

**Ordering matters.** Current TestMints has no selective declaration. It calculates on master with aggregate force-snapshot logic, runs assemble/check, then release with a draft and two aggregate assets. Stable root publish omits included builds before 2027-01-01 UTC. When enabled, each build's publish finalizes with Sonatype close/release. Plugins publish depends on both Maven and stable Portal work, so its close follows Portal work. GitHub publication depends on both closes when stable and unpaused. There is no all-Central-before-Portal barrier. Draft creation is separate from upload. TestMints supplies job-level secrets and passes Gradle publisher credentials at release. Preserve existing authority boundaries and avoid new credentials for readers.

[Sonatype compatibility service](https://central.sonatype.org/publish/publish-portal-ossrh-staging-api/) supports the [Nexus plugin](https://github.com/gradle-nexus/publish-plugin) used here. Its find task uses description, which alone cannot identify an attempt. Plain Maven PUT grouping by IP is unsafe across runners. A staging repository and a Portal deployment have independent state. The [direct publisher API](https://central.sonatype.org/publish/publish-portal-api/) is an alternative requiring explicit adoption. Bearer user token, bundle POST returning deployment ID, status POST by ID, USER_MANAGED validation then explicit publish, PUBLISHED then public reads. Do not assume Nexus returns that ID or a lost POST is repeatable. Check [signatures and checksums](https://central.sonatype.org/publish/requirements/) before submission. [Published conflicts require a new version](https://central.sonatype.org/faq/can-i-change-a-component/).

[Gradle publishing](https://docs.gradle.org/current/userguide/publishing_gradle_plugins.html) distinguishes validation, submission and approval. No relied-on idempotency guarantee. [GitHub releases](https://docs.github.com/en/rest/releases/releases) distinguish draft listings from published tag lookup. [Asset upload](https://docs.github.com/en/rest/releases/assets) can leave a starter after 502 or reject duplicate names. Require uploaded state and bytes. Leave cleanup of any starter to an authorized owner after ID verification.

#### Failure rehearsal and next release

- Reran [local retry](work_completed/TOOL-248-selective-release-delivery.md) with `./gradlew :tools:fingerprint-plugin:functionalTest --tests '*RootSelectivePublicationFunctionalTest.plugin delivery*'`. Pause sent nothing. Central survived Portal rejection without proof. Substitution blocked retry and remained untouched. Restoration retried only Portal. Replay sent nothing and next plan retained all.
- Disposable decision model only. Serialized status, Central read, Portal outcome and draft completeness separately for each restart. Lost submission + 404 → reconcile, PUBLISHED + 404 → wait, PUBLISHED + wrong hash → conflict. Exact Central + confirmed absent rejected Portal → Portal only, exact Central + Portal 404 → stop, verified destinations + three assets → draft only. These are proposed decisions without transport or persistence guarantees. Bound polling, then stop for owner reconciliation with IDs, service history and hashes. Absence in a snapshot never authorizes hosted resubmission.
- Ran Tagger's upload shell body with a local gh function. Listing three names and failing delivery.tsv returned 1. A fresh invocation seeing three names attempted just delivery.tsv and returned 0 on success. Listing all four including an assumed empty starter returned 0 with zero attempts. The script sees names only. Require independent readback before draft promotion.

**Proposed cost and handoff.** Follow the [clean checkout commands](../docs/fingerprint-plugin-bom.md#run-the-composite-release-from-a-clean-checkout) and [saved verification pair](../docs/fingerprint-plugin-bom.md#keep-the-verified-aggregate-for-the-next-comparison). Saving previousVersion once avoids the current second lookup on mismatch. Six root requests through release, seven with results collection. Export and plan make two status queries and three downloads plus the separate aggregate reads. Add one capture for bootstrap. Persist one protected attempt journal and frozen signed stage per active attempt, retain all referenced versions and trusted keyring bytes, four immutable assets per release. Rebuild two independent snapshots from recorded paths. At rehearsal scale 474 Central + 12 Portal payloads and their signatures cost 972 logical GETs per full sweep under current rules, excluding redirects, checksums and retries. Restore staging from protected storage. No manual file assembly. Budget one explicit selective approval per candidate (absent in current main.yml), one operator intervention per unresolved incident. Proposed recovery adds one resume invocation plus status polls and repeated reads, no new approval implied by retry.

Using the [portable processor case](#portable-testmints-replay), verify uniform 1.2.9, export comparison 1.2.3 from 1.2.7, plan and approve five advances. Two build submissions with separate close/release transitions, one Action submission, zero Logs. For the [Minspy case](#planned-and-delivered-versions), one libraries submission, zero Portal submissions. Before promotion use isolated Gradle homes, Portal markers without Central fallback, Central umbrella and libraries, apply both IDs at recorded versions and check generated processor and logging outputs. Budget two independent consumer builds and four draft uploads plus four downloads before and four after publication. Next clean job compares uniform aggregate at the published tag, exports its original comparison version and record digest, restores staging, fetches evidence anew and plans a different edit retaining the mixed versions. Stop on any disagreement. The [assessment and follow-ups](work_completed/TOOL-257-hosted-selective-delivery.md) identify who can establish hosted evidence.

#### Hosted acceptance at adoption

RoB clarified on 2026-12-22 that TestMints will first consider using this with Tools v6 or later. Repeat the [packaged rehearsal](work_completed/TOOL-268-hosted-selective-verification.md) before adoption. The hold applies to enabling hosted selective delivery. It does not delay Tools v6 or ordinary TestMints releases.

**Local prerequisite.** In Tools run `./gradlew :tools:fingerprint-plugin:rehearseSelectiveRelease --rerun -q --console=plain`. Follow the [two-registry recovery instructions](../docs/fingerprint-plugin-bom.md#rehearse-composite-recovery-with-both-registries). Look for two Central groups then one, one rejected Action request followed by one authorized retry and activation, no Logs request, and a final snapshot. This uses local Git, generated keys, loopback registry services, compatible Portal files served from released Maven uploads and a local GitHub substitute. It also requires refusal of a changed unsigned marker. [Draft recovery](work_completed/TOOL-267-verify-release-draft.md) interrupts the fourth upload for the uniform, processor and library releases. Each fresh Tagger job retries only the proof, verifies the draft, promotes once and reads all four published assets after a lost reply. The clean successor must compare against 1.0.2 and calculate 1.0.3-SNAPSHOT. Keep hosted access on hold.

1. **Before a live trial**, the TestMints release owner brings RoB the packaged results, remaining service assumptions and proposed versions. Obtain separate authorization for scope, credentials, quota, pause, bounded visibility window and who can stop the trial. Resolve marker trust before submitting anything incompatible. Never induce a production failure to test recovery.
2. **At an authorized uniform bootstrap**, verify signed staging against independently retrieved destination files, both ID mappings and the umbrella. Before publishing the draft verify the aggregate pair, record and proof. Re-read all four after publication. Start the next plan on a clean runner using only documented storage and the published tag.
3. **At an authorized processor release and library-only successor**, record sanitized attempt and service IDs, observed transitions, visibility times, hashes and resolved versions. Before each promotion apply both IDs in separate uncached consumers with Portal-only marker resolution. Resolve the Central umbrella, exercise generated processor and logging outputs and confirm only the planned versions changed. Expect Action alone then zero Portal submissions. Repeat the four-file readback and fresh plan after each.
4. **At the agreed deadline or on conflict**, stop on missing or ambiguous evidence. Reconcile any actual interruption by recorded identity before retry. Distinguish locally simulated transitions from observed hosted recovery. The owner brings the results and untested transitions to RoB for a rollout decision. Keep the hold until that decision.
