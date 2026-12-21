# TOOL-216 — Investigate Kotlin/JS source traceability across reproducible builds

**Work card protocol: 7**

## Goal

Can Kotlin/JS builds produce identical artifacts across checkouts while still letting developers debug the original Kotlin? Record the evidence and any viable remedy in the [Fingerprint dogfooding log](../fingerprint-dogfooding.md). Tools and Jsmints maintainers decide independently whether to change their builds. Keep this investigation independent of Fingerprint warning design.

## Flow

1. The [Tools multiplatform convention](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/mp.gradle.kts) and [CLI build](../../command-line-tools/build.gradle.kts) set [the KLIB path base](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/KlibPaths.kt) to each producer’s project directory. [TOOL-153](../work_completed/TOOL-153-reproducible-publication-files.md) and [TOOL-172](../work_completed/TOOL-172-reproducible-cli-klibs.md) verified relocation. Can the linker still distinguish source files from different modules when it consumes those KLIBs?
2. Trace a Kotlin location through KLIB IR, linked JavaScript and its source map to the files a developer runs. [TOOL-214](../fingerprint-dogfooding.md#make-the-runner-klib-relocatable) found that the new Main.kt path no longer resolved from the Jsmints runner’s map directory. The JavaScript stayed identical. Actual debugger behavior remains unknown.
3. Run the code with source maps enabled. Determine which source a debugger opens, where a breakpoint stops and where a mapped stack frame leads. Identify the first stage at which location information changes or becomes unusable.

## Constraints and acceptance evidence

- Use disposable copies of a [Tools CLI](../../command-line-tools/work-cards-cli/build.gradle.kts) and a Tools library it calls, plus the [Jsmints runner control](../fingerprint-dogfooding.md#reproduce-the-runner-comparison). Within each case vary only `-Xklib-relative-path-base` first. Record revisions, toolchain, build mode, commands, debugger settings and source availability. Keep version and targets fixed and disable the build cache.
- For each case exercise a known executable Kotlin line and a known stack frame. Confirm the source content, file and line against the checkout. Distinguish embedded source text, filesystem lookup and debugger path overrides. Check the local linked output and what the package actually ships. Record missing maps or lookup failures already present in the control separately from regressions caused by the option.
- Compare raw KLIBs, linked JS, maps and relevant packages across two fresh checkout locations with the option enabled. Check for embedded checkout roots. Distinguish changes caused by switching the option from changes caused by relocation. Preserve exact byte comparisons.
- If debugging regresses, probe the smallest producer-side remedy and repeat both the debugger and relocation checks. Report any added source disclosure, package size or consumer setup. If no remedy is verified, document the failing boundary and the limits of the evidence. Keep conclusions scoped to the exercised consumers and build modes.

## Outcome

[Debugger and relocation evidence](../fingerprint-dogfooding.md#debug-kotlin-across-checkouts) shows how both producers can preserve local Kotlin lookup and byte equality. Package debugging remains limited. Tools and Jsmints maintainers own adoption independently.

## Execution Log

- 2026-12-21 — Traced CLI and core NextWorkCard.kt and runner Main.kt from IR through Node Inspector. Relative paths survived linking without the base needed for filesystem lookup. Rebasing three maps restored checkout reads in both locations. Extracted packages already lacked maps or sources in the controls.
- Reviewed the comparison against the Gradle producers, package contents and paused frames. Limited the result to local production output and generated breakpoints. No build, test or warning changes.
