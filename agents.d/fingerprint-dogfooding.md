# Fingerprint dogfooding log

Follow the [agent tool dogfooding guidance](context/WORK_CHECKLIST.md#agent-tool-dogfooding). Record what a fingerprint helped you decide and what still needed inspection. For comparisons, include the baseline, build version and target selection when they matter. Distinguish a changed file from a conclusion about its cause or whether to publish it.

## Covering the release graph

- **2027-01-01** — TOOL-343, Tools 6.1.1 with a local 6.1.2 candidate. The GitHub reader and staged history agreed on all 61 choices and reasons, both with unchanged Maven inputs and after a Fingerprint edit. Only the GitHub reader caught a substituted commit pin. Rechecking the valid pin took 15.9 s. Cache verified archives but keep checking the mutable refs and delivery histories.

Follow-up — [TOOL-321](work_completed/TOOL-321-fingerprint-cache-guidance.md) — Explain why a cached Fingerprint comparison can hide checkout paths.

- **2026-12-22** — [TOOL-275](work_completed/TOOL-275-tools-selective-publication.md), local 9.9.8 against staged 5.23.0. `compareRelease` preserved the previous-version inventory across Linux CLI preparation. `planPublication` selected 898074 of 2527472 bytes, exactly matching the prior planner with that inventory. The version record alone missed changed delivery evidence. The new preview gate stopped a deferred marker changed to failure.

- **2026-12-22** — [TOOL-274](work_completed/TOOL-274-fingerprint-tools-distribution.md), local bootstrap. The published delivery API consumed archived file objects and origin histories directly. Replaying a cleared Portal rejection selected one plugin and no Central bytes. Tools still needs a tagged build for each older Portal origin.

- **2026-12-22** — [TOOL-273](work_completed/TOOL-273-fingerprint-tools-planning.md), local 9.9.8 against staged 5.23.0. The comparison report and current references were enough to reproduce every Maven decision with Fingerprint’s shared calculation. Holding candidate files fixed made the byte estimates comparable across selectors. The earlier TOOL-272 rehearsal had the same versions but a smaller Fingerprint payload.

- **2026-12-22** — [TOOL-272](work_completed/TOOL-272-plugin-release-orchestration.md), local comparison against GitHub 5.23.0. The staged version record and report files fed the 9.9.8 preview without a separate download loop. The standalone comparison task also served preview, removing the second registration. Tools still needed the release listing to distinguish missing assets from incomplete transfers.

- **2026-12-22** — [TOOL-271](work_completed/TOOL-271-dogfood-major-defaults.md), local candidate 5.23.1. The root audit reported six extra Dashboard files against the Tools recovery graph. The [Tools-only audit](context/GRADLE_PLAYBOOK.md#audit-the-tools-maven-archive) exposed a missing bootstrap resource, then verified 50 publications and 228 files after packaging it. The signed rehearsal also needed strict mode on release and Portal resume because both stage the plan again.

- **2026-12-22** — [TOOL-250](work_completed/TOOL-250-selective-plan-inputs.md), packaged e0730600 on Java at version 1. generateFingerprint showed a changed JAR without a changed source for a copied template, and no change for a runtimeOnly version edit. Comparing the publication files exposed the latter in both POM and module. Replanning the template edit advanced the library that staging had silently retained.

- **2026-12-22** — [TOOL-261](work_completed/TOOL-261-selective-js-packaging.md), packaged Fingerprint on the grouped TestMints fixture. Comparing planSelectivePublication’s prerequisites.txt with release task order explained why building Action pulled in 32 library uploads. The same 107 advances delivered once each when constraint prerequisites applied only to staging.

- **2026-12-22** — [TOOL-256](selective-publication-ideas.md#fresh-runners-and-checkout-paths), packaged Fingerprint at `0a84af76`, default targets. At the moved path `planSelectivePublication` separated 80 KLIB and module changes from 25 reference advances. With the original path's Gradle cache it retained all 107 without a checkout warning. Inspecting the restored IR string table explained why.

- **2026-12-22** — [TOOL-251](selective-publication-ideas.md#what-each-reader-saw), local Fingerprint at `2b215ccc`, default targets. `stageSelectivePublication` identified Action 1.6 where 1.0 was expected. Correcting constraints after template configuration passed staging and all 34 metadata comparisons. Only applying the plugin exposed three obsolete generated requests.

- **2026-12-22** — [TOOL-237](selective-publication-ideas.md#publication-project-selection), Jsmints afb9729d on 5.20.0. The dry run named 17 missing files even when a changed BOM still exported a match. With all projects and no name filter the audit identified 11 extra files behind the aggregate's ambiguous coordinate. Selecting only bom in dependency-bom verified 140 files and isolated the two changed descriptors.

- **2026-12-22** — [TOOL-242](work_completed/TOOL-242-stage-selective-plugin-update.md), local Fingerprint JAR on the TestMints subset at 1.2.3. Moving the checkout changed KLIBs and module metadata. The path warnings explained why the plan advanced all 35. Repeating from a uniform baseline at a stable path isolated five advances and a clean replay retained all 35.

- **2026-12-22** — [TOOL-241](selective-publication-ideas.md#deriving-the-assignments), disposable TestMints subset, Fingerprint 9.9.1, default targets at 1.2.3. Both builds’ `comparePublicationFingerprints` reports together isolated one changed publication out of 35. Reading the candidate descriptors explained four further advances, including the unchanged plugin marker. The edited inventory replayed unchanged.

- **2026-12-21** — In the [TestMints rehearsal](selective-publication-ideas.md#running-the-next-comparison), the two included builds’ `generatePublicationFingerprints` reports isolated the processor change to three of 474 rows at a fixed version. Neither plugin appeared in those changed rows. Applying Action Mint in a consumer exposed the additional dependency that the producer must declare for selection.
- **2026-12-21** — TestMints `af213ca5`, disposable macOS checkout, Gradle 9.9.4, Fingerprint 5.20.0 in root, libraries and plugins, default targets at 1.2.3. With [Maven inclusion](../tools/fingerprint-plugin/README.md#include-maven-files-in-the-aggregate-digest), the [Sonatype audit](../tools/fingerprint-plugin/README.md#audit-maven-publication-coverage) of `:libraries:publish :plugins:publish` identified the missing testmints-bom POM and module among 472 inventoried files. Adding `publicationProjects.set(emptySet())` in libraries verified 107 publications and 474 files. The root build paused stable registry publication for Central quota. This measures the intended graph only. Tagger 5.11.0 validated four local assets from `githubReleaseAssets.from(tasks.aggregateFingerprints, tasks.generatePublicationFingerprints)`. The build printed 80 distinct KLIB path warnings. See [selection](work_completed/TOOL-237-fingerprint-publication-selection.md), [planning](work_completed/TOOL-238-selective-distribution-consumer.md), [validation order](work_completed/TOOL-239-tagger-asset-validation.md) and [diagnostics](work_completed/TOOL-240-compact-klib-warnings.md).

- **2026-12-21** — [TOOL-231](work_completed/TOOL-231-fingerprint-composite-guide.md), Fingerprint 5.20.0 at 1.2.3, default targets. With only main selected, compareRelease matched after editing the extra POM. The :lib:publish dry run named the missing coordinate and file even though the other three files were covered.

- **2026-12-21** — [TOOL-233](work_completed/TOOL-233-fingerprint-maven-convention.md), local composite at version 3, default targets. Checking project-fingerprints.tsv membership alongside the selected Maven row exposed [TOOL-234](work_completed/TOOL-234-fingerprint-early-aggregate.md). Comparing project reports for equality alone missed the absent included build in both runs.

- **2026-12-21** — [TOOL-232](selective-publication-ideas.md#january-maven-default), Java 1.2.3 default targets, local 9.232.0. With the simulated plugin version input changed to 10.0.0, `compareRelease --reports=all --export-match` isolated the version change in the log while both inventories reported unchanged. This separated upgrade churn from the cost of changing Maven scope.

- **2026-12-21** — [TOOL-229](selective-publication-ideas.md#reproduction-and-results), local 9.229.0, Java 1.2.3 default targets. After a POM edit, audit verified all three files and `compareRelease --reports=all` matched with the aggregate provider absent in both runs. Checking the producer wiring explained why even a freshly generated Maven TSV gave no protection.

- **2026-12-21** — [TOOL-228](selective-publication-ideas.md#tools-adoption-at-tool-228), Tools 9.9.6, default targets. Against a saved aggregate, changing only the BOM POM description via a temporary init script let `:compareRelease --reports=all --export-match` identify the changed POM in the same launch as the digest difference. The log and project rows alone showed no change.

- **2026-12-21** — [TOOL-226](selective-publication-ideas.md#partial-replacement), Java sample 1.2.4, default targets, local plugin 9.221.0. With the released digest and an older inventory, `compareRelease --reports=all --export-match` reported a difference while every report said unchanged. Comparing the two candidate inventories directly located the changed POM.

- **2026-12-21** — [TOOL-225](selective-publication-ideas.md#release-cycle-review), Tools `ad93324c`. At Tagger’s calculated 5.19.0 with default targets, `compareRelease --directory="$PWD/build/candidate" --reports=all --export-match` read the saved handoff directly and exported true. No file remapping was needed. I still had to inspect the TSV headers separately to verify the saved version and target.

- **2026-12-21** — [TOOL-224](selective-publication-ideas.md#portable-comparison-results) at `ad93324c`, local 1.2.3 default targets. With only a saved digest, `compareRelease` identified a valid difference despite a missing log. All three outcomes exited zero, so the pipeline still needed a separate signal.

- **2026-12-21** — [TOOL-223](selective-publication-ideas.md#single-task-rehearsal) in the Tools 6.19.14 rehearsal at default targets. With the project baseline missing, one `compareRelease` request still staged the Maven inventory for preview. A successful preview comparison established readability. The workflow still needed its own versions retry.

- **2026-12-21** — [TOOL-221](work_completed/TOOL-221-fingerprint-release-consumer-trial.md) at `2294b47d`. The sample POM description edit still matched with aggregate defaults. After wiring the Maven provider, the joint comparison reported an unchanged project and exactly one changed POM. The [three-file audit and reproduction](selective-publication-ideas.md#start-with-a-saved-digest) distinguish missing coverage from a comparator failure.

- **2026-12-21** — Reviewing Jsmints at `afb9729d`, searching the existing `build/aggregate-fingerprint-manifest.log` for `wdiorunner` and `executable` showed the JS KLIB and metadata JAR only. Reading the runner build and WDIO plugin identified the extra classifier the consumer extracts. The saved log's revision and version are unknown. [TOOL-212](work_completed/TOOL-212-jsmints-wdio-executable.md) checks the publication inventory separately.

- **2026-12-21** — In the [TOOL-188](work_completed/TOOL-188-named-fingerprint-inputs.md) 9.9.6 linuxX64 rehearsal, changing the Java runtime input changed all three command hashes. Digger’s direct manifest diff showed just the Java value changing from `22+36-FR` to `changed`. The staged manifest required opening the generated properties file to identify the setting.

- **2026-12-20** — For [TOOL-187](work_completed/TOOL-187-reuse-fingerprint-for-cli-inputs.md), the default project report put Digger’s native Launcher.kt under `@build`. Registering one FingerprintTask per consumer in a separate two-consumer build kept the same fallback but identified the consumer in the build column. Its manifests isolated private.txt to east and shared.jar to east and west. This avoided a new plugin API.

- **2026-12-20** — For [TOOL-180](work_completed/TOOL-180-defer-release-fingerprint-reports.md), replaying the 5.15.1 default-target comparisons with a missing project TSV still identified both changed POMs in the Maven report. The separate CLI help edit left all 50 coordinates unchanged. The project report pinpointed the source file and changed artifacts without reading the entire manifest diff.

- **2026-12-19** — During [TOOL-146](work_completed/TOOL-146-release-fingerprint-assets.md), `./gradlew :tools:generatePublicationFingerprints -Pversion=5.11.1` on cd87babf covered 32 of the 50 project/publication pairs in the default-target `:tools:release --dry-run` Sonatype graph. The inventory inherited the aggregate project selection. Adding the remaining indexes in Tools covered all 50 without changing aggregate inputs. The build now names a plugin variant directly. See [TOOL-149](work_completed/TOOL-149-publication-project-selection.md).

- **2026-12-19** — For TOOL-149, holding the 5.11.1 plugin constant while switching Tools wiring yielded identical inventories. The original comparison against b11238db also picked up the plugin’s own two changed JARs and module metadata.

### What a routine comparison can miss

**2026-12-21** — [TOOL-220](work_completed/TOOL-220-fingerprint-pipeline-coverage.md) at `b57671b7`. A matching digest can hide an enabled publication. Even reading both Maven inventories would have missed two gaps below. Conversely, exactly the same removal report described an accidental omission and a deliberate retirement. Only the release graph distinguished them.

#### Before the version decision

The [Tools workflow](../.github/workflows/main.yml) stages the previous digest and runs `compareAggregateFingerprints` at that version. The [root build](../build.gradle.kts) supplies the tools included build's Maven inventory alongside production inputs from three builds. Successful comparison appends `FINGERPRINT_MATCHES_PREVIOUS=true`. That skips both TSV downloads, their Gradle comparisons and the manifest diff. Tagger receives `-PtaggerForceSnapshot=true`, so the snapshot path remains available and stable distribution is skipped.

With a previous assets directory and the default false flag, even a failed digest download leaves those diagnostics eligible before version calculation. Without a resolved previous version there's no directory and no comparison. A tagless first release is recorded separately. This is a workflow trace. The following runs exercise the plugin's [compareRelease](../tools/fingerprint-plugin/README.md#compare-a-release) separately.

#### Composite replay

Build `:tools:fingerprint-plugin:jar -Pversion=9.220.0` and use the [sample's local resolution and Maven wiring](selective-publication-ideas.md#start-with-a-saved-digest). In root `sample`, include build `lib` in settings and Fingerprint. Apply Fingerprint at both roots. In lib, set both project selections to api and b. Give each a Java publication named main, group example, description one and repository trial. Attach a text file with classifier note to api and put the sample resource in api. Leave a third project new outside both selections. Have `:lib:publish` depend on all subproject publish tasks.

At `-Pversion=1.2.3`, default targets, save the root digest, log and both TSVs from `:aggregateFingerprints`. Change one thing at a time. Run `:compareRelease --directory=/absolute/saved --reports=all` and check the [audit](../tools/fingerprint-plugin/README.md#audit-maven-publication-coverage) against `:lib:publish` and trial at the same settings. For the persistent exclusion use a second baseline already excluding b from publicationProjects.

| Change | Release fingerprint and printed explanation | Dry-run coverage |
| --- | --- | --- |
| None | match | Verified 2 publications, 7 files |
| api resource one → two | difference, log removed and added source and JAR, api directly-changed on both, Maven changed jar and module | Verified 2/7 |
| Only b POM description one → two | difference, b changed pom | Verified 2/7 |
| Rename both publications main → moved at fixed coordinates | match | Verified 2/7 |
| api classifier note → doc, same bytes | difference, api added txt:doc and removed txt:note | Verified 2/7 |
| Drop b from publicationProjects | difference, b removed with jar, module and pom | Missing all three b files |
| Same drop and disable b repository publish tasks | Same difference and removals | Verified 1/4 |
| Edit only b description with b already excluded from Maven selection | match, separate POM generation confirmed two | Missing all three b files |
| Enable Java publication in new | match | Missing jar, module and pom for new |

Every match printed only `Release fingerprint match`. Every difference except the resource edit printed `Log entries unchanged` and unchanged projects alongside the Maven findings. An empty baseline directory produced `Release fingerprint unavailable`, `aggregate-fingerprint.txt requires two distinct, readable SHA-256 files` and separate Log, Project and Publication comparison unavailable messages naming each file and `missing baseline`. This says nothing about current coverage.

With `--github --reports=all` instead of directory mode, a simulated gh logged each requested asset and copied it from saved files. The rename and new publication each requested only aggregate-fingerprint.txt. Dropping b requested the digest, log, project TSV and publication TSV in order. The [comparison](../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/ReleaseComparison.kt) returns immediately on equality.

#### What extra feedback would buy

- **Current files alone.** Generation already has selected owners, coordinates, roles, sizes and hashes. It can reject malformed or ambiguous input. A complete header or a count of seven cannot establish the expected set. With just the previous digest, a difference gives no location. Neither a missing b today nor an absent new identifies an omission without another source of expectations.
- **Use reports already fetched on difference.** Added or removed roles and coordinates can prompt an audit without another Gradle invocation. Alerting on any difference would include routine resource and POM edits. Even limiting alerts to structural changes includes valid classifier changes and retirements. A missing or incompatible previous TSV removes this signal.
- **Read a previous Maven TSV even on equality.** One extra asset on a successful download and a direct comparison of owner fields would expose main → moved in all seven rows. No new Gradle generation is needed. Running the existing Maven comparison separately cost another invocation and printed both coordinates unchanged. Its [comparison and digest](../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/ComparePublicationFingerprintsTask.kt) validate owner consistency within each inventory then omit owner from file identity across runs. The rename was harmless here. The TSVs were byte-identical across the excluded POM edit and across enabling new.
- **Keep the audit opt-in or run it before relying on a match.** Opt-in adds no routine work and depends on someone recognizing changes to selection, publish tasks, targets or repository. Independent verification needs no previous assets. It requires the current selected inventory and audit script (preparePublicationAudit can share generation), then another Gradle configuration with the intended release tasks, repository and configuration cache off for the dry run. It checks scheduled enabled files, leaving execution conditions and actual uploads unverified.

The [Jsmints rehearsal](#jsmints-coverage-audit) shows why the entry point matters. The paused root had no usable graph. Explicit tasks exposed three omissions at 137 files and eleven extras plus ambiguous ownership at 151. Selecting bom verified 140, and the audit isolated a single missing executable classifier even without a prior report. The maintainer's choice is how often to pay for that independent evidence.

### Jsmints coverage audit

**2026-12-21** — [TOOL-219](work_completed/TOOL-219-audit-publication-coverage.md). Repeated the [Jsmints rehearsal](#jsmints-maven-coverage) at `afb9729d` with the packaged Fingerprint JAR (local label 9.219.0), version 1.2.3 and default targets. The [audit commands](../tools/fingerprint-plugin/README.md#audit-maven-publication-coverage) checked both included graphs in one dry run, replacing the separate plugins probe and manual role comparison. Root `publish` alone reported no enabled Sonatype publications during the pause.

- 137 files produced exactly three missing dependency-bom roles (POM, module, javadoc JAR).
- 151 files produced five extra js and six extra kotlinMultiplatform roles and named both bom and kotlinMultiplatform at the shared coordinate.
- Applying Fingerprint to dependency-bom and selecting only bom verified 31 publications and 140 files by identity. Removing just the wdiorunner-js executable row then reported only its missing `jar:executable`. No publication ran.

### Jsmints Maven coverage

**2026-12-21** — [TOOL-211](work_completed/TOOL-211-jsmints-release-coverage.md). At Jsmints `afb9729d`, the 5.11.1 aggregate matched after three edits to released files. Fingerprint from Tools `3b13b178` detected all three with Maven inputs, but project selection alone cannot cover the exact release set. The working subset covers **137 of 140 files**. Adoption and release policy remain with the maintainer.

#### Establish the expected files

Use disposable copies of `git archive afb9729d` from Jsmints. I used its Gradle 9.9.4 wrapper, Corretto 22, default targets and build cache, with `-Pversion=1.2.3 --no-configuration-cache --no-scan` on each Jsmints command. Run `./gradlew publish --dry-run` at the root. Only the root publish task was selected for publication. Before 2027-01-01 UTC, `MavenReleasesPaused` skips both included builds for stable versions. Snapshots bypass the pause but omit the Portal branch.

For the intended stable graph run `./gradlew :libraries:publish :plugins:publish --dry-run` and `./gradlew -p plugins publish --dry-run`. The latter exposes plugin task details separately. Inspect the POM and metadata producers and pass `-I /absolute/path/owners.gradle` with this temporary observer to both runs. Dry-run SKIPPED labels alone don't establish enablement.

```groovy
gradle.taskGraph.whenReady { graph ->
    graph.allTasks.each { t ->
        if (t instanceof org.gradle.api.publish.maven.tasks.PublishToMavenRepository) {
            def p = t.publication
            println([t.path, t.enabled, p.name, p.artifactId, p.artifacts.collect { [it.extension, it.classifier] }])
        }
        if (t.name == 'publishPlugins') println([t.path, t.enabled])
    }
}
```

The enabled Sonatype tasks gave 24 library and seven plugin publications. Match each project, publication and artifact ID to the roles below. Group is `com.zegreatrob.jsmints` except for markers. Every row includes a POM. All except markers also have Gradle module metadata and a javadoc JAR. Counts include these common files.

| Owner and publication | Additional roles | Files |
| --- | --- | ---: |
| Eleven projects, `kotlinMultiplatform`, unsuffixed artifact | JAR, sources JAR, kotlin-tooling-metadata JSON | 66 |
| Nine JS projects, `js`, suffix `-js` | KLIB, sources JAR | 45 |
| Both processors, `jvm`, suffix `-jvm` | JAR, sources JAR | 10 |
| Extra on both wdiorunner publications | executable JAR on each | 2 |
| jsmints-bom and dependency-bom, `bom` | none | 6 |
| plugins project, `pluginMaven`, artifact plugins | JAR, sources JAR | 5 |
| Six `<id>PluginMarkerMaven` owners, group `<id>`, artifact `<id>.gradle.plugin` | POM only | 6 |

The library allowlist contains minjson, minreact, playwright, react-data-loader, react-testing-library, user-event-testing-library, wdio, wdio-testing-library, wdiorunner and minreact-processor. Add wrapper-processor (requested by the wrapper plugin's `addJsmintsDependency`) for eleven, plus both platforms for thirteen. Marker IDs append jspackage, minreact, ncu, playwrighttest, wdiotest or wrapper to `com.zegreatrob.jsmints.plugins.`. Neither plugin-test project (minreact or wrapper) nor browser-testing-fixture had a production project row or Maven file. The enabled stable `publishPlugins` task is separate. No upload, signing, repository sidecars or Portal delivery was verified. [TOOL-212](work_completed/TOOL-212-jsmints-wdio-executable.md) covers executable relocation and consumer checks.

#### Reproduce the selection

Keep one copy unchanged. In Tools run `./gradlew :tools:fingerprint-plugin:jar -Pversion=9.211.0` (local label). In the second copy set only the Fingerprint alias to 9.211.0 in root, libraries and plugins catalogs. In each corresponding settings file add these lines inside `pluginManagement` before existing repositories, substituting the absolute JAR directory.

```kotlin
resolutionStrategy.eachPlugin {
    if (requested.id.id == "com.zegreatrob.tools.fingerprint") useModule("local:fingerprint-plugin:9.211.0")
}
repositories { flatDir { dirs("/absolute/path/to/tools/fingerprint-plugin/build/libs") } }
```

Keep root `includedBuilds` and the plugins default. Append the following to the indicated build scripts for the working subset.

```kotlin
// libraries/build.gradle.kts
fingerprintConfig {
    publicationProjects.set(includedProjects.map { it + setOf("wrapper-processor", "jsmints-bom") })
}

// build.gradle.kts
tasks.aggregateFingerprints {
    publicationManifest.set(tasks.generatePublicationFingerprints.flatMap { it.manifest })
}
```

Adding `"dependency-bom"` to that set yielded 151 files with a `complete` header. All expected roles were present, plus five disabled dependency-bom `js` and six disabled `kotlinMultiplatform` files as defined above. The latter share the `dependency-bom` coordinate with `bom`. Aggregation failed with an ambiguous current coordinate. Comparing the saved TSV to itself reported an ambiguous baseline and `unavailable`. Removing that project gave a valid aggregate with exactly its `bom` POM, module and javadoc JAR missing and no extras. The missing capability is [selecting only bom within that project](work_completed/TOOL-210-select-maven-publications.md).

#### Compare one edit at a time

Run `./gradlew aggregateFingerprints` in each copy. Save each copy's own `build/aggregate-fingerprint.txt` and `aggregate-fingerprint-manifest.log` outside the checkout, plus the candidate's `project-fingerprints.tsv` and `publication-fingerprints.tsv`. Restore source between edits. Run `./gradlew compareAggregateFingerprints -PfingerprintCompareToFile=/absolute/path/to/saved/aggregate-fingerprint.txt` in each. A mismatch prints false and fails the task. Diff the candidate TSVs against their own saved files. For named roles run `./gradlew comparePublicationFingerprints --baseline=/absolute/path/to/saved/publication-fingerprints.tsv --candidate=build/publication-fingerprints.tsv`.

| Isolated change | Changed Maven roles in working subset | 5.11.1 match | Subset match |
| --- | --- | --- | --- |
| Repeat unchanged | none | true | true |
| Append `internal const val PROBE = 211` to WrapperProcessor.kt | wrapper-processor-jvm JAR, sources JAR, module | true | false |
| Add `api("example:probe:1")` to jsmints-bom constraints | jsmints-bom POM and module | true | false |
| Set only the wrapper marker's `pom.url` to `https://example.org/211` in plugins/plugins | wrapper marker POM | true | false |
| Append `private const val PROBE = 211` to minjson's JsonExtTest.kt | none | true | true |
| Add `probe` to wrapper plugin tags | none | true | true |

No candidate project rows changed. The two added projects participate only in Maven selection, and the marker URL and Portal tag left implementation files unchanged. Neither configuration's diagnostic log changed within its series. The old control emitted neither TSV.

On unchanged sources the old digest already mismatched the current plugin without inventory (classpath and KLIB bytes differed, so this does not isolate a plugin algorithm change). Adding the inventory to the current plugin changed the digest again with an identical diagnostic log. The workflow's previous digest and log cannot reconstruct Maven differences. For like-for-like results regenerate the previous revision with matching configuration, version and targets and retain the TSVs. In `.github/workflows/main.yml` a successful comparison sets `taggerForceSnapshot=true` for `calculateVersion`. Both mismatch and task failure send false, so the ambiguous inventory cannot establish a release change. CI builds and saves evidence at the calculated version. No CI or policy change was made.

### Jsmints shared npm versions

**2026-12-21** — [TOOL-213](work_completed/TOOL-213-jsmints-npm-inputs.md). The project report identified both production consumers and ignored a change confined to a test manifest. It named the changed files. To identify the npm key, compare the KLIB's embedded `package.json` or the generated Kotlin source.

| Single edit in `libraries/dependency-bom/package.json` | Project report | Aggregate matches baseline | Changed archive member |
| --- | --- | --- | --- |
| `@testing-library/user-event` from `^14.6.15` to `14.6.15` | `:libraries :user-event-testing-library` directly-changed, artifact only | No | `user-event-testing-library-js-1.2.3.klib` → `package.json` |
| `npm-check-updates` from `23.1.1` to `^23.1.1` | `:plugins :plugins` directly-changed, source and artifact | No | `plugins-1.2.3.jar` → `com/zegreatrob/jsmints/plugins/PluginVersions.class` |
| `jszip` from `^3.10.2` to `3.10.2` | All 14 projects unchanged | Yes | None |

**Reproduce** — Use one disposable Jsmints `git archive afb9729d` tree at a fixed path to avoid [runner relocation noise](#reproduce-the-runner-comparison). Its pinned Fingerprint 5.11.1 produced no project TSV. Follow only the [local JAR substitution](#reproduce-the-selection) with Tools `d17f764c` and label `9.213.0` in root, libraries and plugins. Keep the existing production selection and default targets. Use the root Gradle 9.9.4 wrapper with Corretto 22 and append `-Pversion=1.2.3 --no-build-cache --no-configuration-cache --no-scan` throughout.

1. Run `./gradlew aggregateFingerprints`. Save `build/project-fingerprints.tsv` and `build/aggregate-fingerprint.txt` outside the tree, along with the two archives above and the generated source below. Record SHA-256 for `libraries/*/build/libs/*` and `plugins/plugins/build/libs/*` (22 files here).
2. Run `./gradlew aggregateFingerprints compareProjectFingerprints --baseline=/absolute/path/to/saved/project-fingerprints.tsv` unchanged, then after each isolated edit. Compare the aggregate text files with `cmp`, diff the TSVs and compare archive hashes. Repeat each edit in place after `./gradlew -p libraries clean` and `./gradlew -p plugins clean`. Restore the catalog and rerun before the next edit.
3. Incremental and clean results agreed byte for byte on the TSV, aggregate and archives. Every restoration recovered the baseline. No classpath row changed. These tasks required no lock update and `libraries/kotlin-js-store/yarn.lock` stayed byte-identical. This exercises declared ranges and local outputs only. It does not verify installation, resolution changes or publication.

**Trace the consumer**

- In the JS convention, `js.gradle.kts` points `jsconstraint` at the catalog. `NpmDependencies.kt` looks up each requested name with `versionFor`. The user-event library requests its dependency in `jsMain`. On the incremental edit, compilation was up to date while `jsPublicPackageJson` and `jsJar` ran. Compare `unzip -p "$klib" package.json` before and after. Only the range changed. A recursive diff of the extracted archives found no other changed member.
- In `plugins/plugins/build.gradle.kts`, `copyTemplates` reads the whole catalog but substitutes selected tokens. Only `ncuVersion` changed in `plugins/plugins/build/generated-sources/templates/kotlin/main/PluginVersions.kt`. Diffing extracted JARs isolated the class above. `javap -c -p` showed the new string assigned to that field and `bomVersion` fixed at `1.2.3`. The shipped `ncu.gradle.kts` logic uses it as a fallback when the consuming package omits the dependency.
- Playwright requests `jszip` in `jsPlaywrightTest`. Separately run `./gradlew :libraries:playwright:jsPlaywrightTestPackageJson` before and after the edit. Only that range changed in `libraries/build/js/packages/jsmints-playwright-playwrightTest/package.json`. The main KLIB manifest lists only `playwright` as a dependency. The lock also records WebdriverIO's independent request for `jszip@^3.10.1`. Editing the catalog leaves that request intact. Even though `copyTemplates` reran, its output was identical.

For these cases the existing report plus a file diff suffices. Hashing the entire catalog would also flag the test edit. No missed production artifact surfaced here. Input policy remains with the maintainer.

### Jsmints WDIO executable

**2026-12-21** — [TOOL-212](work_completed/TOOL-212-jsmints-wdio-executable.md). Both Maven executable JARs were byte-identical across clean checkouts. The aggregate still differed. The publication report isolated that difference to the JS KLIB and its module metadata. Only the aggregate with Maven inputs detected a subsequent edit to the packaged runner.

#### Reproduce the runner comparison

Use two fresh Jsmints `git archive afb9729d` trees at different absolute paths (here `/private/tmp/t212.lncw/a` and `/private/tmp/t212.lncw/second`). Follow [the local plugin setup](#reproduce-the-selection) with Tools `31eba443` and label `9.212.0`, changing only the libraries catalog and settings. Run from `libraries/` with its Gradle 9.9.1 wrapper, Corretto 22.0.0.36.2, default targets and `-Pversion=1.2.3 --no-build-cache --no-configuration-cache --no-scan` throughout. Append to `libraries/build.gradle.kts` in both copies.

```kotlin
fingerprintConfig {
    includedProjects.set(setOf("wdiorunner"))
    publicationProjects.set(setOf("wdiorunner"))
}
if (!providers.gradleProperty("plain").isPresent) {
    tasks.aggregateFingerprints {
        publicationManifest.set(tasks.generatePublicationFingerprints.flatMap { it.manifest })
    }
}
```

Run `./gradlew generatePublicationFingerprints aggregateFingerprints`. Save both `build/*-fingerprints.tsv` files, `build/aggregate-fingerprint.txt` and `wdiorunner/build/publication-executable/` outside each tree. In the first copy run `./gradlew aggregateFingerprints -Pplain` and save that digest separately. Use [the comparison commands](#compare-one-edit-at-a-time) against the first copy's matching baseline for each mode.

- **Graph** — Both clean runs executed `compileKotlinJs`, `compileProductionExecutableKotlinJs`, `jsProductionExecutableCompileSync`, `jsExecutableJar` and `kotlinMultiplatformExecutableJar`. The two publication JARs joined the descriptor and other artifact outputs at `indexPublicationFiles` → `generatePublicationFingerprints` → `aggregateFingerprints`. The standalone `executableJar` never ran. The project path via `indexFingerprintInputs` → `generateFingerprint` listed only the KLIB and metadata JAR as artifacts.
- **Consumer** — In `plugins/plugins/src/main/kotlin/com/zegreatrob/jsmints/plugins/wdiotest.gradle.kts`, the external dependency requests non-transitive `com.zegreatrob.jsmints:wdiorunner` with classifier `executable`. `installRunner` unpacks it into `runner/`. Check `jsmints-wdiorunner.js` at archive root with `unzip -p`. This checks the delivered entry locally. No Maven upload, external resolution or browser run was exercised.
- **Relocation** — Of 13 files, only `wdiorunner-js` changed (`klib` and `module`). The KLIB was the only project row difference. Its only changed members were `default/ir/strings.knt` with absolute paths to Dsl.kt, Launcher.kt, Main.kt and Process.kt under each checkout and `default/manifest` with different serialized IR and KLIB fingerprints. The JS module repeated the changed KLIB size (10303 → 10307) and checksums. The opted-in comparison returned false. [TOOL-214](work_completed/TOOL-214-jsmints-runner-klib.md) follows up at the producer.

#### Isolate the executable edit

Append this to the first copy's `libraries/wdiorunner/build.gradle.kts`. Include `:wdiorunner:jsExecutableJar --rerun :wdiorunner:kotlinMultiplatformExecutableJar --rerun` before the comparison tasks. The filter alone left both tasks up to date and the actual bytes unchanged.

```kotlin
tasks.withType<Jar>().matching { it.name.endsWith("ExecutableJar") }.configureEach {
    filesMatching("jsmints-wdiorunner.js") {
        filter { line: String -> line.replace("//region block: imports", "//region block: imports TOOL-212") }
    }
}
```

For each row below, both `js` (wdiorunner-js) and `kotlinMultiplatform` (wdiorunner) matched the inventory by size and SHA-256 at `wdiorunner/build/publication-executable/<publication>/wdiorunner-1.2.3-executable.jar`. Compare raw files before inspecting ZIP entries.

| Build | JAR bytes | JAR SHA-256 | Runner JS bytes | Runner JS SHA-256 |
| --- | ---: | --- | ---: | --- |
| Both clean trees | 95959 | `741a2adb1e744927703afb61cadc9a57c00396894b1dc5c8436217ab6bdd64d2` | 2852 | `d2c67a048b780fdd50c7ada322d2a49a8e654108410d716cf3f9ddd6d00e6669` |
| Edited | 95969 | `5f086aa4939a08e5c6757a20c94b30d0b971906c3e70db9733a9c80e4dc6df8f` | 2861 | `8514548d37e09a9fc47bc8b399e4dd9c89154a4d864c8ec6df790da3d114b978` |

Only the runner comment changed among 28 entries, including source maps. Both coordinates reported only `changed jar:executable`. Neither module descriptor changed. The KLIB and entire project TSV stayed identical. `compareAggregateFingerprints` failed with `FINGERPRINT_MATCH=false` with inventory and succeeded with `true` under `-Pplain`. This establishes byte sensitivity even for a comment. Release policy remains open.

#### Make the runner KLIB relocatable

**2026-12-21** — [TOOL-214](work_completed/TOOL-214-jsmints-runner-klib.md). At Jsmints `afb9729d`, the JS convention in `convention-plugins/src/main/kotlin/com/zegreatrob/jsmints/plugins/js.gradle.kts` sets no KLIB path base. Repeat [the runner comparison](#reproduce-the-runner-comparison) in two fresh trees without the JAR filter or `-Pplain`. Before building, append this to each `libraries/wdiorunner/build.gradle.kts` to apply [the CLI approach](work_completed/TOOL-172-reproducible-cli-klibs.md) to just the main JS compilation.

```kotlin
val klibBase = layout.projectDirectory.asFile
kotlin.js().compilations.getByName("main").compileTaskProvider.configure {
    compilerOptions.freeCompilerArgs.add("-Xklib-relative-path-base=$klibBase")
}
```

In `/private/tmp/tool214.kZJi41/{a,longer}`, both builds executed compilation and linking. From each `libraries/`, inspect `unzip -p wdiorunner/build/libs/*.klib default/ir/strings.knt | LC_ALL=C grep -aoE 'src/jsMain/kotlin/[A-Za-z]+[.]kt'` and search all decompressed members for the checkout root. All four source paths now start at `src/jsMain/kotlin/`. Neither root remained. Compare raw files with `cmp` and run `compareAggregateFingerprints` in the second tree once the first digest exists. SHA-256 prefixes below.

- **Relocation** — Identical KLIBs (`dedd819d7b97`), project and publication TSVs (all 13 Maven files), and both executable JARs (`73afc73ea438`). Both extracted runner entries matched the original JS (`d2c67a048b78`). The opted-in aggregate matched at `1caeafc07d35`.
- **Source edit** — In the second tree change `"Error"` to `"Error TOOL-214"` in `wdiorunner/src/jsMain/kotlin/Main.kt` and repeat the comparison. Both extracted JS entries contained the new message (`a437bc19d616`). Only Main.kt and the KLIB (`29616931cc1a`) changed in the project TSV. Maven changes covered both executable JARs (`bc3f4671fe11`) plus the JS sources JAR, KLIB and module. The aggregate failed at `f09054de5520`. Restoring Main.kt restored both TSVs and a match.

**Adoption tradeoff** — Against the unmodified TOOL-212 control, expect a new baseline for the JS KLIB, JS module and both executable JARs. Only `jsmints-wdiorunner.js.map` changed inside the JARs. Dsl.kt, Launcher.kt and Main.kt lost the `../../../../../../` prefix. From `wdiorunner/build/compileSync/js/main/productionExecutable/kotlin/` the old Main.kt path reached the source and the new one did not. The map embeds no source text. Debugger lookup remains unverified. Jsmints owns adoption. This checks one runner on one host with unchanged Fingerprint hashing.

#### Debug Kotlin across checkouts

**2026-12-21** — [TOOL-216](work_completed/TOOL-216-kotlin-js-source-traceability.md). Both producers can keep reproducible bytes and let a local Node debugger read the original Kotlin from the checkout. The relative KLIB option alone preserves line numbers but breaks file lookup. Rebase the affected map entries from each producer directory to the final map directory to recover local lookup. This experiment leaves adoption to each project.

**Reproduce** — Use fresh `git archive` trees of Tools `ec9c454c` and Jsmints `afb9729d`. Kotlin 2.5.0, Corretto 22+36, macOS arm64, default targets, production CommonJS. Append `-Pversion=1.2.3 --no-build-cache --no-configuration-cache --no-scan -q --console=plain` to each build.

- Tools root (Gradle 9.9.4) — `./gradlew :command-line-tools:work-cards-cli:jsCliTar :command-line-tools:work-cards-cli:jsJar :tools:work-cards-core:jsJar`. For the off control remove the base declaration and argument addition in `tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/KlibPaths.kt`. Restore both for on.
- Jsmints `libraries/` (9.9.1) — `./gradlew :wdiorunner:jsJar :wdiorunner:jsExecutableJar :wdiorunner:kotlinMultiplatformExecutableJar`. Start unmodified. For on append only [the main compilation block](#make-the-runner-klib-relocatable). No Fingerprint substitution needed.
- Switch off → on in place. Also build on in two fresh roots of different lengths per project. Save the outputs before repeating with the map change below. Compare raw files by byte equality, including compressed archives. Check decompressed entries and loose JS/maps for each absolute root. Fingerprint summaries alone cannot verify source resolution.

**Debugger procedure** — Set K to the executable module's `build/compileSync/js/main/productionExecutable/kotlin` directory. Run `node --enable-source-maps "$K/command-line-tools-work-cards-cli.js" next --prefix TOOL --workspace "$TOOLS"` and `node --enable-source-maps "$K/jsmints-wdiorunner.js"` with a Node 26.15.1 Inspector client preloaded via `--require`. The CLI returned TOOL-217. The runner reached main before its dynamic import failed because @wdio/cli was absent. No browser session was needed or exercised.

Use `inspector.Session` with Debugger enabled. Set `Debugger.setBreakpointByUrl` on each generated file URL at the line below minus one, column zero. At pause, use the top frame's script URL and zero-based location with `module.findSourceMap(file).findEntry(lineNumber, columnNumber)`. Open the returned originalSource file URL directly and compare the entire file to the expected checkout source. Inspect sourcesContent separately. Evaluate `Error.stackTraceLimit=100,new Error().stack` on that frame and resume. No path overrides. This exercises generated breakpoints and mapped frames, not IDE breakpoint binding from a Kotlin editor.

| Generated pause (one-based) | Stack frame and checkout line with maps | Statement |
| --- | --- | --- |
| command-line-tools-work-cards-cli.js 912:12 | NextWorkCard.run, work-cards-cli …/workcards/cli/NextWorkCard.kt:27:13 | echo the suggested ID |
| tools-work-cards-core.js 2358:16 | suggestNextWorkCardId, work-cards-core …/workcards/NextWorkCard.kt:6:19 | collect card numbers |
| jsmints-wdiorunner.js 37:18 | main, wdiorunner src/jsMain/kotlin/Main.kt:5:18 | read wdioConfig() |

The core stack also showed its CLI caller at 27:101. The two NextWorkCard.kt files stayed distinct in separate JS modules with different package paths. Identical relative paths in one combined map remain untested. Avoid core JS line 2353 for this check. It maps to inlined Preconditions.kt:36.

**Where lookup fails** — Off, all three local file reads matched. On, `default/ir/strings.knt` first lost the absolute producer prefixes. The linker kept `src/commonMain/…` or `src/jsMain/…` in the map. Node resolved those under K, where none existed. Every pause and stack line above survived, with no embedded text for these sources. Only four Tools maps changed (CLI, core, cli-tools and git-adapter) and one runner map. All JS stayed identical.

**Local remedy** — In the disposable executable build scripts append a `doLast` to `compileProductionExecutableKotlinJs` before packaging. For the three maps named by the table (JS filename plus `.map`), replace each quoted path starting with `src/commonMain/` or `src/jsMain/` with the same path prefixed by `owner.relativeTo(map.parentFile).invariantSeparatorsPath + "/"`. Use the executable project directory for CLI and runner, and Tools `tools/work-cards-core` for core. Leave dependencies and other paths alone. This narrow probe restored the three control maps byte for byte. All three reads matched the checkout in both roots, with the same stops and frames. No source text added or consumer setup needed at K. Moving the output breaks this assumption.

**Relocation** — Both on and rebased passed byte comparison across roots for all 17 Tools JS/map pairs, 13 runner pairs and the files below. No root found. Off, all three KLIBs contained their root. SHA-256 prefixes identify the compared files.

| Raw file | Off | On | On with rebased maps |
| --- | --- | --- | --- |
| CLI JS KLIB | 318dd7c93b44 | 983984fbc07b | 983984fbc07b |
| Core JS KLIB | eb61e2a18e95 | ffdc706bfd42 | ffdc706bfd42 |
| Runner JS KLIB | 8598fa09cd8b | dedd819d7b97 | dedd819d7b97 |
| work-cards-js.tgz | 841d82e66e37 | 841d82e66e37 | 841d82e66e37 |
| Runner executable JAR, both publications | 741a2adb1e74 | 73afc73ea438 | 741a2adb1e74 |

**Package limits** — Extract outside the project and repeat via `package/kotlin/bin/work-cards` or the root runner JS. Packaged JS matched K. The 415,784-byte tarball always omitted maps, so both pauses and stack frames stayed in JS. Both JARs shipped all 13 maps matching K. The runner still mapped to Main.kt:5, but even off, six parent traversals from the extraction directory missed the checkout. On, lookup failed under the extraction directory instead. Rebasing restored the original failure and JAR size (95,952 → 95,959 bytes). Standalone consumers still need matching sources and path mapping, plus maps for the CLI.

#### Compiler settings for local Tools maps

**2026-12-21** — [TOOL-217](work_completed/TOOL-217-kotlin-js-compiler-source-maps.md). Yes for both local Kotlin reads and reproducible bytes. The successful configuration also changed unrelated dependency mappings, so it misses [TOOL-218’s preservation requirement](work_completed/TOOL-218-restore-local-kotlin-js-debugging.md).

**Reproduce** — Repeat the [Tools build and Inspector procedure above](#debug-kotlin-across-checkouts) at `87011536` in fresh archive roots of different lengths. Same Gradle 9.9.4 tasks and flags, Kotlin 2.5.0, Corretto 22+36, macOS arm64, Node 26.15.1, default targets and production CommonJS. K is `command-line-tools/work-cards-cli/build/compileSync/js/main/productionExecutable/kotlin`. Save an unmodified control. For both candidate trees make only these changes before building.

1. In [KlibPaths.kt](../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/KlibPaths.kt) set `val base = rootDir.parentFile`. Both included builds now pass the checkout to `-Xklib-relative-path-base`. In the CLI and core KLIBs, `default/ir/strings.knt` retains `command-line-tools/work-cards-cli/src/…` and `tools/work-cards-core/src/…` respectively.
2. Append this to [work-cards-cli/build.gradle.kts](../command-line-tools/work-cards-cli/build.gradle.kts). The linker keeps those paths in each map’s `sources` and sets `sourceRoot` to the eight parent steps from K to the checkout. Moving the output would require revisiting the prefix.

```kotlin
tasks.named<org.jetbrains.kotlin.gradle.tasks.Kotlin2JsCompile>("compileProductionExecutableKotlinJs") {
    compilerOptions.sourceMapPrefix.set("../../../../../../../../")
}
```

**Isolation probes** — Apply each separately to the control.

| Change | First limitation |
| --- | --- |
| None | Both KLIBs and maps start the target paths at `src/commonMain/`. Node looks under K and misses both files. |
| Checkout base only | Node looks for both producer directories under K. |
| Prefix only, six parent steps to the CLI project | CLI read matches. The separate core map also points into the CLI project and misses. |
| Link task `compilerOptions.freeCompilerArgs.add("-source-map-base-dirs=$rootDir:$projectDir")` | The command-line-tools and CLI directories leave both target entries at `src/commonMain/…`. |
| Link task `compilerOptions.sourceMapEmbedSources.set(org.jetbrains.kotlin.gradle.dsl.JsSourceMapEmbedMode.SOURCE_MAP_SOURCE_CONTENT_ALWAYS)` | Same paths, neither file readable and no nonempty embedded text across the maps. |
| K as KLIB base (`rootDir.parentFile.resolve` with K’s checkout-relative path) | Both reads work but both KLIBs retain absolute checkout paths in IR. |

**Combined result** — In both candidate roots `next` returned TOOL-219. Generated stops at CLI 912:12 and core 2358:16 mapped to their respective NextWorkCard.kt files at 27:13 and 6:19. The core stack included the CLI caller at 27:101. Both resolved file URLs yielded full checkout contents with no overrides. All 40 producer-prefixed entries across CLI, core, cli-tools and git-adapter resolved to files. No nonempty source text appeared in any map.

Raw bytes matched across roots for both KLIBs, all 17 JS/map pairs and the tarball. Neither loose files nor decompressed entries contained the checkout root. Against the control, CLI KLIB grew 61,713 → 61,738 bytes (SHA-256 prefix `66270464d431`), core 111,174 → 111,195 (`36278255be8d`). JS and the 415,784-byte tarball (`841d82e66e37`, no maps) stayed identical.

All 17 maps changed (1,316,371 → 1,291,220 bytes total). In `mordant-mordant.js.map`, a runner path ending in `internal/JsCompat.kt` and a bare `JsCompat.kt` became one bare entry. Source count fell from 70 to 69 and mappings changed. TOOL-216’s selective rebasing preserved unrelated entries and the original relative KLIBs. These probes establish the tradeoff for this linker configuration only. Adoption remains with Tools maintainers.

## Explaining differences across checkouts

- **2026-12-19** — For [TOOL-153](work_completed/TOOL-153-reproducible-publication-files.md), comparing fresh 5.11.1 default-target builds with the build cache disabled confirmed all 50 coordinates unchanged after the producer fixes. The same baseline isolated the Work Cards edit to three core coordinates. Inspecting decompressed KLIB entries separately established that the checkout paths were gone.

- **2026-12-19** — With the [TOOL-146 wiring](work_completed/TOOL-146-release-fingerprint-assets.md) at 5.11.1 and default targets, `comparePublicationFingerprints --baseline=/tmp/146release.tsv` narrowed an unexpected difference to nine Javadoc JARs. Inspecting archive entries revealed empty source directories absent from the clone. Matching the directory layout gave 50 unchanged publications. Shortening the invalid-prefix message in Work Cards core then changed only its three publications. The report identified the file roles, while archive inspection explained the initial difference. [TOOL-150](work_completed/TOOL-150-current-publication-candidate.md) covers making the baseline-only command available outside this build.

- **2026-12-19** — For TOOL-150, repeating the root comparison against `/tmp/146release.tsv` at 5.11.1 with default targets isolated the Fingerprint binary, sources and module metadata. Comparing the first eight manifest columns separately confirmed the same owners and roles across all 228 files. The comparison itself ignores owner changes.

- **2026-12-20** — [TOOL-160](work_completed/TOOL-160-assess-fingerprint.md), default targets at 5.11.1. Comparing cd87babf to a4e7d9e7 reported `changed classpath main` for Work Cards CLI. Its local index had three JS directories named main. In an isolated a4e7d9e7 copy, changing only Fingerprint’s POM description left aggregate and project evidence identical. Comparing the saved publication inventory isolated two POMs among 228 files. [TOOL-171](work_completed/TOOL-171-fingerprint-maven-publications.md) fixed the false aggregate match.

- **2026-12-20** — Rechecking TOOL-160 at a4e7d9e7, 5.11.1, default targets and no build cache, identical Maven inventories across two fresh source trees ruled out the Tools publications. Diffing project manifests narrowed the aggregate mismatch to three CLI JS KLIBs. Inspecting their IR strings exposed checkout paths. See [TOOL-172](work_completed/TOOL-172-reproducible-cli-klibs.md).

- **2026-12-20** — For [TOOL-171](work_completed/TOOL-171-fingerprint-maven-publications.md), the three CI comparisons at 5.11.1 distinguished two causes of aggregate mismatch. Only the publication report named the two changed POMs after editing Fingerprint’s description. Only the project report located the Work Cards CLI help edit. Restoring the POM matched even with the prior inventory withheld.

**2026-12-21** — [TOOL-235](work_completed/TOOL-235-fingerprint-retained-copy.md). On 5.20.0, `compareRelease --directory=… --reports=all --export-match` against restored B isolated A's POM edit in one invocation. A separate byte comparison caught a stale public Maven TSV even after the digest was replaced. The [rehearsal](selective-publication-ideas.md#retained-copy-on-5200) keeps those checks separate.

## Moving a source between roots

2026-12-21 — [TOOL-193](work_completed/TOOL-193-fingerprint-source-roots.md), Gradle 9.9.4 at `124f228f`. **A standalone FingerprintTask can return the previous path and digest after a move.** Both file trees present `config.txt` to Gradle's relative snapshot. [FingerprintTask](../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/FingerprintTask.kt) hashes the longer path from `baseDir`. A clean build can restore the same stale result.

The [CLI](../command-line-tools/build.gradle.kts) adds sorted repository-relative paths. The `paths` control below isolates that declaration. By inspection, [FingerprintPlugin](../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/FingerprintPlugin.kt) also distinguishes moves for sources it indexes. Local and selected subproject ownership entries contain absolute file URIs, so relocation can change the task key even when the digest stays equal. Check separately for sources added directly to the task outside those indexes.

### Reproduce the comparison

Build with `./gradlew :tools:fingerprint-plugin:jar -Pversion=9.9.6`. Copy `tools/fingerprint-plugin/build/libs/fingerprint-plugin-9.9.6.jar` to `plugin.jar` in an empty scratch directory. Create sibling consumers `one` and `two`, each with empty directories `a` and `b`, then put a single byte `x` (no newline) in each `a/config.txt`. Give both consumers these files.

`settings.gradle.kts`

```kotlin
rootProject.name = "probe"
buildCache { local { directory = file("../cache") } }
```

`build.gradle.kts`

```kotlin
import com.zegreatrob.tools.fingerprint.FingerprintTask
buildscript { dependencies { classpath(files("../plugin.jar")) } }
plugins { base }
val repo = projectDir
for (id in listOf("plain", "paths")) {
    tasks.register<FingerprintTask>(id) {
        baseDir.set(layout.projectDirectory)
        buildName.set("probe")
        pluginVersion.set("9.9.6")
        namedValues.put("mode", "fixed")
        namedClasspath("libs", files())
        sources.from(fileTree("a"), fileTree("b"))
        if (id == "paths") inputs.property("sourcePaths", sources.elements.map { files ->
            files.map { it.asFile.relativeTo(repo).path }.sorted()
        })
        outputFile.set(layout.buildDirectory.file("$id/hash"))
        manifestFile.set(layout.buildDirectory.file("$id/manifest"))
        projectManifest.set(layout.buildDirectory.file("$id/projects"))
    }
}
```

Use the repository wrapper with `-p /path/to/one` or `-p /path/to/two`. After **each** run, compare `hash`, the manifest source row and the projects TSV source path under both `build/plain` and `build/paths`. The letters below identify all three outputs.

- A = `a/config.txt`, digest `b1de7a4a297a553f1066b497397fa2f20b9c07a1929e3ffbd07f05117270b26f`
- B = `b/config.txt`, digest `31b65283e21720214ca9dfeda777fbbaace847782d01a2fde7d123f845f9b858`

| Consumer and action | Wrapper arguments after project selection | plain | paths |
| --- | --- | --- | --- |
| one, seed then repeat | `plain paths --build-cache` twice | executed A, UP-TO-DATE A | executed A, UP-TO-DATE A |
| one, restore | `clean plain paths --build-cache` | FROM-CACHE A | FROM-CACHE A |
| two, relocated | `plain paths --build-cache` | FROM-CACHE A | FROM-CACHE A |
| each after its restore | `plain paths --rerun-tasks --no-build-cache` | executed A | executed A |
| one, move file to b | `plain paths --build-cache` | **UP-TO-DATE A** | executed B |
| each, move in two before its restore | `clean plain paths --build-cache` | **FROM-CACHE A** | FROM-CACHE B |
| each after its restore | `plain paths --rerun-tasks --no-build-cache` | executed B | executed B |
| set aside shared cache directory, run one then two with b | `clean plain paths --build-cache` | executed B, FROM-CACHE B | executed B, FROM-CACHE B |

The fresh B seed separates relocation from reuse of A's entry. Both layouts survive relocation when seeded independently. [TOOL-197](work_completed/TOOL-197-fingerprint-source-path-input.md) tracks the cross-root failure.

## Detect checkout paths during generation

**2026-12-21** — [TOOL-215](work_completed/TOOL-215-klib-checkout-path-warning.md). The production detector matched the saved [runner control](#reproduce-the-runner-comparison) and missed the [fixed runner](#make-the-runner-klib-relocatable) as intended, using each libraries root. Their compact IR tables were 2,340 and 2,156 bytes. A producer can now see the member to investigate on the first generation. Saved digests alone still cannot explain the difference.

- **Cost** — On Tools at `-Pversion=1.2.3`, six selected clean KLIBs required 66,117 decompressed bytes plus ZIP metadata. A temporary Gradle init script repeated the `:tools:generateFingerprint` action on the same inputs in one warm daemon. After four warmups, alternate skip/scan/scan/skip for ten cycles by seeding or clearing the service's inspected set before timing. Median action times were 149.00 ms skipped and 142.08 ms scanned (ranges 128–290 and 126–234 ms). The difference is within run variation. Separately timing the six probes after each action gave 0.54 ms median. All action outputs matched byte for byte. These are warm local action timings, excluding producer tasks and Gradle startup.
- **Compatibility** — A temporary single-project Maven fixture selected the same path-bearing KLIB through both routes. With plugin version input fixed, compare the pre-change bootstrap JAR and the changed JAR at the same version against the original baselines. The entire output trees matched, aggregate comparison printed `FINGERPRINT_MATCH=true` and both project and Maven comparisons reported unchanged. The new plugin warned once each for project alone, Maven alone and both together. After seeding with `--rerun-tasks --build-cache`, a second root with identical inputs restored generation, aggregation, the publication index and publication manifest from cache without a warning.

## Release a mixed composite

**2026-12-22** — [TOOL-253](work_completed/TOOL-253-selective-comparison-handoff.md), packaged Fingerprint on the TOOL-249 TestMints export. Planning against an older checkout's 1.2.4 record reported KLIB checkout paths and advances outside Minspy. Rebuilding the baseline at the new path isolated the eleven intended advances. A fresh checkout at that same path retained all 108 on the next plan.

**2026-12-22** — [TOOL-249](work_completed/TOOL-249-selective-release-workflow.md). On a disposable copy of TestMints at `af213ca`, the packaged plugin's audit matched 108 Maven publications and 476 files. The processor plan correctly selected six. Running `release` exposed two assumptions the smaller fixture had missed.

- Plugin Publish realized its task before the root registered `release`. Deferring the lookup let configuration finish.
- Each build waited for the other to finish staging. The actual order was Action Mint BOM (libraries) → Action Mint plugin (plugins) → TestMints BOM (libraries). Waiting only for the directly referenced upload broke the cycle. Independent review asked what happened if a dependency of that upload failed. With `--continue`, the plugin still published to staging. Following the reachable upstream publications blocked the plugin and tag on failure.

**The second release tested the handoff.** After the processor update from 1.2.3 to 1.2.4, a fresh source tree at the same path fetched the delivered record through simulated GitHub. A Minspy edit advanced only Minspy and the umbrella to 1.2.5. A separate consumer resolved Action libraries at 1.2.3, the processor and plugin at 1.2.4, and Minspy at 1.2.5. No one copied a plan or edited a receipt. Unchanged replay uploaded nothing.

**What the two requests covered.** Planning and release started no nested Gradle builds. The [consumer changes](../docs/fingerprint-plugin-bom.md#what-changed-in-the-testmints-rehearsal) also covered conventions, generated dependencies and CI. The independent CI suite was counted from source. Maven destinations were local, Git and hosted release actions were simulated, and signing was omitted.

**2026-12-22 — [TOOL-254 grouped constraints](selective-publication-ideas.md#releasing-the-two-plugins-independently), packaged build at 0a84af76.** Five clean exports passed the uniform comparison version and the previous record digest to planning. The processor release lost access to the native cache after four staging uploads. Replaying the same approved request with a writable cache skipped those four, staged the umbrella and delivered five Maven coordinates and one Portal project. Counting producer tasks would have overstated uploads even on the unchanged run (330 tasks executed, zero uploads).

**2026-12-22 — [TOOL-268](work_completed/TOOL-268-hosted-selective-verification.md), local packaged plugins.** Losing the second Central initialization reply in a composite sent the operator to `resumeSelectiveCentral`, which accepts only a Maven-only destination map. Running `resumeSelectivePortal` with the protected attempt restored reconciled Central first and let the next library change retain Action and Logs at different versions. The failure now names the applicable task.
