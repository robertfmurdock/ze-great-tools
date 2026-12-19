# TOOL-138 — Test consumer compatibility across Maven release versions

**Work card protocol: 6**

## Goal

Reduce repeated publication while keeping one Tagger version. Can the [Tools BOM](../../tools/tools-bom/build.gradle.kts) select changed and retained modules together, and can plugin users receive updated runtime dependencies through normal resolution? Probe explicit same-version requests to document their limits. Keep production release behavior unchanged.

## Flow

1. Publish a representative first release to a temporary local repository. Include a multiplatform library, a dependent plugin with its marker, an unrelated module and the [Tools BOM](../../tools/tools-bom/build.gradle.kts).
2. For the second version, choose a fixed example by hand. Advance the changed library and each publication that explicitly depends on it, repeating downstream through the plugin and its marker even when JARs are identical. Leave the unrelated module at its first version. Follow dependencies through generated POMs, Gradle module metadata, variant references, marker POMs and BOM constraints until every referenced coordinate is available.
3. Stage only the proposed additions alongside the first release. From a separate build resolve dependencies, apply and run the plugin, and inspect the versions actually selected. Explain how users discover the correct versions.

## Constraints and acceptance evidence

- Start with one repository version and the current full-release behavior as a control. Show explicitly what happens to a caller requesting an unchanged module or plugin at the newest repository version. A BOM cannot fix an explicit plugin version request. Record any required change to the public contract for maintainer decision before adoption.
- Exercise a library-only change, a runtime dependency change with identical plugin bytes, and an unrelated edit. Verify the affected consumer gets the new behavior, retained coordinates still resolve and no accidental references to skipped versions remain. Account for the BOM's actual coverage.
- Use isolated consumers without composite substitution or cached project artifacts. Check Maven POM resolution as well as Gradle metadata, JVM and JS variants and plugin marker resolution. Withhold a required artifact to demonstrate a real resolution failure.
- Local repositories establish consumer compatibility only. No Portal or Central publication, public version scheme change or independent release counters are authorized by this investigation.

## Outcome

**Selective publication worked for both local changes.** A consumer importing BOM B resolved Certifier B and Fingerprint A together without specifying either dependency version. Work Cards users received the new core behavior through marker B and implementation B even though the implementation JAR was byte-identical to A. Publishing only the core left plugin users on the old behavior.

