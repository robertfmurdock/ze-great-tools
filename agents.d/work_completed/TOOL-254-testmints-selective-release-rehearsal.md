# TOOL-254 — Rehearse selective release across TestMints with grouped plugin constraints

**Work card protocol: 7**

## Goal

Can a TestMints release owner migrate from uniform publication and release either plugin independently while keeping the umbrella and generated requests correct? Publish a reproducible adoption walkthrough, costs and remaining gaps in the [selective publication notes](../selective-publication-ideas.md). RoB owns adoption in TestMints.

## Flow

1. Export a clean TestMints revision to a disposable directory. Record the revision, targets and existing declarations. Capture a verified uniform baseline for the full composite using the packaged Fingerprint plugin and local destinations.
2. Follow the [producer pattern](../selective-publication-ideas.md#declaring-generated-requests-from-scratch) for Action Mint and Mint Logs. Feed both templates from their own grouped constraints using explicit `publicationDependency` assignments. Keep the shared umbrella. Include all library publications, implementations and markers. Account separately for any advances caused by migration itself.
3. From a clean checkout use the [supported root workflow](../../docs/fingerprint-plugin-bom.md#run-the-composite-release-from-a-clean-checkout) available when played. Plan, stage and deliver each change. Carry the resulting record and proof into the next run. Let Fingerprint derive the assignments throughout.
4. A release owner follows each marker through the delivered metadata. An independent build applies both IDs and resolves their requests. An umbrella consumer checks the mixed release.

## Constraints and acceptance evidence

- Use local repositories and simulated hosted actions only. Leave the sibling checkout untouched. Record fixture substitutions, skipped gates and what they leave unverified. [TOOL-156](../work/TOOL-156-january-major-removals.md) owns major candidate verification.
- After migration, run the following sequence with a fresh candidate each time. Compare the exact planned and delivered Maven coordinates, versions and Portal requests with the expected dependencies, including target redirects. Distinguish producer tasks that rerun from releases that advance.

| Isolated edit | Expected result |
| --- | --- |
| JVM Action processor | Advance processor JVM and root, Action Mint implementation and marker, and umbrella. Retain the three main libraries and Mint Logs. |
| Mint Logs library | Advance affected library publications, Mint Logs implementation and marker, and umbrella. Retain Action Mint and its processor at the previous step's versions. |
| Unrelated library such as Minspy | Advance affected library publications and umbrella. Retain both plugin pairs with no Portal requests. |
| No change | Retain every coordinate with zero staging or destination uploads. |

- After migration and each changed release, [verify both contracts](../../docs/fingerprint-plugin-bom.md#5-verify-two-independent-contracts). Compare POM and Gradle metadata discovery with the release record. Without substitution or a consumer BOM, check exact JVM and JS library versions, JVM KSP generation and processor version, processor absence from JVM runtime, and Mint Logs JVM and JS test dependencies and JS hooks. Separately resolve both plugins and changed libraries through the umbrella. Compilation alone missed a stale processor in [TOOL-252](../work_completed/TOOL-252-generated-dependency-declarations.md).
- Show the full customer diff across settings, catalogs, roots, publications, conventions, task inputs, templates, plugin code and CI. Separate one-time setup, recurring edits and release commands from disposable verification work. Count top-level and nested Gradle requests and identify any manual handoffs.

## Outcome and evidence walkthrough

[Adoption walkthrough and customer changes](../selective-publication-ideas.md#releasing-the-two-plugins-independently). Both plugins released independently in the local composite. RoB retains the TestMints adoption decision. No change to TestMints or new delivery prerequisite for this local workflow.

1. **Uniform export** — [One-time changes](../selective-publication-ideas.md#one-time-changes) identify the revision, publication inventory and substitutions. The two included builds supplied 107 coordinates to verified capture without a dedicated Action platform.
2. **Migration** — The shared Copy convention consumes each plugin's constraint map. [Migration row](../selective-publication-ideas.md#planned-and-delivered-versions) separates the five initial advances from library edits.
3. **Clean releases** — [Stable loop](../selective-publication-ideas.md#stable-release-loop) passes the previous published tag to export and planning. Compared every plan row with the delivered record, stage and destination POM sets, proof hashes, target redirects and executed Portal tasks. Processor, Logs, Minspy and unchanged runs advanced 5, 13, 11 and 0 respectively. [Costs and limits](../selective-publication-ideas.md#cost-and-limits) include the partial staging retry.
4. **Consumer** — [Verification](../selective-publication-ideas.md#how-to-verify-the-result) follows the markers and compares both metadata paths. Four clean consumer builds checked exact requests separately from umbrella resolution. At 1.2.7 the three main libraries stayed at 1.2.3, KSP at 1.2.5 and Logs hooks at 1.2.6. A single compile or BOM-aligned consumer could hide drift.

## Execution log

- 2026-12-22 — RoB requested this rehearsal after TOOL-252. TOOL-249 ran the full composite with a dedicated Action Mint platform. TOOL-252 verified grouped constraints with supplied assignments. Whether a full planned release isolates both plugins with grouped constraints remains unverified.
- 2026-12-22 — Reused the af213ca export setup, restored original plugin sources and removed the extra platform before capture. The packaged comparison export delivered the same comparison version with a fresh digest on every step. Reviewed the fixture diff, Gradle task inputs, independent consumer assertions and delivery evidence against the walkthrough. No retained harness or supported API change. Hosted acceptance remains outside this rehearsal.
