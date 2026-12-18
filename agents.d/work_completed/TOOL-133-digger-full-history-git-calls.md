# TOOL-133 — Reduce Git invocations for Digger’s full contribution history

**Work card protocol: 5**

## Goal

Reuse the full log for ranges whose membership and order are provable. Aim for one tag listing and one Git log on linear histories with tags in ancestry order. Permit extra logs for ranges whose exact order or membership is uncertain. Keep the change in shared Digger core only if it preserves results and delivers a repeatable speedup across native, Node and JVM. Leave current contribution calculation, process launching and release wiring unchanged.

## Flow

1. A user runs `digger all-contribution-data . --format=json`. [DiggerCore.allContributionData](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/DiggerCore.kt) filters tags by the configured regex and reads the full log from HEAD. [GitAdapter](../../tools/git-adapter/src/commonMain/kotlin/com/zegreatrob/tools/adapter/git/GitAdapter.kt) already parses each commit’s parent IDs.
2. [allContributionCommits](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/AllContributionCommits.kt) keeps the first tag per reachable commit. A single commit index serves both reachability and parent lookup. With no eligible tags it follows [first parents](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/AlwaysLeftParent.kt).
3. For HEAD and each tag in tagger order, linearRange follows single parents up to the next tag (exclusive), or through the root for the oldest tag. A merge before the boundary, missing parent or wrong root delegates the entire range to gitRange. The fallback uses resolved IDs from the full log. Empty ranges drop out.
4. DiggerCore passes each list directly to MessageDigger and attaches the label, tag name and date. The CLI emits ordered contribution JSON. The Gradle plugin consumes the same core on JVM.

## Constraints and acceptance evidence

- Use the existing Git range calls as the reference. Compare ordered commit IDs per tag before aggregation and complete contribution output afterward. Cover linear history, merges with interleaved dates, tags on divergent branches, multiple tags on one commit, unreachable and regex-excluded tags, HEAD at and beyond a tag, empty ranges and no eligible tags.
- Hold commits fixed while varying eligible tag count. Count Git invocations in separate untimed `digger --show-commands all-contribution-data . --format=json` runs. Require a count independent of tag count on linear histories with tags in ancestry order. Check that removing processes does not introduce a full graph copy per tag.
- Compare original and candidate builds on this repository and a larger merge-heavy history. Record revisions, refs, commit and tag counts, Git executable and build version. Rotate fresh CLI processes after warm-ups. Report medians, spread and peak memory per runtime. Check a small history for regressions and compare the Gradle full-history report for parity.
- Keep the candidate only if results match, full-history gains consistently exceed run-to-run variation and memory growth is acceptable on the larger history. Otherwise retain the existing implementation and record the counterexample or limiting cost. Keep one-off probes outside tracked source per [tooling lifetime](../context/TOOLING_LIFETIME.md).

## Outcome

Adopt the shared index and single-parent shortcut. Keep Git for uncertain ranges. Reconstructing arbitrary merge order from the existing log failed the first investigation below.

## Execution log

