# TOOL-262 — Preserve source lookup across checkout paths

**Work card protocol: 7**

## Goal

The TestMints Kotlin convention maintainer owns reproducible KLIBs with usable debugging across ordinary checkout paths. Release owners must be able to change runners without pinning the absolute source root.

## Flow

Publish at A, resolve the Maven dependency and its sources at B with A unavailable. Step from a consumer test into published TestMints code. Compare both aggregate and inventories after the same producer configuration. Deliver a JVM processor change and run the mixed consumer at B.

## Constraints and acceptance evidence

Require source lookup in the published dependency, including when the consumer has no producer checkout. Cover JS and Wasm source maps and Native debugger source lookup against the intended source lines on supported hosts, including inline code. Require identical unchanged bytes without cache, zero uploads, five processor advances and Action alone on Portal. Repeat with ordinary cache reuse. Account for the initial 105 advances against the old record.

## Outcome

RoB approved the compiler change and the opt-in debugger command in TestMints. Delivered locally in TestMints MINT-11, signed commit `5c13725afdcc9f0c34f3b3184c0983a692921834`. Its README section “Debug a published dependency” explains the consumer command. No release or push. [TOOL-261](../work_completed/TOOL-261-selective-js-packaging.md) owns broad migration delivery.

## Component map

1. TestMints `platforms.gradle.kts` passes the included build root to the main JS, Wasm and Native compilation tasks. The KLIB retains the module directory. JVM and test compiler settings stay unchanged.
2. In the consumer, `gradle/debug-testmints.gradle` registers `debugTestMints`. The opt-in Wasm test link retains unavailable source mappings. Gradle reselects published sources from each target's test classpath. The task lays them out beside copied Node executables or under the host debugger working directory. [Source lookup](../selective-publication-ideas.md#one-off-debugging-from-a-consumer-test) requires no producer checkout.
3. The existing [release loop](../selective-publication-ideas.md#portable-testmints-replay) compares real files and passes the selected versions to the mixed consumer. No changes to hashing or release policy.

## Evidence walkthrough

- All eight Standard KLIBs originally named the checkout. With the integrated convention, two uncached builds at different roots produced byte-identical archives. TestMints JDK 21 root check passed.
- The [published dependency control](../selective-publication-ideas.md#debug-a-published-testmints-dependency) failed to locate the source with only a producer change. In the independent rehearsal, FailureTest.messageIdentifiesTheFailedPhase captures a throwing callback and asserts the exact compound message. A passing assertion alone cannot prove source lookup. Node Inspector and the emitted maps resolved the inline callback and message, including after six cache hits. JS paused on the caller for the call itself. macOS arm64 LLDB resolved the inline frame in the test and listed both statements. Live LLDB launch stalled. No other Native host tested.
- Independent compatibility review identified a mixed-target failure. A JS and Wasm project using Standard only in wasmJsTest failed on the empty JS selection. After the fix it prepared Wasm. A project with no TestMints dependency still failed explicitly. Review covered the combined convention, consumer command, documentation, evidence and links. No new Tools build tasks or permanent test harness.
- First migration advanced 105 with temporary package dependencies. Both subsequent unchanged runs retained 107 and executed zero uploads. Both JVM processor edits advanced five, selected Action alone on simulated Portal and passed verifyMixed. These are local simulations.

## Execution log

- 2026-12-22 — RoB approved checkout portability in [TOOL-256](../work_completed/TOOL-256-selective-checkout-relocation.md) after the [two-path TestMints rehearsal](../selective-publication-ideas.md#fresh-runners-and-checkout-paths). Compiler selection remains open.
- 2026-12-22 — [Local replay and debugging evidence](../selective-publication-ideas.md#portable-testmints-replay). Relative libraries base migrated 105 with temporary package dependencies and retry. After moving the producer away, unchanged retained 107 with zero uploads. The processor branch delivered five and Action alone, and both mixed consumers passed. Both scenarios matched with and without build cache. Node resolved JS and Wasm source lines including inline code with consumer settings. macOS arm64 LLDB resolved breakpoints and read both statements, live launch stalled. No other Native host exercised. No producer default changed.
- 2026-12-22 — RoB confirmed that stepping into published TestMints code matters and agreed to investigate avoiding consumer build changes. JS map reads and LLDB source listings worked with manual source mapping. Wasm required a consumer linker flag in the probe. No fallback approved.
- 2026-12-22 — RoB accepted verifying an opt-in debug command with unchanged consumer build files. The absolute-path control also lost Wasm mappings once its checkout disappeared. Producer-only flag left the KLIB identical. The [consumer test rehearsal](../selective-publication-ideas.md#one-off-debugging-from-a-consumer-test) recovered published sources for JS, Wasm and macOS arm64 with cache reuse. A subsequent ordinary build reverted to default mappings. Native live launch remains unverified.
- 2026-12-22 — RoB explicitly authorized integration in TestMints. MINT-11 delivered the convention and reusable debug init script. The source lookup requirement is met on the exercised host. TOOL-261 remains separate.
