# Fingerprint dogfooding log

Follow the [agent tool dogfooding guidance](context/WORK_CHECKLIST.md#agent-tool-dogfooding). Record what a fingerprint helped you decide and what still needed inspection. For comparisons, include the baseline, build version and target selection when they matter. Distinguish a changed file from a conclusion about its cause or whether to publish it.

## Covering the release graph

- **2026-12-21** — Reviewing Jsmints at `afb9729d`, searching the existing `build/aggregate-fingerprint-manifest.log` for `wdiorunner` and `executable` showed the JS KLIB and metadata JAR only. Reading the runner build and WDIO plugin identified the extra classifier the consumer extracts. The saved log's revision and version are unknown. [TOOL-212](work/TOOL-212-jsmints-wdio-executable.md) checks the publication inventory separately.

- **2026-12-21** — In the [TOOL-188](work_completed/TOOL-188-named-fingerprint-inputs.md) 9.9.6 linuxX64 rehearsal, changing the Java runtime input changed all three command hashes. Digger’s direct manifest diff showed just the Java value changing from `22+36-FR` to `changed`. The staged manifest required opening the generated properties file to identify the setting.

- **2026-12-20** — For [TOOL-187](work_completed/TOOL-187-reuse-fingerprint-for-cli-inputs.md), the default project report put Digger’s native Launcher.kt under `@build`. Registering one FingerprintTask per consumer in a separate two-consumer build kept the same fallback but identified the consumer in the build column. Its manifests isolated private.txt to east and shared.jar to east and west. This avoided a new plugin API.

- **2026-12-20** — For [TOOL-180](work_completed/TOOL-180-defer-release-fingerprint-reports.md), replaying the 5.15.1 default-target comparisons with a missing project TSV still identified both changed POMs in the Maven report. The separate CLI help edit left all 50 coordinates unchanged. The project report pinpointed the source file and changed artifacts without reading the entire manifest diff.

- **2026-12-19** — During [TOOL-146](work_completed/TOOL-146-release-fingerprint-assets.md), `./gradlew :tools:generatePublicationFingerprints -Pversion=5.11.1` on cd87babf covered 32 of the 50 project/publication pairs in the default-target `:tools:release --dry-run` Sonatype graph. The inventory inherited the aggregate project selection. Adding the remaining indexes in Tools covered all 50 without changing aggregate inputs. The build now names a plugin variant directly. See [TOOL-149](work_completed/TOOL-149-publication-project-selection.md).

- **2026-12-19** — For TOOL-149, holding the 5.11.1 plugin constant while switching Tools wiring yielded identical inventories. The original comparison against b11238db also picked up the plugin’s own two changed JARs and module metadata.

## Explaining differences across checkouts

- **2026-12-19** — For [TOOL-153](work_completed/TOOL-153-reproducible-publication-files.md), comparing fresh 5.11.1 default-target builds with the build cache disabled confirmed all 50 coordinates unchanged after the producer fixes. The same baseline isolated the Work Cards edit to three core coordinates. Inspecting decompressed KLIB entries separately established that the checkout paths were gone.

- **2026-12-19** — With the [TOOL-146 wiring](work_completed/TOOL-146-release-fingerprint-assets.md) at 5.11.1 and default targets, `comparePublicationFingerprints --baseline=/tmp/146release.tsv` narrowed an unexpected difference to nine Javadoc JARs. Inspecting archive entries revealed empty source directories absent from the clone. Matching the directory layout gave 50 unchanged publications. Shortening the invalid-prefix message in Work Cards core then changed only its three publications. The report identified the file roles, while archive inspection explained the initial difference. [TOOL-150](work_completed/TOOL-150-current-publication-candidate.md) covers making the baseline-only command available outside this build.

- **2026-12-19** — For TOOL-150, repeating the root comparison against `/tmp/146release.tsv` at 5.11.1 with default targets isolated the Fingerprint binary, sources and module metadata. Comparing the first eight manifest columns separately confirmed the same owners and roles across all 228 files. The comparison itself ignores owner changes.

- **2026-12-20** — [TOOL-160](work_completed/TOOL-160-assess-fingerprint.md), default targets at 5.11.1. Comparing cd87babf to a4e7d9e7 reported `changed classpath main` for Work Cards CLI. Its local index had three JS directories named main. In an isolated a4e7d9e7 copy, changing only Fingerprint’s POM description left aggregate and project evidence identical. Comparing the saved publication inventory isolated two POMs among 228 files. [TOOL-171](work_completed/TOOL-171-fingerprint-maven-publications.md) fixed the false aggregate match.

- **2026-12-20** — Rechecking TOOL-160 at a4e7d9e7, 5.11.1, default targets and no build cache, identical Maven inventories across two fresh source trees ruled out the Tools publications. Diffing project manifests narrowed the aggregate mismatch to three CLI JS KLIBs. Inspecting their IR strings exposed checkout paths. See [TOOL-172](work_completed/TOOL-172-reproducible-cli-klibs.md).

- **2026-12-20** — For [TOOL-171](work_completed/TOOL-171-fingerprint-maven-publications.md), the three CI comparisons at 5.11.1 distinguished two causes of aggregate mismatch. Only the publication report named the two changed POMs after editing Fingerprint’s description. Only the project report located the Work Cards CLI help edit. Restoring the POM matched even with the prior inventory withheld.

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
