# TOOL-207 — Measure the cost of preparing stable publication

**Work card protocol: 7**

## Goal

Help release maintainers decide whether any of the four Gradle invocations before monitored verification can be combined safely and whether doing so would save time through verification.

## Flow

After Version, [Build](../../.github/workflows/main.yml) collects [Linux CLI inputs](../../command-line-tools/build.gradle.kts) at the candidate, saves candidate fingerprints without native variants, previews at the comparison version and generates the version record under [planned assignments](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PlannedPublication.kt). [checkRelease](../../build.gradle.kts) consumes that record. Snapshots skip preparation.

## Constraints and acceptance evidence

- Account for startup, configuration, task execution and external reads as far as logs or Gradle profiles allow. Identify which inputs must exist before each configuration and which can flow between tasks in one graph. Include nested builds and costs shifted into checkRelease.
- Compare repeated runs on the same revision, candidate, staged evidence, toolchain and starting cache state. Keep first and warm runs separate. Report ranges and limits. Distinguish local rehearsal from hosted Linux timing.
- For any viable alternative, compare CLI inputs, inventories, selections, retained versions, launcher classpaths and preview validation with the existing path. Stale evidence must still fail. Preserve monitored tests and summary, smoke verification and release-only signing. No live release, registry writes or CI changes.

## Outcome and evidence walkthrough

The [release procedure](../context/GITHUB_ACTIONS_PLAYBOOK.md#cost-of-stable-preparation) maps each configuration boundary and reports the profiles. No direct merge preserved the required inputs. A redesign and its adoption remain with maintainers.

- At 1c9f65b6 the four local cycles matched by SHA-256 across the staged listing, publication TSVs and refreshed history, CLI inputs, saved candidate files, prepared files including receipt, plan, assigned inventory and version record. Preview retained 56 Tools entries and advanced Dashboard and all three CLIs. Work Cards kept work-cards-core and git-adapter JVM at 5.18.0 and tools-annotations JVM at 5.16.0.
- Combining CLI collection with the Tools inventory producer exposed 56 additional file rows and a header rejected by [publicationFiles](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PublicationPayload.kt). Appending a line to CLI inputs after preview failed generation in verifyPublicationPreview with “Stale publication preview”.
- Check dry runs selected preview verification, JVM, Node, Linux and native distribution tests for the three commands and dashboardTestSummary. No viable merged graph reached launcher comparison or timed verification. The [earlier launcher comparison](TOOL-200-cli-release-reuse.md#hosted-comparison) explains the risk of checking uniform versions. No workflow, smoke, signing or release changes.

## Execution log

- 2026-12-21 — [TOOL-200](../work_completed/TOOL-200-cli-release-reuse.md#hosted-comparison) measured 52s of preparation in #1596 versus 37s in #1594. CLI input collection moved out of Build, so the difference cannot establish added overhead.
- 2026-12-21 — Reviewed workflow, included builds, profile summaries and failure probes against the release procedure. Warm preparation took 25.31–33.38s locally. No change in verification time can be inferred.
