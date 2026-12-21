# TOOL-217 — Can Kotlin/JS restore local source lookup through compiler settings alone?

**Work card protocol: 7**

## Goal

Give Tools maintainers evidence for choosing how to restore Kotlin debugging while keeping builds reproducible. Can the pinned Kotlin compiler and Gradle plugin produce usable local maps without rewriting them after linking? Record the answer and its limits in the [Fingerprint dogfooding log](../fingerprint-dogfooding.md#debug-kotlin-across-checkouts).

## Flow

1. A developer runs Work Cards `next` under Node and follows the call into work-cards-core. [TOOL-216](../work_completed/TOOL-216-kotlin-js-source-traceability.md) found that the debugger kept the right line but looked for both Kotlin files under the linked JS directory.
2. Trace what the [KLIB producer](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/KlibPaths.kt) retains and what the JS linker knows about each module. Identify which supported settings can affect the paths written to each map.
3. Compare the resulting lookup and artifact bytes with the existing build and TOOL-216’s successful map rebasing probe. The decision to ship a fix belongs to Tools maintainers.

## Constraints and acceptance evidence

- Use disposable Tools checkouts. Record revision, toolchain, exact settings, tasks and output directory. Hold version, targets and production mode fixed. Disable the build cache.
- For each plausible approach, explain which stage it changes and verify the emitted paths. Distinguish a readable checkout file from embedded text or a debugger override. Report any added source disclosure, size cost or setup.
- For a viable candidate, repeat the linked CLI and core Inspector stops and mapped stacks from the log. Open both NextWorkCard.kt paths and compare their full contents to the respective checkout files. Compare raw KLIBs, linked JS, maps and CLI tarball across two fresh roots and scan decompressed contents for checkout paths.
- A negative result is useful. Identify the tested settings and the first failing boundary for each. Limit conclusions to the configurations exercised. Leave both repositories’ builds unchanged.

## Plan

1. Reproduce the local lookup failure and trace the pinned compiler options through compilation and linking.
2. Verify promising configurations against the debugger and relocation checks. Publish a reproducible comparison with the rebasing probe.
