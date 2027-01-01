# TOOL-328 — Prepare Maven coverage defaults for Fingerprint

**Work card protocol: 8**

## Goal

Let Gradle users preview the v6 digest, project coverage and strict selective input checks while keeping 5.x defaults. Follow the [preparation handoff](TOOL-156-january-major-removals.md#preparation-handoff).

## Flow

1. In 5.x [FingerprintPlugin](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/FingerprintPlugin.kt) defaults Maven selection to the production provider. [Generation](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationFingerprintsTask.kt) resolves local indexes and merges included manifests. Audit and comparison already consume the generator through its output provider.
2. On 5.x the aggregate omits the manifest and its producer. [Opt in to the standard manifest](../../tools/fingerprint-plugin/README.md#include-maven-files-in-the-aggregate-digest) and [select all Maven projects](../../tools/fingerprint-plugin/README.md#cover-a-bom-outside-the-production-list) to preview v6. Apply Fingerprint to every selected subproject under isolation. A changed BOM outside production then changes the digest without widening production diagnostics.
3. For root selective publication, `planSelectivePublication` and staging use the same `-PstrictSelectiveInputs` mode. On 5.x omission still skips the extra input scan. The graph-ready warning can stop staging before included uploads. An explicit true or false suppresses that warning. Ordinary publication, listing tasks, restoration and Central-only recovery bypass it.

## Constraints and acceptance evidence

Use the original cutover steps below to verify the released change.

- **Two Maven edits in TOOL-156.** In `createExtension` use `extension.publicationProjects.convention(emptySet())`. In `registerRootTasks` replace `warnOnOmittedPublicationManifest(task, project)` with `task.publicationManifest.convention(publications.flatMap { it.manifest })`. Registration already has the typed producer. Do not add a task dependency. Clearing or replacing the input must still remove the implicit producer.
- **Strict mode in TOOL-156.** In [RootSelectivePublication](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/RootSelectivePublication.kt), change the `StartParameter.strictSelectiveInputs()` fallback from `?: false` to `?: true` for both requests. Delete the omission-only graph callback and its warning. In [RootSelectivePublicationFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/RootSelectivePublicationFunctionalTest.kt) remove only the warning checks. Preserve the listing/staging sequence. Exercise a retained resource and generator template edit with omission and explicit true. Keep explicit false, same-mode checks, source guard and no-upload assertions. Callers freezing additional inputs can pass `-PstrictSelectiveInputs=false` consistently. Replan after changing mode.
- **Delete at cutover.** Remove that warning helper, the project-selection warning assignment in `registerPublicationFingerprints`, the now-unused `publicationProjectsUse` plumbing, `ConventionUse.kt`, `MajorDefaultWarnings.kt` and `MajorDefaultWarningsFunctionalTest.kt`. Keep the shared warning channel, task inputs, escalation tests and KLIB warnings.
- **Retain.** Keep `publicationManifest.unsetConvention()`, custom files and providers, `publicationProjects.set(includedProjects)`, explicit subsets, empty selection and publisher filters. Leave ordinary publication unchanged.
- **Switch expectations.** In [PublicationFingerprintFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/PublicationFingerprintFunctionalTest.kt) compare omission with explicit inclusion for the empty inventory. Keep the cleared run producer-free. In the early realization selection example pin production-only explicitly, check omitted projects against all and keep the old subset through explicit inheritance. Run the isolated BOM example with omitted defaults on the candidate and compare with the prepared explicit path.
- **Baseline.** Compare using the same version, target and plugin first. Check exact project rows and Maven inventory. On upgrading the plugin, establish a new trusted baseline with the intended coverage. Check unchanged replay and a covered edit before allowing snapshot override. The plugin version itself changes the digest.

## Outcome and component map

2027-01-01 — The [plugin](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/FingerprintPlugin.kt) wires the generated manifest by convention and selects all subprojects independently of production. Explicit subsets, custom manifests and clearing the convention remain supported. Selective staging defaults to strict.

### Test walkthrough

PublicationFingerprintFunctionalTest’s BOM outside production changes the digest with production unchanged. Clearing the inventory skips generation even when empty. [RootSelectivePublicationFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/RootSelectivePublicationFunctionalTest.kt) rejects a changed retained main resource before parallel uploads by default. Opting out requires replanning and keeps the source guard. Owners still declare custom inputs and establish their own baseline.

See the [6.0.0 release evidence](TOOL-156-january-major-removals.md#release-evidence) and [migration steps](../../docs/upgrading-to-v6.md).

**Independent review** — See [cutover reviews](TOOL-156-january-major-removals.md#execution-log) and the preparation reviews below. The coordinator reconciled the final tag diff and guide after fixes. No second registry inspection or independent review of this closeout text.

## Execution log

- Independent review of the Digger and Fingerprint changes (56 s total, tokens unavailable) confirmed lazy registration and suggested comparing production before and after the constraint edit. Added that comparison without a new Gradle request. All 117 Fingerprint functional cases passed in the combined run.

- 2026-12-30 — Maven inclusion and independent selection are approved.

- 2026-12-30 — Moved aggregate registration beside its typed producer. The warning and absent manifest still run in the same order. No new lookup, flag or task dependency. The existing TestKit BOM scenario now combines restricted production and all Maven projects under isolation. Widening production in the fixture failed the new owner check with an extra `:platform` row. Existing observations still distinguish ambiguous owners, filtered producers, comparison, Maven rows and a changed digest.
- 2026-12-30 — Existing BOM case 0.913 s in the December 28 report, 0.510 s on a warm focused rerun with an added check for identical production reports before and after the constraint edit. Startup and concurrent work varied, so no speedup inferred. The same three TestKit requests expose aggregate task dependencies and isolated project selection. A property-only check cannot observe either. The separate omission/clear scenario still requires no Maven tasks.
- 2026-12-30 — RoB approved strict selective inputs by default for v6 with an opt-out. Strict mode checks main resources, direct Copy sources for the JAR and producer-declared files at graph readiness. It catches stale retained inputs but adds file reads, can reject unreadable inputs and still needs owner declarations for other generators. Preserve explicit opt-out, receipt checks and ordinary publication. See [root selective tests](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/RootSelectivePublicationFunctionalTest.kt).

- 2026-12-30 — Planning with omission failed the warning assertion (expected one, got zero). Added the single root warning via FingerprintWarnings. A temporary assertion in the existing fixture set warningsAsErrors after registration and staged with parallel execution and continue. Escalation prevented all selective upload tasks and left repository bytes unchanged. The same plan then staged successfully with warnings allowed. Removed the temporary assertion. Permanent checks reuse the plan, listing, stage and explicit mode calls. Five targeted selective cases passed in 25.0 s including startup. No extra TestKit requests added. The documented selective workflow uses `--no-configuration-cache`. No new cache compatibility claim.
- 2027-01-01 — [TOOL-325](../work_completed/TOOL-325-verify-5x-delivery.md) confirmed the 5.31.0 migration pin.

## Prior evidence and decision history

- [TOOL-269](../work_completed/TOOL-269-selective-extra-inputs.md) — RoB initially favored strict checks by default within root selective publication with an explicit opt-out (2026-12-22). Carry the [local recipe](../../docs/fingerprint-plugin-bom.md#6-plan-and-stage-a-selective-update-locally) with `-PstrictSelectiveInputs=true` and producer `extra["selectivePublicationInputs"]` into v6 candidate verification. Repeat both stale edits with an unchanged caller, strict caller and explicit opt-out. Preserve receipt checks throughout and ordinary publication outside selective staging. Check the switch on candidate artifacts. Public plugin resolution pending.

[TOOL-233](../work_completed/TOOL-233-fingerprint-maven-convention.md) verified the [migration examples](../../tools/fingerprint-plugin/README.md#include-maven-files-in-the-aggregate-digest) with the 5.20.0 release JAR and Gradle 9.9.4 following [TOOL-232](../work_completed/TOOL-232-fingerprint-major-default.md)’s [two current-major choices](../selective-publication-ideas.md#january-maven-default).

**Approved for the January 2027 major release.** When Gradle callers omit `publicationManifest`, include the selected Maven inventory by default. Keep omission production-only throughout 5.x. The following checks govern release readiness.

1. Record shipped versions and verify both examples on supported Gradle versions. Check larger producer costs and rehearse real version changes separately from fixed-input parity. The plugin version contributes to the digest.
2. For TOOL-156 only, have [FingerprintPlugin](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/FingerprintPlugin.kt) install the standard manifest as a lazy aggregate convention before caller configuration. Retire only the implicit production-only default and its dedicated expectations. Preserve explicit overrides and production-only coverage. No API removal proposed.
3. On the major candidate compare omitted wiring with explicit inclusion, including empty and included-only inventories. Verify cleared and custom inputs, producer dependencies, labels, independent selections, lifecycle costs and staged evidence against TOOL-233. Defer on failed migration.
4. Deliver the upgrade diff showing when to drop the standard assignment, retain the opt-out or custom wiring, and establish a fresh trusted baseline before allowing a snapshot override.

**Maven project selection approved for January 2027.** In FingerprintPlugin replace the marked inherited convention with `publicationProjects.convention(emptySet())` only in TOOL-156. This selects all subprojects in each selected build even when production is restricted. Keep inheritance throughout 5.x. See [TOOL-237 evidence](../selective-publication-ideas.md#publication-project-selection). On 5.20.0 [try all or pin a subset](../../tools/fingerprint-plugin/README.md#cover-a-bom-outside-the-production-list) before upgrade. Pin the old rule with `publicationProjects.set(includedProjects)` where production determines the release.

On the candidate verify omitted selection against `publicationProjects.set(emptySet())` for standalone generation, audit and aggregation. Preserve explicit empty, subset and inherited providers, publisher name filters and production rows. Replay the BOM constraint and internal publisher cases and the Jsmints disabled variants. Check for newly scheduled producers, including under Isolated Projects. Require exact intended coverage, unchanged replay and no match export on covered edits. Separate plugin-version churn from membership changes. Rebaseline before trusting a match.
