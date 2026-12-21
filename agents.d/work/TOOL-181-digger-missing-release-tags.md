# TOOL-181 — Investigate whether Digger can detect missing release tags

**Work card protocol: 6**

## Goal

Help release analysts avoid assigning earlier work to the wrong release. Can Digger tell when missing local tags change the contribution window, even with full commit history? [TOOL-167](../work_completed/TOOL-167-digger-shallow-history.md) detects shallow history only.

Recommend whether to check release boundaries, what evidence to use and when to check. RoB owns adoption. Network access is an option, including during ordinary reports. This card covers investigation only.

## Flow

1. An analyst runs `digger current-contribution-data . --format=json` or `all-contribution-data` to assign credit. [DiggerCore](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/DiggerCore.kt) selects boundaries from local tags matching the configured pattern. Git can return a successful log over a wider range than intended.
2. Compare what local Git settings, an analyst’s expected release refs and a remote tag listing can establish about that range. Show the evidence a CLI or Gradle caller would see and how they could verify or recover the intended window.

## Constraints and acceptance evidence

- Hold HEAD and history fixed in a fixture with two annotated releases and distinct story IDs and authors. Compare complete tags, a clone with `--no-tags` and a checkout missing only the previous release tag. Check current and all against explicit Git ranges. Show which credits move and whether restoring tags alone reverses the change.
- Use a genuinely untagged project and a missing tag excluded by the configured pattern as controls. Distinguish a changed report from a difference in ref inventory. Test whether a local configuration hint survives an explicit tag fetch.
- Compare `git ls-remote --tags --refs <remote>` with local refs. Probe a moved tag, conflicting remotes and an unavailable remote. Explain how to choose a trusted source and distinguish uncertainty from confirmed absence. A local bare remote suffices for correctness. Label any limits on latency or authentication evidence.
- Weigh missed cases, false alarms, network cost, credential prompts and recovery effort. Compare automatic checking, an explicit check and the [manual workflow](TOOL-166-digger-release-example.md) under the same criteria. Explain what should happen to report success and machine-readable output when evidence is unavailable.

## Plan

1. Reproduce the wrong window with just one missing tag and trace the affected credits through both reports.
2. Compare the checks and controls above. Give RoB a recommendation, its limits and the smallest useful follow-up, if any.

## Execution log

- 2026-12-20 — At `7523f823` the local JVM current report counted 10 commits with tags and 1,654 in a full `git clone --no-tags --no-hardlinks` of the same checkout. Both ended at the same HEAD and succeeded without warnings. The clone reported `false` for `git rev-parse --is-shallow-repository`. Its local origin advertised 632 tags. This establishes the effect of omitting all tags. The single missing boundary remains to be tested.
