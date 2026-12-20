# TOOL-148 — Rehearse a selective Maven release locally

**Work card protocol: 6**

## Goal

Let a maintainer verify that a proposed release produces consistent metadata and works for real consumers before changing any remote publication tasks.

## Flow

1. Give the [Tools build](../../tools/build.gradle.kts) a [publication plan](../work_completed/TOOL-144-preview-selective-publication.md) and an isolated file repository containing release A. Apply its assigned versions before project evaluation. Reject an incomplete or inconsistent assignment instead of filling gaps with the new version.
2. Generate POMs, Gradle module metadata, marker dependencies and [Tools BOM](../../tools/tools-bom/build.gradle.kts) constraints. Validate internal references against planned additions and retained coordinates. Stage only the planned additions for B locally.
3. An independent consumer imports the indicated BOM, omits covered dependency versions and applies plugins at their listed versions. Check the resolved graph and behavior.

## Constraints and acceptance evidence

- Reproduce [TOOL-138](../work_completed/TOOL-138-selective-release-consumers.md) without hand-selecting tasks. A Work Cards core change reaches a plugin user despite an identical implementation JAR. Resolve advanced and retained BOM constraints together. Exercise JVM and JS variants, POM-only and Gradle metadata resolution without composite substitution or cached project artifacts.
- Compare staged coordinates and bytes with the plan. Reject metadata naming a skipped version. Withhold a required artifact to show the consumer check detects it.
- Keep the default release graph unchanged. Use the same version assignment and metadata validation for [deployment](../work/TOOL-145-selective-maven-release.md). No remote writes or independent selection rules.

## Outcome and component map

1. Save the [preview](TOOL-144-preview-selective-publication.md) outputs `build/publication-plan.tsv` and `tools/build/publication-fingerprints.tsv` together in a separate directory. From the repository root run `./gradlew :tools:rehearsePublication -Pversion=88.138.2 -PrehearsalInputs=/absolute/preview --repository=/absolute/repository` with the candidate and existing isolated repository. The [Tools build](../../tools/build.gradle.kts) accepts this property only for the rehearsal. [PublicationAssignment](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PublicationAssignment.kt) binds the plan to the manifest digest, checks Central and Portal decisions, project consistency and byte estimates. The root sets subproject versions before their build scripts run.
2. Fingerprint writes `tools/build/rehearsal-fingerprints.tsv`. [PublicationPayload](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PublicationPayload.kt) uses one metadata reader for preview and rehearsal with either the comparison version or the assigned coordinate versions. [RehearsePublication](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/RehearsePublication.kt) checks the file set, retained bytes and candidate absence before copying additions into Maven layout and checking SHA-256. Use a fresh copy of A for each trial. No publishing repository or signing task is added.
3. Run independent consumers against that directory with Tools excluded from other repositories. Consumer probes remain temporary as in [TOOL-138](TOOL-138-selective-release-consumers.md). [TOOL-145](../work/TOOL-145-selective-maven-release.md) owns fresh-input preflight, remote task mapping and activation.

## Test walkthrough

- **Trigger and assignment.** Used actual preview output for both trials. Full recovery at 88.138.1 staged 228 files across 50 Central coordinates. Used that manifest and a local version record reflecting the full plan as A. [missingTargetCannotInheritCandidateVersion](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/PublicationAssignmentTest.kt) supplies a project root without its JVM decision and checks the precise missing coordinate. A release dry run rejected rehearsal inputs. Without them the stable Tools release still scheduled all 50 Sonatype publications and no rehearsal.
- **Verification and staging.** [advancedBomCannotConstrainRetainedPluginToSkippedVersion](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/PublicationAssignmentTest.kt) feeds a B constraint against a retained A assignment and checks the BOM rejection. [stagesOnlyCandidatePomAlongsideRetainedPom](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/RehearsePublicationTest.kt) compares every repository path and body after the TestKit task. Seeding a B directory for retained Tools Annotations blocked the real build before any additions. The combined core and Certifier edits from TOOL-138 advanced eight coordinates including the BOM and both markers. B staged 30 files, 503,780 bytes as estimated. Repeating from A produced identical files.
- **Consumers.** Separate offline Gradle builds with no composite and a new file repository returned ART-8 on A and ART-9 on B despite identical Work Cards plugin JARs. B exposed the temporary Certifier task description. Both Gradle metadata and POM-only resolution with redirection disabled reproduced these results and resolved versionless Certifier B and Fingerprint A together through BOM B in a plugin-free Java build. KMP selected the B JVM JAR and JS KLIB with A git-adapter and tools-annotations. Withholding the B core JVM JAR in a copy failed plugin classpath resolution by filename. JS evidence covers resolution only. No registry was contacted for Tools or written to.

## Execution log

- 2026-12-19 — TOOL-138 showed that filtering uploads alone left references to nonexistent versions. Keep version assignment, generated metadata and consumer verification together.

- 2026-12-19 — The preview was available, so used it directly. A measured 2,089,273 bytes against 2,089,270 estimated. Fingerprint embeds its version and a Tagger KLIB changed digest. Compare roles with preview and bytes with regenerated fingerprints. Filtering publish tasks alone would miss skipped references.
- 2026-12-19 — Whole-change Gradle, Kotlin and TestMints review consolidated manifest parsing and checked failure diagnostics and exact staged files. Independent isolation review (about 25 seconds, token count unavailable) prompted the invocation guard and retained candidate directory check. Removed trial source edits. Remote acceptance remains untested.
