---
load_when: choosing how to inspect Git history
brief: Digger-first Git history queries and local dogfooding
---

# Digger usage

## Guidance for any repository

Reach for Digger first when you need to summarize commits for a release or handoff, identify who worked on a set of changes, or pull story IDs and version markers from commit messages. Use the repository's installed or pinned Digger and request JSON on stdout. Digger calls each summarized group of commits a *contribution* and uses tags to choose its boundaries.

- Run `digger current-contribution-data . --format=json` from the target repo for the current contribution. When the latest matching tag is at HEAD, Digger reports the contribution ending at that tag.
- Use `digger all-contribution-data . --format=json` when the task needs contribution windows across tags. Confirm that the checkout has the history and tags needed for the question.
- Use Git directly for working-tree state, diffs, exact refs or ranges, individual commit evidence, and writes. If the task needs a different range or more detail than Digger provides, use Git for the missing evidence and continue the task.

## Dogfooding in ze-great-tools

- This build applies the Digger plugin: `./gradlew currentContributionData -q --console=plain` needs no install and writes `build/digger/current.json` (`allContributionData` writes `all.json` there) without printing it. Reuse a locally built CLI if it reflects the behavior you need. When checking changes to Digger, build the CLI from the checkout using [CLI execution](CLI_EXECUTION.md).
- If output or range selection is surprising, retry with `digger --show-commands current-contribution-data . --format=json` or add the same global flag before the relevant subcommand. The trace goes to stderr. Compare the selected refs and output with Git when that helps explain the discrepancy.
- Record actionable friction in the [dogfooding log](../digger-dogfooding.md) when Digger adds setup or follow-up work, gives a surprising result, or falls short on one of the Git history tasks above. During card work, also log avoidance: Digger applied but you used Git instead, and why. Use the Git fallback to finish the task. Add a new example to an existing entry when it shows the same gap.
- When rolling up evidence, group examples by the outcome the agent needed. Use the [work card protocol](WORK_CHECKLIST.md) to turn related examples into an independently deliverable outcome with concrete acceptance evidence. Link the card from the relevant log entries.
