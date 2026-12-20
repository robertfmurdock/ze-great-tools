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

## Plan

1. Walk the example through current and all output, recording where existing evidence suffices and where someone must supply context.
2. Compare the accounts and recommend a next step based on attribution accuracy, effort and independence from trackers. Record uncertainty and what would reverse the advice. Keep unselected ideas in the linked note.
