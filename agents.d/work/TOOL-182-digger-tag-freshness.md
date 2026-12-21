# TOOL-182 — Let Digger callers require up-to-date release tags

**Work card protocol: 6**

## Goal

Protect release credit in current and all reports. RoB supports an opt-in requirement this major and enabling it by default next major. [TOOL-181](../work_completed/TOOL-181-digger-missing-release-tags.md) demonstrated silent misattribution with full history. Its manual workflow advice is superseded. Scope is Digger. Tagger's baseline checks do not establish remote freshness.

## Flow

Proposed contract, with remote selection and mismatch policy to settle during design:

1. An analyst enables the requirement through a CLI flag or target repository's `.digger` (flag wins), or through Gradle. This major, preserve existing local behavior for callers who omit the setting. Next major, omission enables verification.
2. Before producing credits, shared Digger logic compares local tags with a trusted publisher's advertised refs via the Git adapter. Use the report's tag pattern. Establish which publisher to trust without silently choosing among conflicting remotes. Keep verification read-only.
3. When enabled, return ordinary data only on agreement. Fail distinctly for discrepancies and inability to verify, including offline operation. Preserve machine-readable failure handling and fail Gradle before writing or exporting new credits. Explain how to inspect conflicts, restore missing tags and rerun.

## Constraints and acceptance evidence

- Replay TOOL-181's fixed-HEAD case through current and all. Missing v1 previously yielded successful v2 credit for both authors because the depth check had no evidence about tags. A shared report scenario must reject this with checking enabled and recover the correct rows after restoring v1 alone.
- Exercise matching inventories, genuinely untagged repositories, excluded tags, local-only matching refs, moved or reannotated tags, conflicting remotes and unavailable publishers. Distinguish tag object disagreement from proven credit changes. State what agreement cannot establish about shallow history, hidden refs and concurrent changes.
- Verify CLI settings precedence, exit and JSON behavior, Gradle task and extension behavior, and no remote access by default this major. Use local bare remotes for deterministic evidence. Address credential prompts, timeouts and repeated remote calls before enabling by default.

## Plan

1. Define publisher selection, comparison rules and failure diagnostics. Deliver opt-in verification across supported adapters with recovery and migration guidance together ([minor]).
2. At the next major boundary, enable verification by default across adapters ([major]). Decide whether any concrete caller needs an opt-out and how that caller establishes trustworthy boundaries. Document and test how existing settings migrate, especially an explicit false value.

## Execution log

- 2026-12-20 — RoB prioritized attribution integrity and proposed the staged default. A successful report can silently assign earlier work to the wrong release. Requiring analysts to supply both boundaries assumes they already know what may be missing.
- 2026-12-20 — RoB questioned demand for offline reports. We identified no concrete caller. Compatibility explains the current default. Whether to support a permanent opt-out remains open.
