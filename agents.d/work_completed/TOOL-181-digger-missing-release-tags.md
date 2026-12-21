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
- Weigh missed cases, false alarms, network cost, credential prompts and recovery effort. Compare automatic checking, an explicit check and the [manual workflow](../work_completed/TOOL-166-digger-release-example.md) under the same criteria. Explain what should happen to report success and machine-readable output when evidence is unavailable.

## Outcome

A full checkout cannot establish which tags the analyst intended. A trusted release record can establish that a required ref is missing locally. Comparing the selected range with the intended one establishes whether that matters for credit.

**Advice for RoB** — Verify expected boundaries explicitly before assigning release credit. Start with the manual example proposed in TOOL-166. If repeated use warrants automation, the smallest follow-up is an opt-in local check of the expected lower and upper refs against the selected window, with optional pinned IDs. Keep remote discovery separate. Adoption remains open.

## Component map and evidence walkthrough

### Analyst → local report

At `25f3220c`, ran the JVM CLI with both commands in Flow, `--tag-regex='v[0-9]+'` and `--story-id-regex='(?<storyId>TOOL-[0-9]+)'`. Two linear commits, annotated v1 then v2 in tagger-date order, HEAD fixed at v2's commit. Every checkout returned false for shallow. Git log with `--format='%H %ae %s'` established the expected rows:

- A = `git log v1`, one commit `8dbe3aa1`, ada@example.org, TOOL-1.
- B = `git log v1..v2`, one commit `e744b6f2`, bea@example.org, TOOL-2.
- AB = `git log HEAD`, both commits, endpoints A through B. Every row also credited the shared committer fixture@example.org.

| Local tags | current | all, newest first |
| --- | --- | --- |
| v1, v2, excluded other | v2 B | v2 B, v1 A |
| v2 and other only | v2 AB | v2 AB |
| Full clone with `--no-tags` | unlabelled AB | unlabelled AB |
| Original project before any tags | unlabelled AB | unlabelled AB |
| Only v1 and v2 | v2 B | v2 B, v1 A |

Here “unlabelled” means no tagName. Both commands exited 0 with JSON status success and no warning throughout. Even selecting exactly one v2 row accepts the wrong credits when v1 is absent.

[DiggerCore](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/DiggerCore.kt) filters local tags and recognizes v2 at HEAD. With v1 absent, [current](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/CurrentContributionCommits.kt) has no lower bound. The CLI trace lost `^v1 HEAD` from the log command. [All](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/AllContributionCommits.kt) partitions the full log at distinct visible tagged commits, so v2 extends to the root. [Gradle](../../tools/digger-plugin/src/main/kotlin/com/zegreatrob/tools/digger/DiggerExtension.kt) delegates to the same core. Expect the same fields in the default raw current.json and all.json under build/digger, without the CLI envelope. Gradle parity here is inferred from source.

### Expected refs → verification and recovery

- In a fresh no-tags clone, fetch v2 and other explicitly while auto-follow is off, then unset `remote.origin.tagOpt`. Confirm the inventory first. An ordinary fetch of other also brought v1 along in an initial trial. With only v1 missing, `git rev-parse --verify refs/tags/v1` exited 128 despite no configuration hint. `git fetch --no-tags origin tag v1` alone restored both reports.
- In the empty-tag clone, `git fetch origin tag v1 tag v2` restored the same rows while `remote.origin.tagOpt` still said `--no-tags`. Adding other at A then left both JSON outputs byte-identical. The hint misses partial loss and flags repaired clones.
- For a release, take adjacent refs and any pinned IDs from the publisher. Resolve both locally with `git rev-parse --verify 'refs/tags/v1^{commit}'` and likewise v2. Check the configured pattern, selected tags and HEAD for current, or select the exact all row. Compare endpoints, count and credits with the intended Git range including trailers. A pair alone cannot certify every historical window. Check the ordered release list for all.

### Remote listing → confidence and limits

Compared `git show-ref --tags` with `git ls-remote --tags --refs origin` against a local bare publisher. Origin advertised v1 (`700505ad`) missing from the partial checkout. After repair the local ref agreed. A second bare remote advertised v1 (`14eddd1e`) and the same v2. Peeling in each repository confirmed v1 moved from A to B. These listings give tag object IDs for annotated tags. Reannotation alone can change an ID. Inspect targets and tagger order in a separate checkout before resolving conflicts. Never force a replacement on that evidence alone.

Choose the publisher from release policy, independent of remote name or majority. An unavailable path exited 128, whereas the untagged project advertised zero refs with exit 0. Failure leaves coverage unknown. Success describes only visible refs at query time. Filter names first, then verify selection and range before claiming changed credit. Branches, hidden refs and concurrent updates limit inference. Local probes measured neither hosted latency nor authentication.

| Approach | Coverage and false alarms | Cost and recovery |
| --- | --- | --- |
| Automatic remote comparison | Can discover unknown omissions, but forks, unrelated matching tags and unpublished local tags can mislead. Cannot discover releases absent from both sides. | Listing on every report adds latency, transfer and possible credential prompts. Still needs a trusted source and conflict review. |
| Explicit check before release credit | Expected refs catch this case offline. Names alone miss moves. Skipping the check or supplying an incomplete list leaves gaps. | Local resolution needs no credentials. Request a remote listing only for discovery or reconciliation. Fetch missing refs selectively and rerun. |
| Manual TOOL-166 workflow | Same evidence if the analyst checks both bounds and Git ranges. Easy to overlook a lower bound or skip a historical row. | No new tooling or routine network calls. Repeated comparisons cost analyst time. Remote checks and repairs carry the same authentication risk. |

Keep ordinary report success and JSON unchanged when verification is unavailable. A requested check should distinguish mismatch from unknown, send diagnostics to stderr or the Gradle logger and withhold verification in both cases. A separate release gate could require confirmed agreement without corrupting report output.

## Execution log

- 2026-12-20 — At `7523f823` the local JVM current report counted 10 commits with tags and 1,654 in a full `git clone --no-tags --no-hardlinks` of the same checkout. Both ended at the same HEAD and succeeded without warnings. The clone reported `false` for `git rev-parse --is-shallow-repository`. Its local origin advertised 632 tags. This establishes the effect of omitting all tags. The single missing boundary remains to be tested.
- 2026-12-20 — Isolated v1 loss and reversed it by fetching that ref. Reviewed both report paths, the Gradle handoff and the controls against the original question. No production or suite changes. Evidence supports explicit verification advice only.
