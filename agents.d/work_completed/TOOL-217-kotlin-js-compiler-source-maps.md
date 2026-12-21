# TOOL-217 — Can Kotlin/JS restore local source lookup through compiler settings alone?

**Work card protocol: 7**

## Goal

Give Tools maintainers evidence for choosing how to restore Kotlin debugging while keeping builds reproducible. Can the pinned Kotlin compiler and Gradle plugin produce usable local maps without rewriting them after linking? Record the answer and its limits in the [Fingerprint dogfooding log](../fingerprint-dogfooding.md#debug-kotlin-across-checkouts).

## Flow

1. A developer runs Work Cards `next` under Node and follows the call into work-cards-core. [TOOL-216](TOOL-216-kotlin-js-source-traceability.md) found that the debugger kept the right line but looked for both Kotlin files under the linked JS directory.
2. Trace what the [KLIB producer](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/KlibPaths.kt) retains and what the JS linker knows about each module. Identify which supported settings can affect the paths written to each map.
3. Compare the resulting lookup and artifact bytes with the existing build and TOOL-216’s successful map rebasing probe. The decision to ship a fix belongs to Tools maintainers.

## Constraints and acceptance evidence

- Use disposable Tools checkouts. Record revision, toolchain, exact settings, tasks and output directory. Hold version, targets and production mode fixed. Disable the build cache.
- For each plausible approach, explain which stage it changes and verify the emitted paths. Distinguish a readable checkout file from embedded text or a debugger override. Report any added source disclosure, size cost or setup.
- For a viable candidate, repeat the linked CLI and core Inspector stops and mapped stacks from the log. Open both NextWorkCard.kt paths and compare their full contents to the respective checkout files. Compare raw KLIBs, linked JS, maps and CLI tarball across two fresh roots and scan decompressed contents for checkout paths.
- A negative result is useful. Identify the tested settings and the first failing boundary for each. Limit conclusions to the configurations exercised. Leave both repositories’ builds unchanged.

## Outcome

[Compiler settings and measurements](../fingerprint-dogfooding.md#compiler-settings-for-local-tools-maps) establish reproducible local lookup for both files. The global prefix changes dependency mappings. [TOOL-218](../work_completed/TOOL-218-restore-local-kotlin-js-debugging.md) owns the shared fix.

## Execution Log

- 2026-12-21 — Reproduced both missing reads. Traced producer paths through KLIB IR and the linker’s shared sourceRoot. Isolated each setting and repeated the combined build in two fresh roots.
- Reviewed Inspector reads, caller frames and raw artifact comparisons against the control and TOOL-216. Mordant lost a distinct source entry. Recorded that limit for the implementation decision. No build or test changes.
