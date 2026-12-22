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

## Plan

1. Reproduce the MINT-8 pattern in a disposable producer using the [TOOL-242 staging workflow](../work_completed/TOOL-242-stage-selective-plugin-update.md). Remove the fixture's manual constraint overrides and trace the first mismatch against the helper control.
2. Try the narrowest Gradle configuration hook that can reach both readers. Compare safety, adoption effort and diagnostics. If automatic selection is ambiguous, evaluate the smallest explicit opt-in against keeping the helper.
3. Publish the findings in the design notes. If warranted, propose a separate delivery card for a supported current-major integration.

## Execution log

- 2026-12-22 — Reviewing TestMints MINT-8 for [issue #706](https://github.com/robertfmurdock/testmints/issues/706) showed that its local fixture changes constraint versions as they are added. The generated plugin and staged metadata agreed on libraries 1.0, 1.1 and 1.2 and processor 1.5 for plugin 1.6. The fixture supplies the module list and versions itself. Whether Fingerprint can safely infer which declarations to change remains open.
