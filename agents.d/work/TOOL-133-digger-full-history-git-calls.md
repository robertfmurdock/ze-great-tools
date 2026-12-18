# TOOL-133 — Reduce Git invocations for Digger’s full contribution history

**Work card protocol: 5**

## Goal

Determine whether Digger can calculate every contribution range from the commit graph it already reads. Aim for one tag listing and one Git log regardless of tag count. Keep the change in shared Digger core only if it preserves results and delivers a repeatable speedup across native, Node and JVM. Leave current contribution calculation, process launching and release wiring unchanged.

## Flow

1. A user runs `digger all-contribution-data . --format=json`. [DiggerCore.allContributionData](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/DiggerCore.kt) filters tags by the configured regex and reads the full log from HEAD. [GitAdapter](../../tools/git-adapter/src/commonMain/kotlin/com/zegreatrob/tools/adapter/git/GitAdapter.kt) already parses each commit’s parent IDs.
2. [allContributionCommits](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/AllContributionCommits.kt) keeps the first tag per reachable commit. Today it asks Git for the commits since the newest tag, between successive tags and through the oldest tag. It drops empty ranges. With no eligible tags it follows [first parents](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/AlwaysLeftParent.kt).
3. Prototype deriving those ordered commit lists in memory. For `git log ^A B`, include commits reachable from B except those reachable from A. Adjacent tags can be on different branches, so slicing the full log at tag positions can give the wrong answer. Check ordering independently of membership.
4. DiggerCore passes each range to MessageDigger and attaches the label, tag name and date. The CLI emits the same ordered contribution JSON. The Gradle plugin consumes the shared core on JVM.

## Constraints and acceptance evidence

- Use the existing Git range calls as the reference. Compare ordered commit IDs per tag before aggregation and complete contribution output afterward. Cover linear history, merges with interleaved dates, tags on divergent branches, multiple tags on one commit, unreachable and regex-excluded tags, HEAD at and beyond a tag, empty ranges and no eligible tags.
- Hold commits fixed while varying eligible tag count. Count Git invocations in separate untimed `digger --show-commands all-contribution-data . --format=json` runs. Require a count independent of tag count. Check that removing processes does not introduce a full graph copy per tag.
- Compare original and candidate builds on this repository and a larger merge-heavy history. Record revisions, refs, commit and tag counts, Git executable and build version. Rotate fresh CLI processes after warm-ups. Report medians, spread and peak memory per runtime. Check a small history for regressions and compare the Gradle full-history report for parity.
- Keep the candidate only if results match, full-history gains consistently exceed run-to-run variation and memory growth is acceptable on the larger history. Otherwise retain the existing implementation and record the counterexample or limiting cost. Keep one-off probes outside tracked source per [tooling lifetime](../context/TOOLING_LIFETIME.md).

## Plan

1. Reproduce the baseline after TOOL-131. Capture ordered ranges, command counts, wall time and peak memory for the same inputs used to evaluate the candidate.
2. Prototype graph traversal and compare against Git, starting with divergent tags and merge ordering. Stop if preserving semantics would require an impractical reimplementation of Git.
3. If viable, integrate the shared calculation with regression coverage, repeat the runtime comparisons and document the adoption decision.

## Execution log

- 2026-12-18 — [TOOL-131](../work_completed/TOOL-131-native-git-subprocess-overhead.md#measurement) reduced native median full-history time from 4,896 to 4,044 ms. The trace still showed 619 Git calls for 1,539 commits and 623 tags, including 617 range logs. This investigation targets those repeated traversals across runtimes. The two-call target remains unproven.
