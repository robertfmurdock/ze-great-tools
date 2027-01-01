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

[TOOL-331](TOOL-331-prepare-v6-upgrade-guide.md) owns the [compatibility inventory](TOOL-331-prepare-v6-upgrade-guide.md#prior-evidence-and-decision-history) and finished upgrade guide. [TOOL-325](../work_completed/TOOL-325-verify-5x-delivery.md) confirms the 5.31.0 migration pins.

## Release evidence

The [6.0.0 release](https://github.com/robertfmurdock/ze-great-tools/releases/tag/6.0.0) at `d1a3fa93` selected all three CLIs, the Tools BOM and the five migration plugins at 6.0.0. Central, all five Portal statuses and npm reported success. Public reads on 2027-01-01 confirmed the BOM constraints, Portal marker dependencies, Central implementation POMs and JAR descriptors, and npm records for all three commands. These checks establish distribution. Use the tool handoffs below to check behavior.

## Possible default changes

Use the [Tagger evidence](TOOL-326-prepare-tagger-defaults.md#prior-evidence-and-decision-history) for push scope, provenance, conflict handling and Action behavior. The register links each approved change to its original cutover instructions.

### Fingerprint Maven inclusion

[Convention changes and coverage evidence](TOOL-328-prepare-fingerprint-defaults.md#prior-evidence-and-decision-history)

### Digger release tag verification

[Publisher cases, local fixtures and consumer evidence](TOOL-327-prepare-digger-default.md#prior-evidence-and-decision-history)

## Constraints and acceptance evidence

Use the approved register to check the released changes. Compare actual omitted behavior to the previously verified opt-in across affected adapters. Confirm preserved overrides, deferred paths and unrelated safeguards still work. Check the resulting diff for leftover warnings, stale defaults and accidental API removals. Keep shared coverage.

## Outcome and component map

2027-01-01 — The [upgrade guide](../../docs/upgrading-to-v6.md) and candidate register cover all eight changes and three retirements. Local Digger placed 6.0.0 at d1a3fa93 after 5.31.1 (66219a9d). The tag diff switches each convention in its owner and removes the corresponding migration trackers. The guide keeps the earlier warning advice for 5.x.

### Test walkthrough

Follow each linked register entry to its omission, override and refusal checks. The [release evidence](#release-evidence) connects those source checks to the distributed versions. The guide and preparation cards are closed together. Earlier handoffs below are historical.

See the [6.0.0 release evidence](#release-evidence) and [migration steps](../../docs/upgrading-to-v6.md).

## Execution log

- 2026-12-21 — The register separates removal candidates from possible default changes. RoB approved the TOOL-195 default switch for the next major. Delivery evidence is pending.
- 2026-12-21 — After reviewing TOOL-190, RoB approved enabling Digger release tag verification by default in the January 2027 major. Public Gradle and major candidate checks remain pending.
- 2026-12-21 — RoB assigned major transition checks and cleanup here so compatible incubation cards can close independently.
- 2026-12-21 — RoB clarified after TOOL-233 that Maven inclusion by default is approved for the January major. Candidate verification remains pending.
- 2026-12-22 — After reviewing TOOL-237, RoB approved selecting all subprojects for Maven by default in the January 2027 major. Explicit selections and production scope remain unchanged.
- 2026-12-30 — RoB narrowed this card to flipping the prepared defaults and deleting orphaned code. TOOL-325 through TOOL-331 own preparation. Earlier evidence and open decisions moved with their respective tools.
- 2026-12-30 — RoB approved all four additional defaults in the register with explicit opt-outs, the three listed retirements including Kotlin completion, and retaining Tagger core until it has a complete migration. These decisions authorize preparation. Activation awaits the major cutover.
- 2026-12-31 — RoB requested the candidate on `tool-156-v6` from `66219a9d`. Keep the patch on `main` for the first post-pause release. No v6 publication requested. The candidate switches all eight choices in the [guide](../../docs/upgrading-to-v6.md) and removes the three retired surfaces, their transition warnings and dedicated tests. The Gradle providers retain explicit values and the Maven producer follows the manifest convention.
- Focused tests caught the old all-tag push, local-only Digger reports, missing Maven inventory, inherited Maven subset, stale resource upload, unverified certificate bundle and ignored completion setting. Preserve explicit opt-outs, synthetic warning escalation, shared history cases and Digger JSON compatibility. Schema and skill checks cover the generated copies.
- 2027-01-01 — RoB authorized the v6 cutover and main push. The 5.31.1 tag and both main refs matched the candidate base, so the rebase preserved both signed commits. The migration pins now appear in the [upgrade guide](../../docs/upgrading-to-v6.md). See [release evidence](#release-evidence) for distribution checks.

**Independent review** — The Work Cards agent reviewed Fingerprint and Certifier (32 s) and Tagger and Digger (74 s). The Digger agent reviewed Work Cards (33 s). Token counts unavailable. The reviews prompted consolidation of two legacy Certifier cases and corrections to JSON responses, plugin setup versions and push diagnostics. The coordinator reviewed those follow-up edits and the combined diff. The later registry checks have not had a second review.
