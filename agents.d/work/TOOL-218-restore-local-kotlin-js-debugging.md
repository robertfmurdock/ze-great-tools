# TOOL-218 — Restore local Kotlin debugging for reproducible Tools JS CLIs

**Work card protocol: 7**

## Goal

Let a Tools developer follow a local production CLI call into Kotlin library code using Node source maps, while preserving byte-identical builds across checkout paths. Keep npm package contents and Jsmints build decisions separate.

## Flow

1. The developer builds the [Work Cards CLI](../../command-line-tools/work-cards-cli/build.gradle.kts) and runs `next --prefix TOOL` from the linked production output with Node source maps enabled.
2. The [CLI build](../../command-line-tools/build.gradle.kts) and [library convention](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/mp.gradle.kts) use [project-relative KLIB paths](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/KlibPaths.kt). Today the linker emits those paths relative to the wrong directory for local lookup.
3. At the shared CLI build boundary, preserve each producer’s identity so the final maps resolve from their own directory. The debugger should open the CLI’s NextWorkCard.kt and then the core library’s distinct NextWorkCard.kt.

## Constraints and acceptance evidence

- Use the [TOOL-216 reproduction](../fingerprint-dogfooding.md#debug-kotlin-across-checkouts). Verify actual pauses and mapped stack frames at the CLI echo and core number collection. Compare resolved files with the checkout, including the caller in the core stack. Require no debugger overrides or newly embedded source text.
- Check the other Tools-owned maps affected by the shared change, including cli-tools and git-adapter. Verify a local source in each resolves to its producer. Preserve unrelated dependency mappings. Avoid a filename allowlist tied to the probe.
- From two fresh roots at fixed version and targets with the build cache disabled, compare raw CLI and core KLIBs, linked JS, maps and CLI tarball byte for byte. Scan loose files and decompressed entries for checkout roots. Compare JS and package bytes against the unchanged build separately.
- Keep the fix scoped to local Tools output. Do not add maps to npm packages or change Fingerprint policy.

## Defect escape

The earlier relocation check compared bytes and scanned for absolute paths. Two identical maps can both point to missing files. Add a check at the linked output that resolves the two NextWorkCard.kt entries from their map directories and compares them to the expected producer files. Show it fails on the current output and passes with the fix.

## Plan

1. Reproduce the failure and establish the linked-output check. Account for the dependency mapping changes in [the compiler investigation](../work_completed/TOOL-217-kotlin-js-compiler-source-maps.md). Choose the simplest verified approach, using TOOL-216’s producer-relative rebasing as the fallback.
2. Deliver the shared fix with its regression check and repeat the debugger, packaging and relocation comparisons.
