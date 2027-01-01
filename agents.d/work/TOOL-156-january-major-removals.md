# TOOL-156 — Activate prepared v6 defaults and delete orphaned paths

**Work card protocol: 8**

## Goal

At RoB's major release go-ahead, give upgrading callers the approved defaults with a small, predictable change. Flip the prepared choices, then delete only what became unused. Keep 5.x compatible until then.

## Flow

1. Before cutover, tool owners prepare the future behavior on 5.x and identify the exact default selection to change. Users can try it explicitly.
2. At cutover, change the prepared selections together. An unchanged caller gets the documented v6 behavior. Explicit settings keep their supported meaning.
3. Remove orphaned implementation, obsolete transition warnings and tests dedicated solely to retired behavior. Verify the result against the prepared guide and release through the normal process.

## Preparation handoff

Each tool card records the exact file and choice to change, old and new omitted behavior, explicit overrides, migration example, shipped evidence, RoB's decision, and precise deletion and retention lists. Show both paths work while **5.x omission still selects today's behavior**. Use existing selection points where possible. No date trigger, public feature flag or shared runtime switch is required.

Resolve unknowns on the preparation card. A retained item needs a reason and no cutover edit. If activation still requires designing behavior, wiring adapters, untangling dependencies or writing migration steps, return that work to the owning card. Use [ordinary verification](../context/TESTING.md#tests-and-temporary-experiments) and identify gaps for RoB before any optional rehearsal.

## Candidate register

- [TOOL-326](TOOL-326-prepare-tagger-defaults.md) — Move omitted push scope to requested, require release provenance and fail on tag conflict. Remove eager task version accessors. Keep `TaggerExtension.core` and read-only version queries.
- [TOOL-327](TOOL-327-prepare-digger-default.md) — Verify tags against the publisher by default. Delete only the Kotlin `Contribution.storyId` getter and dedicated test. Preserve JSON and local mode.
- [TOOL-328](TOOL-328-prepare-fingerprint-defaults.md) — Include the Maven manifest and select all subprojects independently. Use strict input checks by default within selective publication only.
- [TOOL-329](TOOL-329-prepare-certifier-decision.md) — Verify installation by default. Keep explicit false and its import path.
- [TOOL-330](TOOL-330-prepare-work-cards-migration.md) — Retire completion sorting including flags, settings, task property and Kotlin API. Preserve entered and field sorting and shared Git access.

No removal follows from deprecation alone. See the [original assessment inventory](../work_completed/TOOL-155-plan-january-major-release-assessments.md#inventory).

When deleting the temporary Gradle warning markers, remove the [TOOL-332 early-read cases](../work_completed/TOOL-332-finalized-migration-warnings.md#test-walkthrough) and 5.x warning advice in the four plugin READMEs. Keep the guide's migration advice for callers upgrading from 5.x and preserve unrelated warning escalation.

## Compatible additions

[TOOL-331](TOOL-331-prepare-v6-upgrade-guide.md) owns the [compatibility inventory](TOOL-331-prepare-v6-upgrade-guide.md#prior-evidence-and-decision-history) and finished upgrade guide. [TOOL-325](TOOL-325-verify-5x-delivery.md) tracks public 5.x migration versions.

## Possible default changes

Use the [Tagger evidence](TOOL-326-prepare-tagger-defaults.md#prior-evidence-and-decision-history) for push scope, provenance, conflict handling and Action behavior. Other proposals remain with their owners in the register.

### Fingerprint Maven inclusion

[Convention changes and coverage evidence](TOOL-328-prepare-fingerprint-defaults.md#prior-evidence-and-decision-history)

### Digger release tag verification

[Publisher cases, local fixtures and consumer evidence](TOOL-327-prepare-digger-default.md#prior-evidence-and-decision-history)

## Constraints and acceptance evidence

The January quota pause ending does not activate v6. Require a prepared, approved disposition for each change that ships. Compare actual omitted behavior to the previously verified opt-in across affected adapters. Confirm preserved overrides, deferred paths and unrelated safeguards still work. Check the resulting diff for leftover warnings, stale defaults and accidental API removals. Keep shared coverage.

## Plan

1. Await the prepared edits, migration evidence and RoB's cutover decision. Defer incomplete items explicitly. No default changes during preparation.
2. Flip the approved selections in one release change. Update omitted-setting expectations, then remove the listed orphans. Run affected checks and `./gradlew check -q --console=plain`. Compare results with the guide.
3. Have an independent reviewer match the diff to the approved list and verify retained callers before the major release. Include the prepared guide with the release.

## Execution log

- 2027-01-01 — RoB authorized the v6 cutover and main push. The 5.31.1 tag and both main refs matched the candidate base, so the rebase preserved both signed commits. The migration pins now appear in the [upgrade guide](../../docs/upgrading-to-v6.md). Verify the selected versions and public availability after distribution.

- 2026-12-21 — The register separates removal candidates from possible default changes. RoB approved the TOOL-195 default switch for the next major. Delivery evidence is pending.
- 2026-12-21 — After reviewing TOOL-190, RoB approved enabling Digger release tag verification by default in the January 2027 major. Public Gradle and major candidate checks remain pending.
- 2026-12-21 — RoB assigned major transition checks and cleanup here so compatible incubation cards can close independently.
- 2026-12-21 — RoB clarified after TOOL-233 that Maven inclusion by default is approved for the January major. Candidate verification remains pending.
- 2026-12-22 — After reviewing TOOL-237, RoB approved selecting all subprojects for Maven by default in the January 2027 major. Explicit selections and production scope remain unchanged.
- 2026-12-30 — RoB narrowed this card to flipping the prepared defaults and deleting orphaned code. TOOL-325 through TOOL-331 own preparation. Earlier evidence and open decisions moved with their respective tools.
- 2026-12-30 — RoB approved all four additional defaults in the register with explicit opt-outs, the three listed retirements including Kotlin completion, and retaining Tagger core until it has a complete migration. These decisions authorize preparation. Activation awaits the major cutover.
- 2026-12-31 — RoB requested the candidate on `tool-156-v6` from `66219a9d`. Keep the patch on `main` for the first post-pause release. No v6 publication requested. The candidate switches all eight choices in the [guide](../../docs/upgrading-to-v6.md) and removes the three retired surfaces, their transition warnings and dedicated tests. The Gradle providers retain explicit values and the Maven producer follows the manifest convention.
- Focused tests caught the old all-tag push, local-only Digger reports, missing Maven inventory, inherited Maven subset, stale resource upload, unverified certificate bundle and ignored completion setting. Preserve explicit opt-outs, synthetic warning escalation, shared history cases and Digger JSON compatibility. Schema and skill checks cover the generated copies.

**Independent review** — The Work Cards agent reviewed Fingerprint and Certifier (32 s) and Tagger and Digger (74 s). The Digger agent reviewed Work Cards (33 s). Token counts unavailable. The reviews prompted consolidation of two legacy Certifier cases and corrections to JSON responses, plugin setup versions and push diagnostics. The coordinator reviewed those follow-up edits and the combined diff. Public release evidence remains open.

## After 5.x delivery

1. Confirm the stable Build run and registry resolution through [TOOL-325](TOOL-325-verify-5x-delivery.md). Resolve any partial delivery before moving the candidate. Update the verified migration pins through [TOOL-331](TOOL-331-prepare-v6-upgrade-guide.md).
2. Fetch the released tag and main branch. Check that the released commit is on main. Rebase the candidate onto the updated main if it advanced, preserving Codex signing and attribution. A release tag on the unchanged base needs no rewrite.
3. Recheck the guide, run the full check on the integrated tree and confirm the release plan selects rebuilt adapters, including the CLI used by the Action. Keep merging and publishing separate from branch preparation.
