# TOOL-218 — Restore local Kotlin debugging for reproducible Tools JS CLIs

**Work card protocol: 7**

## Goal

Let a Tools developer follow a local production CLI call into Kotlin library code using Node source maps, while preserving byte-identical builds across checkout paths. Keep npm package contents and Jsmints build decisions separate.

## Flow

1. The developer builds the [Work Cards CLI](../../command-line-tools/work-cards-cli/build.gradle.kts) and runs `next --prefix TOOL` from the linked production output with Node source maps enabled.
2. The [CLI build](../../command-line-tools/build.gradle.kts) and [library convention](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/mp.gradle.kts) use [project-relative KLIB paths](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/KlibPaths.kt).
3. The [npm CLI plugin](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/NpmCliPlugin.kt) calls configureLocalSourceMaps in KlibPaths.kt. It pairs the CLI and resolved Tools projects with their module maps. After production linking it prefixes local sources with the path from the map to the producer. After Kotlin sync it removes that prefix in npm staging.
4. Node opens the CLI and core NextWorkCard.kt files at distinct checkout paths.

## Constraints and acceptance evidence

- Use the [TOOL-216 reproduction](../fingerprint-dogfooding.md#debug-kotlin-across-checkouts). Verify actual pauses and mapped stack frames at the CLI echo and core number collection. Compare resolved files with the checkout, including the caller in the core stack. Require no debugger overrides or newly embedded source text.
- Check the other Tools-owned maps affected by the shared change, including cli-tools and git-adapter. Verify a local source in each resolves to its producer. Preserve unrelated dependency mappings. Avoid a filename allowlist tied to the probe.
- From two fresh roots at fixed version and targets with the build cache disabled, compare raw CLI and core KLIBs, linked JS, maps and CLI tarball byte for byte. Scan loose files and decompressed entries for checkout roots. Compare JS and package bytes against the unchanged build separately.
- Keep the fix scoped to local Tools output. Do not add maps to npm packages or change Fingerprint policy.

## Defect escape

The earlier relocation check compared bytes and scanned for absolute paths. Two identical maps can both point to missing files. Add a check at the linked output that resolves the two NextWorkCard.kt entries from their map directories and compares them to the expected producer files. Show it fails on the current output and passes with the fix.

## Outcome

Run the [Tools build and Inspector procedure](../fingerprint-dogfooding.md#debug-kotlin-across-checkouts) on the current checkout without the experimental edits. Local production maps resolve to Kotlin while the npm artifacts remain unchanged. Moving the linked directory independently of the checkout remains unsupported.

## Execution Log

- 2026-12-21 — At `40d03ccd`, both Inspector stops retained line numbers but failed disk reads. The new Node test failed at the missing linked `kotlin/src` directory. [TOOL-217](../work_completed/TOOL-217-kotlin-js-compiler-source-maps.md) ruled out a shared compiler prefix because it altered dependency mappings.
- Kept project-relative KLIBs. Digger and Tagger already package maps, so the npm sync step restores the original paths. Independent packaging review (~25 seconds, token usage unavailable) identified generated Versions.kt in both CLIs. Extended local lookup to generated sources.
- [NpmCliPluginTest](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/NpmCliPluginTest.kt) exposed a configuration failure for metadata-only projects. Configure matching tasks lazily so jsPackageJson works without executable binaries, including on configuration cache reuse.
- Repeated the linked-output, packaging and relocation review with the final changes. The test reuses the existing production link and took about 1 ms. Gradle and Testmints review found no additional work.

## Test walkthrough

1. Node Inspector running `next --prefix TOOL` returned TOOL-219. The CLI echo at 912:12 opened the CLI file at 27:13. The core collection at 2358:16 opened the core file at 6:19 with the CLI caller at 27:101. Both full files matched disk without embedded text or overrides.
2. [linkedMapsResolveNextWorkCardToDistinctCliAndCoreFiles](../../command-line-tools/work-cards-cli/src/jsTest/kotlin/com/zegreatrob/tools/workcards/cli/LinkedSourceMapTest.kt) reads the two production maps during jsNodeTest. It requires one NextWorkCard.kt per map and compares both real paths in order with the expected checkout paths. A missing file or swapped producer fails.
3. Repeated TOOL-216’s fixed 1.2.3 default-target build in two fresh archive trees, adding Digger and Tagger jsCliTar. All 61 JS/map pairs, both Work Cards KLIBs and three tarballs matched across roots. No checkout roots in loose files or decompressed entries. Against the unchanged control only 20 maps changed, exclusively local sources. Every changed path resolved to its producer, including cli-tools and git-adapter. Tarballs retained 0 Work Cards, 21 Digger and 23 Tagger maps.
