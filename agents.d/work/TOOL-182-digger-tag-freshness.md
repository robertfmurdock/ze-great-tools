# TOOL-182 — Let Digger callers require up-to-date release tags

**Work card protocol: 6**

## Goal

Protect release credit in current and all reports. RoB supports an opt-in requirement this major and enabling it by default next major. [TOOL-181](../work_completed/TOOL-181-digger-missing-release-tags.md) demonstrated silent misattribution with full history. Its manual workflow advice is superseded. Scope is Digger. Tagger's baseline checks do not establish remote freshness.

## Flow

Current and all contribution reports:

1. An analyst enables the requirement with `--require-fresh-tags` or `requireFreshTags` in the target repository’s `.digger` or Gradle extension. Flags (including `--no-require-fresh-tags`) and extension values override file settings. This major, preserve existing local behavior for callers who omit the setting. Next major, omission enables verification.
2. Before producing credits, shared Digger logic compares local tags with a trusted publisher's advertised refs via the Git adapter. Use the report's tag pattern. Use the sole configured remote or select one explicitly with `--tag-remote` / `tagRemote`. Compare whole matching names and unpeeled object IDs. Keep verification read-only.
3. When enabled, return ordinary data only on agreement. Fail distinctly for discrepancies and inability to verify, including offline operation. Preserve machine-readable failure handling and fail Gradle before writing or exporting new credits. Explain how to inspect conflicts, restore missing tags and rerun.

## Constraints and acceptance evidence

- Replay TOOL-181's fixed-HEAD case through current and all. Missing v1 previously yielded successful v2 credit for both authors because the depth check had no evidence about tags. A shared report scenario must reject this with checking enabled and recover the correct rows after restoring v1 alone.
- Exercise matching inventories, genuinely untagged repositories, excluded tags, local-only matching refs, moved or reannotated tags, conflicting remotes and unavailable publishers. Distinguish tag object disagreement from proven credit changes. State what agreement cannot establish about shallow history, hidden refs and concurrent changes.
- Verify CLI settings precedence, exit and JSON behavior, Gradle task and extension behavior, and no remote access by default this major. Use local bare remotes for deterministic evidence. Address credential prompts, timeouts and repeated remote calls before enabling by default.

## Plan

1. Before changing defaults, bound remote waits across platforms, verify noninteractive authentication and assess repeated calls across reports.
2. At the next major boundary, enable verification by default across adapters ([major]). Decide whether any concrete caller needs an opt-out and how that caller establishes trustworthy boundaries. Document and test how existing settings migrate, especially an explicit false value.

## Execution log

- 2026-12-20 — RoB prioritized attribution integrity and proposed the staged default. A successful report can silently assign earlier work to the wrong release. Requiring analysts to supply both boundaries assumes they already know what may be missing.
- 2026-12-20 — RoB questioned demand for offline reports. We identified no concrete caller. Compatibility explains the current default. Whether to support a permanent opt-out remains open.
- 2026-12-20 — Opt-in slice. GitAdapter reads ordered local boundaries and object IDs together. DiggerCore checks them against one read-only advertisement per enabled report. Mismatch blocks credit even when a reannotation leaves the commit unchanged. CLI JSON distinguishes TAG_MISMATCH from TAG_VERIFICATION_FAILED. The shared missingRelease scenarios restore only v1 at fixed HEAD and check exact credits. TestKit also exercises both exports with an unavailable publisher. The Digger guide covers recovery and limits. Local bare remotes establish behavior, not network latency or helper interaction. Git terminal prompts are disabled, but external helpers and SSH can still wait. No cross-report cache or process deadline this slice.
