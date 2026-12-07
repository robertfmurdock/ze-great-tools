# TOOL-70 — Decouple Kotlinter from Tool Releases

**Work card protocol: 3**

## Goal

Keep one shared Kotlinter convention and let CI run the usual checks and formatting after a linter update. A Kotlinter-only bump should leave the stable tool release fingerprint unchanged when the shipped outputs and their dependencies are unchanged.

## Flow

- Source, compiler and toolchain settings, generated inputs, resolved shipped dependencies, and publication configuration feed the shipped artifacts and metadata. Keep the production conventions and public Dashboard plugin in the release fingerprint.
- The shared verification convention applies Kotlinter alongside the production conventions. Lint feeds `check` and can block release. Neither lint output nor its plugin classpath should feed compilation, packaging, or publication. Explicit `formatKotlin` writes source edits that become ordinary release inputs.
- CI compares the aggregate fingerprint with the previous release and uses a match to select the snapshot path. Both paths still run checks.

## Implementation

`tools-plugins` stays in the release fingerprint. Its JVM and multiplatform conventions configure the compiler and toolchain. The public Dashboard Test Summary plugin stays in that included build with its existing publication wiring and coordinates.

`tools-verification` supplies `com.zegreatrob.tools.plugins.lint`. Projects apply the shared convention alongside their production conventions, keeping the Kotlinter dependency off the fingerprinted convention compile classpath. The [prior convention experiment](../work_completed/TOOL-63-gradle-best-practices-remediation.md) exposed a conflict when consumers requested a version of Kotlinter already on their classpath.

The release comparison uses the version of the previous release, so the build that supplies the versioned convention and Dashboard JARs now declares that version as a fingerprint task input. This keeps the published filenames intact and prevents Gradle from reusing an older manifest when only the versioned names change. The fingerprint input set changes once at cutover.

## Constraints and Acceptance Evidence

- Use the `$gradle-best-practices` skill to review the affected Gradle build logic before implementing the split and to recheck the changed build structure, dependency declarations, and task wiring before closeout. Record findings that affect the design or delivery in the execution log.
- Run a controlled before/after comparison at the same build version with only the Kotlinter version changed. The aggregate fingerprint matches, the workflow chooses a snapshot, and stable publication is bypassed. Repeat the comparison with the previous-release baseline flow to catch version-only filename drift.
- Change Dashboard Test Summary code or a shipped tool dependency as positive controls. The fingerprint changes and the stable release graph still includes the required publishers. Verify the Dashboard marker POM points to the existing implementation coordinates. Use task graph and local metadata checks without publishing.
- Change a shared compiler setting in `tools-plugins` as a separate positive control. The release fingerprint changes even with application source and dependency versions held fixed.
- Keep a single Kotlinter version and the existing lint behavior, including generated-source exclusions, `check` integration, root `formatKotlin`, and standalone builds. Verify the update workflow can still update the central version.

## Outcome

The verification split and archive-version fix passed the full Gradle check. A Kotlinter-only change matched a simulated post-cutover release baseline, and shared compiler and Dashboard code changes each invalidated it. Release 3.9.12 established the live baseline. The general Fingerprint input-tracking question is covered by the [follow-up card](TOOL-71-align-fingerprint-task-inputs.md).

## Execution Log

- Commit `838630df` upgraded Kotlinter from 5.7.0 to 5.7.1 alongside Testmints and Yarn lock updates, with no source edits. CI compared against 3.9.10 and published 3.9.11. The manifest changed the Kotlinter JAR and two versioned JAR filenames whose content hashes stayed identical. Both kinds of input contribute to the digest. [Main build](https://github.com/robertfmurdock/ze-great-tools/actions/runs/47714448327) · [Release 3.9.11](https://github.com/robertfmurdock/ze-great-tools/releases/tag/3.9.11)
- Fingerprint always includes the `tools-plugins` root even when `includedProjects` names only `dashboard-test-summary`. Its `implementation` dependency puts Kotlinter on the hashed compile classpath. The original proposal excluded the internal build, but its JVM and multiplatform conventions own compiler and toolchain settings. The revised plan keeps that build fingerprinted and isolates lint.
- `reports` is the clearest next candidate because it only copies CI evidence. `test-suite` and `testmints` are candidates after verifying that the option to add the Testmints BOM to `commonMainImplementation` stays confined to test-only modules. `yarn-lock` is a separate maintenance case because refreshing the lock can change the dependencies selected for shipped JavaScript.
- Reproduced the mismatch locally with `aggregateFingerprints -Pversion=3.9.11` before the split. The only manifest difference between Kotlinter 5.7.0 and 5.7.1 was the Kotlinter classpath entry. Running with `-Pversion=3.9.12` then reproduced stale 3.9.11 filenames in the `tools-plugins` manifest. Gradle's classpath normalization did not track archive names that the fingerprint digest uses, so `tools-plugins` now declares its artifact version as an explicit fingerprint task input.
- The Gradle best-practices review found identical generated-source exclusions in eleven build scripts. The verification build now owns those exclusions and the `check` wiring in one precompiled convention. Projects apply it explicitly alongside their production conventions. Its catalog supplies one Kotlinter version to both the plugin marker and implementation dependency.
- After the split, the same 5.7.0/5.7.1 comparison produced byte-identical manifests and `FINGERPRINT_MATCH=true`. The only artifact hash changed by the split itself at the same version was the internal convention JAR. The 3.9.12 comparison manifest records both convention and Dashboard archives as 3.9.12, so a newly generated release baseline uses its own version.
- Dry runs include the Dashboard and tool Portal publishers on the stable path and omit them on the snapshot path. Tagger skips GitHub release actions for snapshots, npm uses its existing dry run, and Nexus disables staging through `useStaging` for snapshots. The generated Dashboard marker POM still points to `com.zegreatrob.tools:dashboard-test-summary`. Root task selection includes verification formatting and catalog updates.
- The remaining convention-build manifest classpath is Gradle/Kotlin build infrastructure and Dashboard serialization. Testmints test configurations already stay outside the release classpath, and only the test-only `test-suite` convention enables its `commonMainImplementation` option. The reporting helpers add no external classpath dependencies. This audit found no further dependency upgrade to isolate in this slice.
- Separate controls changed JVM warnings-as-errors and the Dashboard task description at a fixed build version. Each changed the fingerprint, and each manifest diff pointed to the changed source and its JAR. Standalone builds resolved the plugins, and the actual catalog updater advanced Kotlinter from 5.7.0 to 5.7.1 in a scratch copy while preserving the shared version reference.
- Generated a simulated 3.9.12 release fingerprint, restored the unmodified release inputs after the positive controls, and reran the workflow comparison at 3.9.12 with only Kotlinter switched to 5.7.0. The comparison matched and the manifests were byte-identical.
- The first post-cutover main build passed and published 3.9.12 with the digest and manifest attached. The published manifest lists `tools-plugins-3.9.12.jar` and `dashboard-test-summary-3.9.12.jar` and has no Kotlinter entry. [CI run](https://github.com/robertfmurdock/ze-great-tools/actions/runs/47848951563) · [Release 3.9.12](https://github.com/robertfmurdock/ze-great-tools/releases/tag/3.9.12)
