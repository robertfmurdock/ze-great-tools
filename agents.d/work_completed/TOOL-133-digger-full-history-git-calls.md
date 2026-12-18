# TOOL-133 — Reduce Git invocations for Digger’s full contribution history

**Work card protocol: 5**

## Goal

Determine whether Digger can calculate every contribution range from the commit graph it already reads. Aim for one tag listing and one Git log regardless of tag count. Keep the change in shared Digger core only if it preserves results and delivers a repeatable speedup across native, Node and JVM. Leave current contribution calculation, process launching and release wiring unchanged.

## Flow

1. A user runs `digger all-contribution-data . --format=json`. [DiggerCore.allContributionData](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/DiggerCore.kt) filters tags by the configured regex and reads the full log from HEAD. [GitAdapter](../../tools/git-adapter/src/commonMain/kotlin/com/zegreatrob/tools/adapter/git/GitAdapter.kt) already parses each commit’s parent IDs.
2. [allContributionCommits](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/AllContributionCommits.kt) keeps the first tag per reachable commit. Today it asks Git for the commits since the newest tag, between successive tags and through the oldest tag. It drops empty ranges. With no eligible tags it follows [first parents](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/AlwaysLeftParent.kt).
3. The temporary probe derived membership in memory and retained full-log order. For `git log ^A B`, include commits reachable from B except those reachable from A. Adjacent tags can be on different branches, so slicing the full log at tag positions can give the wrong answer. The ordering check below ruled out that substitution.
4. DiggerCore passes each range to MessageDigger and attaches the label, tag name and date. The CLI emits the same ordered contribution JSON. The Gradle plugin consumes the shared core on JVM.

## Constraints and acceptance evidence

- Use the existing Git range calls as the reference. Compare ordered commit IDs per tag before aggregation and complete contribution output afterward. Cover linear history, merges with interleaved dates, tags on divergent branches, multiple tags on one commit, unreachable and regex-excluded tags, HEAD at and beyond a tag, empty ranges and no eligible tags.
- Hold commits fixed while varying eligible tag count. Count Git invocations in separate untimed `digger --show-commands all-contribution-data . --format=json` runs. Require a count independent of tag count. Check that removing processes does not introduce a full graph copy per tag.
- Compare original and candidate builds on this repository and a larger merge-heavy history. Record revisions, refs, commit and tag counts, Git executable and build version. Rotate fresh CLI processes after warm-ups. Report medians, spread and peak memory per runtime. Check a small history for regressions and compare the Gradle full-history report for parity.
- Keep the candidate only if results match, full-history gains consistently exceed run-to-run variation and memory growth is acceptable on the larger history. Otherwise retain the existing implementation and record the counterexample or limiting cost. Keep one-off probes outside tracked source per [tooling lifetime](../context/TOOLING_LIFETIME.md).

## Outcome

Keep Git’s range logs. The graph supplies membership, but Digger lacks the committer timestamps needed to reconstruct Git’s order when a range starts at a different merge. The two-call proposal failed the correctness gate.

## Execution log

- 2026-12-18 — [TOOL-131](../work_completed/TOOL-131-native-git-subprocess-overhead.md#measurement) reduced native median full-history time from 4,896 to 4,044 ms. The trace still showed 619 Git calls for 1,539 commits and 623 tags, including 617 range logs. This investigation targets those repeated traversals across runtimes. The two-call target remains unproven.
- 2026-12-18 — Reproduced 619 commands after TOOL-131. A temporary Git wrapper substituted the proposed ordered records for range responses so the real CLI and aggregation code could compare complete results. The merge below changed two fields on all three runtimes. Stopped before changing shared core.

## Measurement

Local macOS ARM64, HEAD `44552cfddac47e9d52648e7c1a44d08613323964`, 1,541 commits, 623 tags, latest `5.8.0` at `b6816315`, Git 2.56.1 at `/opt/homebrew/bin/git`, local Gradle builds with `-PnativeCli -Pversion=5.8.1`. Untimed native traces with tag patterns `NONE`, `5[.]8[.]0` and `.*` gave 2, 4 and 619 commands respectively. The last included 617 range logs.

Baseline with all tags, one warm-up then three timed fresh processes each in rotating order. All stdout matched the native trace run byte for byte. Peak RSS is the largest CLI process value from wait4, not combined memory with Git.

| Runtime | Median ms (min–max) | Peak MiB |
| --- | ---: | ---: |
| Native release | 3968 (3913–4150) | 68.5 |
| Node production | 4026 (4022–4096) | 92.6 |
| JVM distribution | 5820 (5387–6025) | 141.0 |

## Closeout review

**Question and evidence source.** Can full-log order stand in for range order? In temporary repositories, use the following parent lists as Git grafts with IDs expanded from this checkout. Set HEAD to H and annotate B as v1. L and R are roots. The wrapper walked parent IDs from each endpoint, subtracted the excluded ancestry and emitted surviving records in HEAD order.

| Commit | Parents in order |
| --- | --- |
| H 44552cfd | X B |
| X f1d8c897 | L |
| B fbb52fb0 | R L |
| L b639244b | |
| R 1d6694e8 | |

**Measurement and finding.** HEAD yields H X B L R. X introduces L before B introduces R. Both have committer time 1797604831. Starting at B instead gives B R L, while filtering gives B L R. [Contribution](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/Contribution.kt) takes the last record as firstCommit. Comparing complete parsed JSON on native, Node and JVM found only these differences for v1.

| Field | Git | Filtered |
| --- | --- | --- |
| firstCommit (abbreviated) | b639244b | 1d6694e8 |
| firstCommitDateTime (UTC, 2026-12-18) | 14:24:42 | 14:11:46 |

[GitAdapter](../../tools/git-adapter/src/commonMain/kotlin/com/zegreatrob/tools/adapter/git/GitAdapter.kt) reads author time (%aI), which ranks L ahead of R even in the tie. Always following parent order also fails. Replace R with the older 0e478c0b and Git gives B L R despite the same parent positions and relative HEAD and author ordering. Complete JSON matched the filter on all three runtimes for this control.

Native controls on that graph and a linear H → X → B matched ordered ranges and JSON. Tags in descending date order were excluded on B, unreachable v5, v4 on H, v3 and v2 on X, v1 on B. Pattern `v.*` dropped the empty HEAD range and kept v3 over v2. Pattern `v[123]` left an untagged contribution above X. X and B diverge on the merge graph. Pattern `none` retained the existing three-commit first-parent fallback.

**Decision.** Whole-change review traced tag selection, range ordering and aggregation through the unchanged components in Flow. A new traversal would need additional adapter data and Git-compatible tie handling. The wrapper tested semantics only. No candidate qualified for process-count, allocation, larger-history, small-history timing or Gradle parity comparisons. No performance gain claimed. Only this card changed.
