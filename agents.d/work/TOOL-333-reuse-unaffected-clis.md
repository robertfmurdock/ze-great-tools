# TOOL-333 — Reuse unaffected CLIs when the Yarn lockfile changes

**Work card protocol: 8**

## Goal

Let release maintainers publish a dependency update without issuing new versions of commands it cannot affect. Keep one release origin per command across npm, JVM and Linux x64.

## Flow

1. A maintainer previews a release after a dependency update. Today the [CLI build](../../command-line-tools/build.gradle.kts) includes the entire Yarn lockfile in every command's fingerprint.
2. The [publication planner](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/CliPlan.kt) compares each candidate with its recorded fingerprint. A change outside a command's build and runtime dependencies should leave that command eligible for reuse.
3. The maintainer sees affected commands in the publish plan. For retained commands, `cli-versions.tsv` and download links still point to the previous packages, archives and checksums.

## Constraints and acceptance evidence

- With a fixed toolchain and baseline, change only an unrelated lockfile entry. Verify the preview retains every command and stages no CLI uploads. Compare packaged outputs across targets to establish that reuse is safe.
- Change a transitive dependency used by one command, then a shared packaging input. Verify the first selects only its consumer and the second selects every affected command, including all distribution formats.
- Preserve [existing reuse safeguards](../work_completed/TOOL-200-cli-release-reuse.md). Missing or incompatible fingerprints must never establish a match. Verify retained origins and account for any one-time refresh when changing fingerprint inputs.

## Plan

1. Isolate the inputs that changed between 5.31.0 and 5.31.1. Reproduce the selection locally and identify which dependencies can affect each package before narrowing the [publication inputs](../work_completed/TOOL-204-cli-publication-inputs.md).
2. Narrow only the inputs proven irrelevant, exercise the preview cases above and compare planning time with the current build. Keep conservative selection wherever impact remains uncertain.
3. Ask an independent reviewer to look for a build or runtime dependency change that could leave a stale CLI in use.

## Execution log

- 2027-01-01 — Release 5.31.1 retained every Maven Central and Plugin Portal publication but selected Tagger, Digger and Work Cards again. Compared with 5.31.0, the regular files in each npm tarball differed only by release version in the package manifest and generated JavaScript. The shared Yarn lockfile changed too. Its contribution to selection and the equivalence of the JVM and Linux archives remain unverified.
