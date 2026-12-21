# TOOL-168 — Investigate how Digger can preserve impact and credit across contributions

**Work card protocol: 6**

## Goal

Help a release analyst explain what each contribution accomplished and acknowledge help accurately. Follow [RoB’s direction](../digger-contribution-ideas.md) on independent story lifecycles. What is the least information a team needs to record, and when, to keep that account accurate as a contribution grows and later appears in history?

Give RoB a recommendation on whether Digger needs a change and the smallest useful next step, if any. RoB owns adoption. This investigation authorizes no implementation or change to Work Cards.

## Flow

1. A teammate uses [Digger current](../../command-line-tools/digger-cli/README.md) to review pending work. Sketch a short impact statement and one acknowledgement with their supporting evidence. Mark invented examples explicitly.
2. More work arrives, then a tag marks a boundary. Follow the account into all-contribution history and compare it with the next increment. Show what the reviewer would have to confirm or revise.
3. An analyst rolls up both contributions after a referenced story reopens. Show what changed in each, who helped with what, and which claims still need evidence. Repeat without access to the tracker.

## Constraints and acceptance evidence

- Start with existing Digger output and Git evidence. Use a bounded example of two adjacent contributions, one story spanning both and one contribution mixing stories. Use a labeled hypothetical where repository history lacks the condition. Include a contribution without a story reference. No network tracker or release required.
- Preserve the ability to report work while a story remains open, closes or reopens. Changing only tracker state must leave earlier accounts intact. Show that grouping by multiple IDs neither duplicates a contribution nor assigns every contributor to every story.
- Compare a manual record with at least one alternative from the [ideas note](../digger-contribution-ideas.md). Show the before and after reports, the evidence tying each statement to its contribution and the effort for authors, reviewers and readers. Distinguish Git addresses, human credit and proof of delivery.
- Probe a changed boundary or incomplete history using [TOOL-158](../work_completed/TOOL-158-assess-digger.md). Show how a reader would spot an uncertain match and recover without silently moving credit. Explore a late correction separately from a story reopening. These probes inform tradeoffs without prescribing storage or an editing feature.

## Outcome

**Advice for RoB** — Try one shared review note on the next contribution before changing Digger. Ask a second reader to reconstruct the account without a tracker. Can they identify the exact work, explain the final effect and substantiate each acknowledgement? RoB retains the adoption decision.

Capture help that Git would miss when it happens. Record the preferred credit, specific action, affected change and who can confirm it. At review, write the net effect in the team's words and cite the relevant commits or other evidence inline. Keep story references optional and local to each claim. Save the repository, tag selection, previous tag target, reviewed tip and Digger's first commit and count for comparison. Recheck the delta at the boundary, mark the reviewed version and retain subsequent corrections separately. Add delivery evidence only for claims about availability.

## Execution log

### From pending work to history

Replayed committed history in a full local clone with the installed JVM CLI (version unspecified), repository settings and local tags. At each detached tip, ran `digger current-contribution-data <clone> --format=json`, then `digger all-contribution-data <clone> --format=json` at 5.11.2. The two final rows also matched the checkout's Gradle allContributionData on endpoints, counts and IDs. Git log, trailers and diffs supply the detail below. SHAs abbreviated for reading. The report prose is a reconstruction.

| Review point | Digger evidence | What the reviewer could say |
| --- | --- | --- |
| A pending after 5.11.0 (60d68b89) | 1ec697ec through 830ab8e8, 3 commits, TOOL-134, 2 addresses | Native Work Cards now preserves readable text around malformed bytes (830ab8e8, WorkspaceFile.readText). Thanks to RoB Murdock for co-authoring that change (commit trailer). Confirm any more specific role before naming it. |
| A at 5.11.1 | Same first commit through 2ca67063, 4 commits, same ID and addresses | Keep the text fix and credit. Add separate checksum directories for CLI archives (2ca67063) alongside native checks in the monitored build (1ec697ec). Current at the tag and later history agree. |
| B pending after 5.11.1 | 0487590e through 69f0b100, 3 commits, TOOL-134 and TOOL-136, 2 addresses | The maintainer confirmed Central's quota limit (recorded in 0487590e). The root release task pauses Maven publishing including snapshots until January 1 UTC (69f0b100). |
| B at 5.11.2 in history | Same first commit through 317a81c3, 5 commits, same IDs, 3 addresses | Revise the pause. In build.gradle.kts, 58ff161b adds the stable condition, keeping snapshots eligible during the pause. The extra address belongs to the dependency update at 317a81c3. |

### Two contributions after a hypothetical reopening

Suppose TOOL-134 stayed open through A, closed after B and reopened today. A tracker-aware reader can display “reopened today” separately. An offline reader gets the same two accounts above and this index, with status unknown.

- **TOOL-134 → A, B** — A changed native behavior and packaging. B documented why the patch was only partially available. Thank the maintainer for checking the portal in B. The committed account in 0487590e reports a failed Central release and no GitHub release for A. It does not identify the portal checker by name. Verify the relevant download or registry entry before claiming a particular artifact shipped.
- **TOOL-136 → B** — B narrowed the pause to stable publishing through the end of 2026. RoB is credited as co-author on 58ff161b. Whether a snapshot actually published requires a run or artifact record.
- **Outside those claims** — B also planned fingerprint reporting (7286eebe) and updated dependencies (317a81c3). Neither message matched a story. Keep both in B. Three story references across the index still point to just A and B. Neither the shared Codex address nor the extra GitHub address establishes a person's role across stories or permission to publish contact details.

A separate control, 5.4.1 (a0efd932 through aecae476), has no story fields at all. Keep it under its own range even without an index entry. For example, the tools-tests catalog moved TestMints from 12.7.28 to 12.7.30. Specific human roles remain unconfirmed.

### When to withhold or correct credit

- **Changed boundary, observed.** Following the [TOOL-158 probe](TOOL-158-assess-digger.md), reran current at 5.11.2 with `--tag-regex='^5[.]11[.][02]$'`. Same tag, tip, IDs and addresses as B, but 9 commits starting at 1ec697ec. The filter skipped 5.11.1 and absorbed A. Flag the mismatch and show the original notes separately. Confirm depth and local tag targets, restore the original selection and compare both ranges with Git before attaching either account. If the wider range is intentional, show both verified increments once. Endpoints and count alone cannot prove identical membership in arbitrary histories.
- **Late correction, invented.** B revision 1 credits only the documented co-author on the snapshot change. On Dec 22 reviewer Lee supplies a paired review note confirmed by Sam. B revision 2 adds “Thanks to Sam for spotting the snapshot exclusion” against 58ff161b, citing Lee and the note. Retain revision 1 and the reason for the addition. Only TOOL-136's view changes. Without confirmation, leave this as a question. Reopening alone supplies no such evidence.

### Review of the alternatives

With commit-time prose alone, authors could record the pause and its exception while fresh. A reader collecting both statements verbatim would report conflicting snapshot policies. Someone still has to reconcile 69f0b100 with 58ff161b and find help absent from messages. A shared note asks authors only for missing context and puts that reconciliation on one reviewer. Readers get one final account with evidence, at the cost of finding the note and checking its range.

The replay demonstrated a stale claim and an ambiguous tag match. It did not measure team effort or missed credit frequency. Prioritize accurate attribution over assumed time savings. If reviewers repeatedly struggle to match notes, try Digger-assisted range comparison. If the lost detail is who helped, try earlier author prompts instead. Neither option is adopted here.

Closeout review traced each report through the Digger rows and individual Git changes, including the unindexed control and the altered selection. No live tracker, publication, role interviews or implementation changes were needed. No release or human role was independently verified.
