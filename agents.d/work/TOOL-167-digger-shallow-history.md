# TOOL-167 — Alert release analysts to shallow Digger history

**Work card protocol: 6**

## Goal

A successful partial report should give the analyst a chance to fetch history before assigning credit. [TOOL-158](../work_completed/TOOL-158-assess-digger.md) reproduced a missing author and both IDs missing at the same release tip. RoB decides whether the diagnostic, Git cost and extra stderr/log output are acceptable. No approval yet.

## Flow

1. Run current or all via CLI or Gradle, including direct extension calls. A shared Git adapter observation (candidate: git rev-parse --is-shallow-repository) feeds one common Digger decision per report. Leave gitHead alone.
2. When shallow, explain that history may omit stories and credits, suggest fetching full history and tags and rerunning. Route to stderr on CLI and Gradle logging through the extension, independent of command tracing. Preserve success, files, environment export, models and JSON stdout. No automatic fetch or completeness promise.

## Constraints and acceptance evidence

- Today Git successfully logs the visible suffix. Existing complete fixtures cannot expose the omission. Extend shared current/all specs with a depth-one file URL clone at an annotated second tag whose hidden commit carries a unique ID and co-author. Demonstrate the missing diagnostic first. Assert warning and parseable partial output, then full-history recovery of the ID and address without warning. Cover ordinary full history without tags too.
- Verify Gradle task and extension logging, JVM and Node commands and Linux x64 and local macOS ARM64 packaging. Compare command counts with [TOOL-133](../work_completed/TOOL-133-digger-full-history-git-calls.md) and check invalid repositories still fail. Account for Git versions and probe failure without turning unknown into complete.
- A full clone missing tags can still mislead. Keep explicit range verification in the workflow. No new settings, required migration or deprecation. If consumers require silent stderr, revisit delivery before shipping. Route any break through [TOOL-156](TOOL-156-january-major-removals.md).

## Plan

Share shallow detection with [TOOL-170](../work_completed/TOOL-170-work-cards-shallow-history.md). Reuse the Git adapter’s repositoryDepth observation. Keep Digger’s warning and recovery guidance in Digger.

1. If accepted, ship the shared observation, adapters, recovery guidance and parity evidence together on the current major.
