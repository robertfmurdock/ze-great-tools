# TOOL-130 — Ship native Tagger, Digger and Work Cards CLIs

**Work card protocol: 5**

## Goal

Give users prebuilt `tagger`, `digger` and `work-cards` commands that run without Java, Node or Kotlin installed. Deliver supported, versioned GitHub release downloads for all three. Start with macOS ARM64, the host measured in [TOOL-106](../work_completed/TOOL-106-tagger-native-proof-of-concept.md). Decide the initial OS and architecture matrix before promising additional platforms. Preserve existing JVM and npm distributions, Gradle plugins and GitHub Action behavior. [Wasm evaluation](../work_completed/TOOL-129-investigate-wasm-tagger.md) is independent.

## Flow

1. A release selects a version through the existing [workflow](../../.github/workflows/main.yml). Today the [root build](../../build.gradle.kts) collects JVM archives, checksums and other assets. Only Tagger has an experimental native build.
2. A compatible runner invokes Gradle for each supported target with that same revision and version. The [three CLI modules](../../command-line-tools/settings.gradle.kts) reuse their common commands, core modules and settings. Shared native adapters supply file access, terminal output, resources and Git processes. Work Cards also needs workspace traversal, path validation and skill installation.
3. Gradle packages each executable with required resources, executable permissions and a SHA-256 checksum. The release job collects verified artifacts from the target runners and attaches them to the existing release before it becomes public.
4. A user selects the tool and platform, verifies the digest, extracts the archive, adds its command directory to PATH and invokes the tool from another directory. Document runtime dependencies such as Git for repository operations. Show installation, upgrade and troubleshooting in each CLI guide.

## Constraints and acceptance evidence

- Use [multiplatform module boundaries](../context/TOOL_DESIGN.md). Replace the experiment's direct source imports with project dependencies. Reuse shared decisions and tests. Keep native implementation details internal. Check dependency availability and publication metadata across the transitive graph before enabling targets. Avoid accidental native library publication, changed JVM/npm coordinates or native toolchain requirements for unrelated builds.
- Evaluate macOS, Linux and Windows host coverage, runner availability, runtime compatibility, signing and distribution requirements. Record supported OS versions and architectures, exclusions and rationale. Require a build and an extracted consumer run on each advertised target. If credentials or maintainer action are necessary, surface the exact decision and evidence gap before committing to that route. Never instruct users to bypass platform protections.
- Exercise the existing shared specs on native where applicable and confirm discovery. Compare actual installed commands against a supported distribution on identical fixtures. Cover version, help and available guides, settings precedence, machine-readable output, stdout/stderr separation, failure statuses, Unicode and paths with spaces. Verify bundled resources after relocation and no reliance on a source checkout, JVM or Node.
- **Tagger** — Calculate from annotated Git history, generate and merge settings, and verify tagging against disposable local repositories and remotes. Cover the prototype's literal %n trace, missing directory, invalid settings and large subprocess output cases.
- **Digger** — Compare current and all contribution JSON on a tagged repository including authors, co-authors, story IDs and version markers. Verify custom named regex groups, settings, output files and Git failures.
- **Work Cards** — Exercise list, explain, references, next, example and skill in a configured temporary workspace. Check active and archived links, field filters, history where supported, path containment, symlinks and safe skill creation and replacement.
- Compare representative assemble, check, publication and release graphs and generated metadata with the existing paths. Account for native-only changes in release selection and fingerprints, including host differences. Verify unchanged inputs do not cause a release and a native fix can ship. Measure clean and incremental CI cost, installed size and warm startup for each tool. Keep ordinary development free of unnecessary release linking.
- Verify archive names distinguish tool, version, OS and architecture, checksums match the exact downloads and the expected asset set is complete. Exercise missing, stale or failed target output before publication. Keep release orchestration in one place. No duplicate release creation by matrix jobs. Follow the [GitHub Actions playbook](../context/GITHUB_ACTIONS_PLAYBOOK.md).
- Before merging release wiring, use the CI version input, representative task graph and extracted artifacts for local evidence. The normal authorized release supplies final delivery evidence. Verify downloaded assets and commands on each supported host, record the release and any pending external checks. Do not publish a test release solely for evidence.

## Plan

1. Trace the native dependency, release and runner matrix. Carry Tagger through production modules to a locally installable, tested archive. Retire the [standalone experiment](../../experiments/tagger-native/build.gradle.kts) once its last use is replaced, preserving historical evidence and repairing links.
2. Deliver the Digger archive and parity checks using the same Git, file, terminal and packaging infrastructure.
3. Deliver the Work Cards archive and parity checks with native workspace and skill-file operations.
4. Integrate the three verified archives for each selected host with release selection, asset validation, installation docs and consumer checks. Confirm the first ordinary release and close out against actual downloads.

## Execution log

- 2026-12-18: Opened for all three CLIs after TOOL-106 measured 39 ms for native Tagger on a small history versus 152 ms for Node and 411 ms for JVM. Native rebuilds took tens of seconds. Distribute prebuilt commands and measure the other tools independently.
