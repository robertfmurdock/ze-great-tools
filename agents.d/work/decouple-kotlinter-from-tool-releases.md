# Decouple Kotlinter from Tool Releases

**Work card protocol: 3**

## Goal

Keep one shared Kotlinter convention and let CI run the usual checks and formatting after a linter update. A Kotlinter-only bump should leave the stable tool release fingerprint unchanged when the shipped outputs and their dependencies are unchanged.

## Flow

- Source, compiler and toolchain settings, generated inputs, resolved shipped dependencies, and publication configuration feed the shipped artifacts and metadata. Keep the production conventions and public Dashboard plugin in the release fingerprint.
- The shared verification convention applies Kotlinter alongside the production conventions. Lint feeds `check` and can block release. Neither lint output nor its plugin classpath should feed compilation, packaging, or publication. Explicit `formatKotlin` writes source edits that become ordinary release inputs.
- CI compares the aggregate fingerprint with the previous release and uses a match to select the snapshot path. Both paths still run checks.

## Pitch

Keep `tools-plugins` in the release fingerprint. Its JVM and multiplatform conventions configure the compiler and toolchain, and the build also contains the public Dashboard Test Summary plugin. Preserve the Dashboard publication wiring and coordinates.

Prototype moving `com.zegreatrob.tools.plugins.lint` and its Kotlinter dependency into a dedicated verification convention build. Apply that convention through shared build wiring that keeps its dependency off the fingerprinted convention compile classpath. An extraction that leaves the compile conventions depending on the lint convention can still bring Kotlinter back transitively. Verify plugin resolution in standalone and composite builds. The [prior convention experiment](../work_completed/gradle-best-practices-remediation.md) exposed a conflict when consumers requested a version of Kotlinter already on their classpath.

Before excluding the verification build from the fingerprint, verify that it only configures lint and format tasks and that a Kotlinter bump leaves compiler and toolchain selection, shipped artifacts, and publication metadata unchanged. If the prototype cannot establish that boundary while preserving shared setup, keep the current fingerprint coverage.

Account for the independent JAR filename mismatch when validating the split against the previous-release baseline. If it persists, give the affected fingerprint inputs a stable logical identity across release-version changes while retaining content hashes and the identity of distinct artifacts. Keep versioned publication filenames intact. Plan for the fingerprint input set to change once at cutover and verify the first comparison against the new baseline.

## Constraints and Acceptance Evidence

- Use the `$gradle-best-practices` skill to review the affected Gradle build logic before implementing the split and to recheck the changed build structure, dependency declarations, and task wiring before closeout. Record findings that affect the design or delivery in the execution log.
- Run a controlled before/after comparison at the same build version with only the Kotlinter version changed. The aggregate fingerprint matches, the workflow chooses a snapshot, and stable publication tasks are absent. Repeat the comparison with the previous-release baseline flow to catch version-only filename drift.
- Change Dashboard Test Summary code or a shipped tool dependency as positive controls. The fingerprint changes and the stable release graph still includes the required publishers. Verify the Dashboard marker POM points to the existing implementation coordinates. Use task graph and local metadata checks without publishing.
- Change a shared compiler setting in `tools-plugins` as a separate positive control. The release fingerprint changes even with application source and dependency versions held fixed.
- Keep a single Kotlinter version and the existing lint behavior, including generated-source exclusions, `check` integration, root `formatKotlin`, and standalone builds. Verify the update workflow can still update the central version.

## Plan

1. Establish a controlled Kotlinter-only fingerprint comparison and check for version-only filename drift against the release baseline. Fix independently reproducible filename drift in a self-contained slice if it would otherwise prevent a meaningful comparison.
2. Prototype the verification build with shared application wiring. Deliver it with the fingerprint and compiler-setting controls above once the boundary is verified.
3. Audit the remaining release fingerprint for other build-only inputs. Trace direct and transitive dependency paths and record whether each candidate can affect shipped artifacts, published metadata, or runtime dependencies. Use separate cards for further migrations that warrant their own delivery.

## Execution Log

- Commit `838630df` upgraded Kotlinter from 5.7.0 to 5.7.1 alongside Testmints and Yarn lock updates, with no source edits. CI compared against 3.9.10 and published 3.9.11. The manifest changed the Kotlinter JAR and two versioned JAR filenames whose content hashes stayed identical. Both kinds of input contribute to the digest. [Main build](https://github.com/robertfmurdock/ze-great-tools/actions/runs/47714448327) · [Release 3.9.11](https://github.com/robertfmurdock/ze-great-tools/releases/tag/3.9.11)
- Fingerprint always includes the `tools-plugins` root even when `includedProjects` names only `dashboard-test-summary`. Its `implementation` dependency puts Kotlinter on the hashed compile classpath. The original proposal excluded the internal build, but its JVM and multiplatform conventions own compiler and toolchain settings. The revised plan keeps that build fingerprinted and isolates lint.
- `reports` is the clearest next candidate because it only copies CI evidence. `test-suite` and `testmints` are candidates after verifying that the option to add the Testmints BOM to `commonMainImplementation` stays confined to test-only modules. `yarn-lock` is a separate maintenance case because refreshing the lock can change the dependencies selected for shipped JavaScript.