The maintainer clarified the [consumer model](../selective-publication-ideas.md) after the first review. Import an available Tools BOM and omit versions on covered dependencies. The plugins block resolves separately, so use a published version for each plugin ID as in the [Work Cards instructions](../../tools/work-cards-plugin/README.md#apply-the-plugin-in-your-project). Explicit requests for skipped versions fail as expected. Direct core consumption here probes packaging only. How to announce the applicable BOM when its constraints stay unchanged remains open.

## Component map and evidence walkthrough

### Question and evidence source

Can a consumer get a runtime fix through an unchanged plugin JAR and still use older unrelated publications? At `27f278ea7503bbc8cea23e7389ec95eee16f0884`, use a temporary Git archive and the [Tools build](../../tools/build.gradle.kts). Add a file Maven repository named Probe to Maven Publish projects via a temporary init script and disable signing. Run `./gradlew -p tools publishAllPublicationsToProbeRepository -Pversion=88.138.1` with that script and configuration caching off. A = 88.138.1, B = 88.138.2. Start each B case from a separate copy of all 50 A publications.

For the full control repeat at B with the core edit below. For selective runs set `-Pversion=88.138.2`, set unselected Tools project versions to A before project evaluation, and run only the selected projects' Probe tasks. This lets Gradle generate consistent references to retained dependencies. Copying the five B publications straight from the full control would require missing B versions of Git adapter and annotations.

### Measurement and findings

Use separate offline Gradle 9.9.4 builds without included projects. Restrict all Tools groups, including plugin markers, to the case's file repository in both plugin and dependency resolution. Only third-party dependencies may use cached Maven Central artifacts. Apply Work Cards and Certifier by ID, inspect `buildEnvironment` and resolve the Java runtime files with the Tools BOM, versionless certifier-plugin and explicit tools-annotations-jvm. With `agents.d/work/ART-7-test.md` and an empty archive directory, run `nextWorkCardId --prefix=ART`.

| History after A | Plugin request | Observed result |
| --- | --- | --- |
| A only | Both A | ART-8 |
| Full B, 50 additions | Both B | ART-9, all Tools dependencies B |
| Core triple B alone | Work Cards A, Certifier A | ART-8 even with core B on the project's runtime classpath. Work Cards B marker lookup failed separately. |
| Work Cards B, five additions | Work Cards B, Certifier A | ART-9. Requesting Work Cards A still gave ART-8. |
| Independent Certifier B, three additions | Work Cards A, Certifier B | ART-8 and the new Certifier task description |

- **Core → plugin.** Change only `maximum + 1` to `maximum + 2` in [NextWorkCard.kt](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/NextWorkCard.kt) as a visible sentinel. [NextWorkCardTask](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/NextWorkCardTask.kt) uses its own plugin classpath. Advance [core](../../tools/work-cards-core/build.gradle.kts) root, JVM and JS together, then [work-cards-plugin](../../tools/work-cards-plugin/build.gradle.kts) and its marker. Both implementation JARs had SHA-1 `761ee1ca0b76a4d2faeab17a7545d68c3c0b3eee`. The B marker selects implementation B. Gradle metadata selects core B then JVM B. Repeating with only `mavenPom()` and `ignoreGradleMetadataRedirection()` for Tools selects core-jvm B directly from the runtime POM and also gives ART-9. Removing only that JVM JAR from a copy failed classpath resolution by filename.
- **Variants.** Resolve `jvmRuntimeClasspath` and `jsRuntimeClasspath` from Kotlin Multiplatform 2.4.21 with JVM and JS Node targets and the core root in commonMain. A and full B each selected their own versions. Mixed B selected the B JAR and KLIB with git-adapter and tools-annotations targets A. Root variant URLs and target component links stay within B. The target POMs name A targets and module dependencies name A roots. Scanning A POMs and modules found no further Tools consumers of Work Cards. The Tools BOM stays A.
- **Unrelated edit → BOM.** Starting again from unchanged A sources, set the [Certifier registration](../../tools/certifier-plugin/src/main/kotlin/com/zegreatrob/tools/CertifierPlugin.kt) description to `TOOL-138 local trial`. Advance certifier-plugin, its marker and tools-bom. In both metadata modes `help --task installCert` changed from an empty description to the sentinel and the versionless implementation resolved to B. No certificate installation ran. Generated dependency management and Gradle constraints both named certifier-plugin B and seven A coordinates — convention-config, digger-core, digger-json, digger-model, digger-plugin, fingerprint-plugin and tagger-plugin. Neither covers markers, separate target artifacts or Work Cards.
- **Shared version failure.** Against the five-addition repository, requesting tools-annotations-jvm B failed looking for its POM. Independently requesting Certifier B failed at plugin marker lookup before project dependencies could help. Both requests succeeded in the full control.
- **BOM selection in isolation.** Against the three-addition repository, use a separate Java build with no Tools plugins. Import `platform("com.zegreatrob.tools:tools-bom:88.138.2")` and declare only `com.zegreatrob.tools:certifier-plugin` and `com.zegreatrob.tools:fingerprint-plugin` as versionless implementation dependencies. Resolving runtime files returned `certifier-plugin-88.138.2.jar` and `fingerprint-plugin-88.138.1.jar` together in both metadata modes. This exercises the retained constraint without an explicit version or plugin classpath supplying it.

### Review and limits

Whole-change review traced the edited sources through generated metadata to selected files and task output. The core-only case separates project dependencies from plugin behavior. The missing JAR check rules out a cached success. Only temporary Gradle probes were needed. No maintained tests or release logic changed. POM evidence uses Gradle's POM reader, JS evidence covers resolution only, and neither public registry nor Fingerprint selection was tested.

## Execution log

- 2026-12-19 — [TOOL-135](../work_completed/TOOL-135-project-fingerprint-report.md) explains changed inputs. The Work Cards plugin POM advanced independently of its JAR, so a consumer must exercise the resolved dependency.
- 2026-12-19 — The maintainer wants plugin users to receive updated declared dependencies through normal resolution. [TOOL-137](../work_completed/TOOL-137-central-publication-savings.md#evidence-walkthrough) already saw Fingerprint report the unchanged Work Cards plugin JAR's project as `dependency-affected` after a core edit at a fixed version. For future automation, Fingerprint should propagate changes through declared production dependencies using their fingerprints, including runtime-only edges and chains with byte-identical intermediate JARs. A proposed repository version bump alone should leave unrelated projects unchanged. Those cases remain unverified. Keep this consumer trial independent of Fingerprint implementation.
- 2026-12-19 — The first closeout recommended full publication based on an assumed shared-version requirement. That recommendation was withdrawn after the maintainer clarified that BOM consumers need no such guarantee.
- 2026-12-19 — Reopened to correct the interpretation and verify both sides of mixed BOM selection. Re-closed after the isolated Java consumer resolved the changed and retained implementations together. The evidence establishes local compatibility for the tested cases. Adoption remains outside this investigation.
