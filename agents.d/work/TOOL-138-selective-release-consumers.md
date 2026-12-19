# TOOL-138 — Test consumer compatibility across Maven release versions

**Work card protocol: 5**

## Goal

Establish which coordinates can safely stay at an earlier version when Tagger advances the repository version. Produce a local consumer demonstration and a decision about compatibility. Keep production release behavior unchanged.

## Flow

1. Publish a representative first release to a temporary local repository. Include a multiplatform library, a dependent plugin with its marker, an unrelated module and the [Tools BOM](../../tools/tools-bom/build.gradle.kts).
2. For the second version, choose a fixed example by hand. Advance the changed library and each publication that explicitly depends on it, repeating downstream through the plugin and its marker even when JARs are identical. Leave the unrelated module at its first version. Follow dependencies through generated POMs, Gradle module metadata, variant references, marker POMs and BOM constraints until every referenced coordinate is available.
3. Stage only the proposed additions alongside the first release. From a separate build resolve dependencies, apply and run the plugin, and inspect the versions actually selected. Explain how users discover the correct versions.

## Constraints and acceptance evidence

- Start with one repository version and the current full-release behavior as a control. Show explicitly what happens to a caller requesting an unchanged module or plugin at the newest repository version. A BOM cannot fix an explicit plugin version request. Record any required change to the public contract for maintainer decision before adoption.
- Exercise a library-only change, a runtime dependency change with identical plugin bytes, and an unrelated edit. Verify the affected consumer gets the new behavior, retained coordinates still resolve and no accidental references to skipped versions remain. Account for the BOM's actual coverage.
- Use isolated consumers without composite substitution or cached project artifacts. Check Maven POM resolution as well as Gradle metadata, JVM and JS variants and plugin marker resolution. Withhold a required artifact to demonstrate a real resolution failure.
- Local repositories establish consumer compatibility only. No Portal or Central publication, public version scheme change or independent release counters are authorized by this investigation.

## Plan

1. Establish the current consumer contract and build the two-release example. Use the local repository as the complete publication history. No savings estimate, live registry lookup or publication planner is needed.
2. Compare the smallest viable selection with a full release. Record which artifacts must advance together, any unsupported consumers and the simplest compatible recommendation. If none works, document the blocking example.

## Execution log

- 2026-12-19 — [TOOL-135](../work_completed/TOOL-135-project-fingerprint-report.md) explains changed inputs. The Work Cards plugin POM advanced independently of its JAR, so a consumer must exercise the resolved dependency.
- 2026-12-19 — The maintainer wants plugin users to receive updated declared dependencies through normal resolution. [TOOL-137](../work_completed/TOOL-137-central-publication-savings.md#evidence-walkthrough) already saw Fingerprint report the unchanged Work Cards plugin JAR's project as `dependency-affected` after a core edit at a fixed version. For future automation, Fingerprint should propagate changes through declared production dependencies using their fingerprints, including runtime-only edges and chains with byte-identical intermediate JARs. A proposed repository version bump alone should leave unrelated projects unchanged. Those cases remain unverified. Keep this consumer trial independent of Fingerprint implementation.
