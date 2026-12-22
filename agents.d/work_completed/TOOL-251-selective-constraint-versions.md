# TOOL-251 — Can Fingerprint apply a selective release plan to existing Gradle constraints?

**Work card protocol: 7**

## Goal

Help RoB decide whether producers that generate dependency requests from Gradle constraints can adopt selective staging without editing each declaration. Compare automatic assignment during opt-in staging with the existing `publicationDependency()` helper. Record the producer changes, safety limits and recommendation in the [selective publication notes](../selective-publication-ideas.md). RoB owns adoption.

## Flow

1. A producer declares four fixed `runtimeOnly` constraints at the plugin project's version. A template task reads their coordinates to generate the plugin's library and processor requests. The same constraints appear in published metadata.
2. The release owner [plans a processor-only update](../../docs/fingerprint-plugin-bom.md#6-plan-and-stage-a-selective-update-locally) across library and plugin builds. [Fingerprint reads constraints](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationReferences.kt) to propagate changes. Today [staging](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/StageSelectivePublication.kt) assigns project versions and exposes dependency assignments via the helper. The plugin's own version cannot describe all four dependencies.
3. Can staging apply the plan to the declared constraints before both template generation and publication capture their values? Trace the resulting marker through published metadata and separately exercise the plugin from a consumer.

## Constraints and acceptance evidence

- Compare the same producer and plan with unchanged declarations, explicit helper calls and a disposable automatic assignment probe. Show the build edits and any selection rules a producer must maintain. Separate one-time migration from recurring configuration and failure diagnosis.
- Use distinct retained library versions and advance the processor. Compare the plan with marker discovery through POMs and Gradle Module Metadata, then with JVM and JS library resolution and JVM KSP generation without composite substitution or a consumer BOM. Include child application after root `apply false`. Confirm the processor stays off JVM runtime. Check ordinary publication, planning and unchanged replay.
- Establish when Gradle observes each value. Probe early template configuration and a deliberate mismatch between published constraints and generated requests. Identify which check catches each failure.
- Determine whether inventory membership and version equality distinguish a release-managed constraint from an intentional pin. Probe an unrelated coordinate, a strict constraint and a missing assignment. Report where explicit selection or rejection is necessary to avoid silently changing producer policy.
- Keep the investigation local. No TestMints changes, hosted uploads, permanent probe or default change.

## Outcome

RoB adopted the [explicit helper policy](../context/TOOL_DESIGN.md#selective-publication-of-generated-dependency-requests) on 2026-12-22. The [producer example and evidence](../selective-publication-ideas.md#assigning-versions-to-existing-constraints) show the single loop edit. No new API, default change or TestMints migration.

### Evidence walkthrough

1. The [staging workflow](TOOL-242-stage-selective-plugin-update.md) supplied the processor-only plan. The helper and early listener each assigned versions before template configuration. Unchanged declarations failed staged reference verification.
2. [Marker discovery and consumer execution](../selective-publication-ideas.md#what-each-reader-saw) agreed for both early paths. Late mutation changed metadata after the template copied its strings. Only the standalone consumer exposed the missing libraries.
3. [Selection probes](../selective-publication-ideas.md#where-selection-fails) showed why the producer owns selection. Matching names and versions silently rewrote a pin and erased strictness. The helper diagnosed a missing assignment at declaration time.

## Execution log

- 2026-12-22 — Reviewing TestMints MINT-8 for [issue #706](https://github.com/robertfmurdock/testmints/issues/706) showed that its local fixture changes constraint versions as they are added. The generated plugin and staged metadata agreed on libraries 1.0, 1.1 and 1.2 and processor 1.5 for plugin 1.6. The fixture supplies the module list and versions itself. Whether Fingerprint can safely infer which declarations to change remains open.
- 2026-12-22 — [Local comparison](../selective-publication-ideas.md#what-each-reader-saw) used a processor edit, four advancing coordinates and 30 retained. Unchanged notation failed staged reference verification. The helper and an add-time listener produced identical plugin JARs and passed both consumer modes. Late assignment passed marker discovery but failed consumer resolution. Unchanged replay retained all 34.
- 2026-12-22 — [Selection limits](../selective-publication-ideas.md#where-selection-fails) make automatic inference unsafe. A same-version pin was indistinguishable and changing a strict requirement erased strictness. Advice is to use the helper once in the existing loop. No additional delivery proposed for this producer. Reviewed the disposable Gradle wiring, TestMints consumer assertions, negative controls and documentation together. No maintained probe, production or test changes.
- 2026-12-22 — RoB explicitly adopted the recommendation in conversation after reviewing the timing and pinning risks. Recorded it in Tool Design and applied it to the version assignment step of TOOL-252. The choice of declaration pattern there remains open.
