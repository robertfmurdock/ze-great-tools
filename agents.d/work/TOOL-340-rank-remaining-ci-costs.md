# TOOL-340 — Rank remaining Build and Gradle Update costs

**Work card protocol: 8**

## Goal

Give RoB a measured ranking of remaining ways to reduce hosted feedback time after [TOOL-339](../work_completed/TOOL-339-publish-update-snapshots-once.md), including leaving things alone. RoB decides which changes to adopt.

## Flow

Trace [Gradle Update](../../.github/workflows/gradle-update.yml) through the generated push and merge to [Build](../../.github/workflows/main.yml). Compare whole jobs and their Gradle steps separately for generated snapshots, main snapshots and stable delivery. Identify what gates completion and how often each path runs.

## Constraints and acceptance evidence

- Use normal Actions logs and existing reports. Compare similar runners, revisions and cache state. Separate observed durations, upper bounds, overlap and unknowns. No publication or new telemetry for measurement.
- Preserve fresh delivery statuses, digest checks, failure evidence, retry safety, credentials and main-only Build cache writes. Rank by expected seconds saved at observed frequency, confidence, risk and ongoing maintenance. Explain when doing nothing wins.

## Plan

1. Inspect #1668 and #1669 below for npm dry runs, contribution reporting, actual uploads and verification costs. Compare equivalent paths and cache states, including a normal main snapshot when available. Separate repeated work from concurrent tasks and check whether release preparation still merits changes.
2. Assess sharing digest-verified GitHub assets across channels while refreshing live statuses, narrowing assembly and fingerprint regeneration, and bounded parallel Central uploads with failure propagation and safe retries. Compare cache misses across runs, report collection, redundant setup and scheduled clean and lock refresh against their actual costs.
3. Recheck [TOOL-284](TOOL-284-select-native-cli-verification.md) and [TOOL-287](TOOL-287-release-planning-time.md) before assigning work. Retained native verification already has local implementation pending hosted evidence. Preparation still needs phase attribution inside previousVersion.
4. Present the ranking and evidence gaps to RoB. Record who checked the comparisons or what evidence would expose double-counting.

## Execution log

- 2027-01-01 — Before TOOL-339, [update #1662](https://github.com/robertfmurdock/ze-great-tools/actions/runs/53048413288) and [main #1663](https://github.com/robertfmurdock/ze-great-tools/actions/runs/53050000775) took 778/887 s in the Build job. Step timestamps give 476/549 s for check, 209/206 s for snapshot release (Gradle 208/205 s), 8/8 s for Collect Results and 8/13 s for Gradle setup with 0/14 s post. Both published 53 Sonatype entries. The release interval includes package checks and concurrent work. No post-change savings measured.

- 2027-01-01 — [Update #1668](https://github.com/robertfmurdock/ze-great-tools/actions/runs/53209797878) took 760 s with both release steps skipped. [Main #1669](https://github.com/robertfmurdock/ze-great-tools/actions/runs/53211281060) took 762 s with 529 s in checkRelease and a 55 s stable delivery step. Main followed a different release path from the snapshot baseline. Do not attribute the elapsed difference to TOOL-339.