- 2026-12-18 — [TOOL-131](../work_completed/TOOL-131-native-git-subprocess-overhead.md#measurement) reduced native median full-history time from 4,896 to 4,044 ms. The trace still showed 619 Git calls for 1,539 commits and 623 tags, including 617 range logs. This investigation targets those repeated traversals across runtimes. The two-call target remains unproven.
- 2026-12-18 — Reproduced 619 commands after TOOL-131. A temporary Git wrapper substituted the proposed ordered records for range responses so the real CLI and aggregation code could compare complete results. The merge below changed two fields on all three runtimes. Stopped before changing shared core.
- 2026-12-18 — Reopened at maintainer request to try multiple optimizations. At 862bb54e, 616 of 617 ranges follow a single-parent chain to the boundary. This permits a narrower shortcut without reconstructing merge ordering.

- 2026-12-18 — The CLI fixture sent a global flag to a subcommand. Its error mentioned Git, satisfying the old substring check without writing data. Exercising the root CLI exposed four commands on the tagged example. The shared test now requires the two correct segments and exactly one tag listing and log.
- 2026-12-18 — Adopted the shortcut after parity checks and timing. No persistent cache, concurrent subprocesses or additional Git metadata needed.

## Initial measurement

Local macOS ARM64, HEAD `44552cfddac47e9d52648e7c1a44d08613323964`, 1,541 commits, 623 tags, latest `5.8.0` at `b6816315`, Git 2.56.1 at `/opt/homebrew/bin/git`, local Gradle builds with `-PnativeCli -Pversion=5.8.1`. Untimed native traces with tag patterns `NONE`, `5[.]8[.]0` and `.*` gave 2, 4 and 619 commands respectively. The last included 617 range logs.

Baseline with all tags, one warm-up then three timed fresh processes each in rotating order. All stdout matched the native trace run byte for byte. Peak RSS is the largest CLI process value from wait4, not combined memory with Git.

| Runtime | Median ms (min–max) | Peak MiB |
| --- | ---: | ---: |
| Native release | 3968 (3913–4150) | 68.5 |
| Node production | 4026 (4022–4096) | 92.6 |
| JVM distribution | 5820 (5387–6025) | 141.0 |

## Rejected full-log filtering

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

**Decision.** Whole-change review traced tag selection, range ordering and aggregation through the unchanged components in Flow. A new traversal would need additional adapter data and Git-compatible tie handling. The wrapper tested semantics only. No candidate qualified for process-count, allocation, larger-history, small-history timing or Gradle parity comparisons. No performance gain claimed. This initial investigation changed only the card.

## Expanded comparison

At `862bb54e97d3fb5889bcdca7ef806ca7184615e3` before and after the core edits, same Git, host and 5.8.1 fixture builds as above. Tools had 1,542 commits, one merge and 623 tags. Coupling HEAD `b83122c91be7a2987b34d03220a47fe5e45175d7` had 9,483 commits, 152 merges and 4,365 tags. Selected 437 with `--tag-regex=.*0` across that history. Small used the five-commit tie above.

Fresh processes in rotating runtime order, one warm-up then three observations per build. Median wall ms [min–max] and maximum timed CLI RSS in MiB. Original ran first and some original observations overlapped builds. Treat these as local comparisons of the combined changes.

| History | Runtime | Original | Candidate | RSS before → after |
| --- | --- | --- | --- | --- |
| Tools | Native | 4281 [4079–4640] | 138 [136–145] | 70.3 → 25.3 |
| Tools | Node | 4269 [4189–4359] | 229 [223–239] | 91.7 → 90.9 |
| Tools | JVM | 6094 [5508–6210] | 540 [531–558] | 132.1 → 103.2 |
| Large | Native | 5259 [4536–5477] | 1296 [1248–1313] | 104.5 → 61.6 |
| Large | Node | 3735 [3689–4382] | 590 [569–598] | 161.8 → 125.3 |
| Large | JVM | 5893 [5064–6574] | 1062 [1049–1108] | 169.0 → 154.8 |
| Small | Native | 34 [34–36] | 37 [34–40] | 13.0 → 13.1 |
| Small | Node | 147 [145–152] | 151 [145–157] | 68.0 → 68.1 |
| Small | JVM | 377 [372–431] | 386 [370–386] | 88.4 → 87.5 |

A separate alternating comparison used a warm-up and ten more small pairs. Native medians were 32.5 → 32.6 ms, Node 138.9 → 139.6 and JVM 357.0 → 356.4. No consistent small-history regression. Both versions made four Git calls there. An additional pair per runtime after warm-up with no concurrent builds reproduced the gains. Tools went from 3930/4073/5297 to 152/226/541 ms and Coupling from 4088/3358/4487 to 1274/571/1089 ms (native/Node/JVM).

## Closeout review

- **CLI and Gradle.** [AllContributionDataTest](../../command-line-tools/digger-cli/src/commonTest/kotlin/com/zegreatrob/tools/digger/cli/AllContributionDataTest.kt) now runs shared cases through cli() to exercise global options. [linearHistoryUsesOneTagListingAndOneLog](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/AllContributionTestSpec.kt) verifies one untagged commit and two tagged commits, plus the tag/log trace. Gradle’s separate [HeadTask](../../tools/digger-plugin/src/main/kotlin/com/zegreatrob/tools/digger/HeadTask.kt) also runs rev-parse, so the shared assertion counts only tag and log. Untimed native CLI traces went from 619 to 3 on Tools, 439 to 27 on Coupling, and 2/4/6 to 2/2/2 on the same linear fixture with zero, one and three reachable distinct tags.
- **DiggerCore and allContributionCommits.** A temporary JVM probe compared tag names and ordered IDs before aggregation across both real histories, the tie and the linear and divergent controls above. All 1,070 ranges matched. The tie still went to Git. The index is built once. Each attempted walk stores only the path it visits. Out-of-order tags can still require a long failed walk before fallback.
- **Contribution output.** In the same shared spec, willHandleMergeBranches verifies the merge range’s endpoints and count plus both older releases. willIncludeAllTagSegments checks complete contributions on either side of a tag. Every timed stdout matched byte for byte across builds and runtimes. Gradle allContributionData produced identical build/digger/all.json.
- **Review.** Testmints review exposed the CLI fixture’s false positive. Production review kept the explicit parent walk local to core and removed a redundant list copy before aggregation. Filtering the full log loses ordering as shown above. No build changes or retained probes.

## Follow-up refactor

- 2026-12-18 — Revisited at maintainer request after `8a1d0c55`. In the same flow, allContributionCommits pairs adjacent tags with zipWithNext between null HEAD and root boundaries. includedId and excludedId describe the Git operands even on divergent branches. Digger skips indexing when no tags match the regex. alwaysLeftParent appends to one list in log order.
- **Compatibility.** Following indexed parents directly would change results when a merge exposes a shared ancestor before its first-parent child. Using the graft fixture above with H → (R, X), R → B, X → B, B → L gives log order H X B R L. With tags excluded the original forward scan returns H R. Direct lookup would also return B L. The new scan preserved H R. The JVM comparison also matched all 1,070 ordered ranges above.
- **Allocation.** A temporary JVM probe passed the parsed Coupling log and an empty tag list to allContributionCommits. ThreadMXBean measured cumulative calling-thread allocations across that call alone, excluding Git and parsing. After smaller inputs, 9,483 commits returned the same 8,850 IDs in order with 314,266,208 → 113,000 bytes allocated. This measures list construction and range selection, not CLI peak memory. Review retained the existing shared coverage for tag boundaries and used the probe for allocation and skewed ordering.
