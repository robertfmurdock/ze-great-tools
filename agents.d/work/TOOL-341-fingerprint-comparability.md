# TOOL-341 — Distinguish a changed release from an incompatible fingerprint

**Work card protocol: 8**

## Goal

Let a release workflow decide whether to release after a Fingerprint upgrade without parsing manifest diffs. [#437](https://github.com/robertfmurdock/ze-great-tools/issues/437) reports an unnecessary stable release. Preserve existing 6.x consumers and incubate the safer decision through a compatible entry point. Hand any default change to [TOOL-345](TOOL-345-release-upgrades.md).

## Flow

Run compareRelease against the previous release at its build version. Fingerprint determines whether the evidence is comparable, then compares all configured inputs. Give CI one documented decision for unchanged, changed or unable to compare. Stop an unresolved comparison before version selection and explain how to recover. Keep the producer version available for diagnosis.

## Constraints and acceptance evidence

- Establish the last comparable passing case and reproduce the [TestMints run](https://github.com/robertfmurdock/testmints/actions/runs/53213410319) at the workflow boundary. [FingerprintTask](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/FingerprintTask.kt) hashes pluginVersion. Check why the export path let absence of a match authorize release.
- A compatible tooling-only change skips release. A real change including a JS-only input advances it. Unknown semantics, corrupt evidence and missing history cannot silently choose either result. Distinguish an intentional first release. Exercise the actual shell handoff, including stale exports and nonzero exit handling.

### Tools dogfooding

Adopt the public comparison result in [Tools’ Build workflow](../../.github/workflows/main.yml). Replace the inference from continue-on-error, step outcome and FINGERPRINT_MATCHES_PREVIOUS with an explicit handoff to calculateVersion. Show the workflow diff and the policy still owned by Tools. Trace the actual handoff for a compatible upgrade, a genuine change and failed comparison. The last must stop before version selection even with a stale match. If callers must parse logs or duplicate compatibility rules, simplify the contract before closeout.

If Tools cannot use part of the API, document the concrete mismatch, show equivalent evidence from another consumer and assess whether changing Tools or simplifying the public API would remove the mismatch safely.

## Plan

1. Trace the aggregate inputs and existing exports. Compare a tool-owned compatibility rule with recomputing comparable evidence. Show who establishes compatibility and how a semantics change is detected. Avoid caller-maintained version lists and switches that ignore differences.
2. Deliver the compatible decision and a working CI example. Check historical baselines and unchanged callers. Document migration and the limits of existing --export-match.
3. Have another reviewer try to trigger a false release or suppress a real one through the example.

## Execution log

- 2027-01-01 — TestMints reports all 107 publications retained and npm unchanged. Matching publication reports alone cannot establish aggregate equality.
