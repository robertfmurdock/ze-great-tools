# Digger dogfooding log

Follow the [agent tool dogfooding guidance](context/WORK_CHECKLIST.md#agent-tool-dogfooding). A useful observation might explain how Digger supplied the evidence for a handoff in one query, or why the agent needed Git to check the range. Keep a minimal reproduction when useful. Leave out private repository data and full command dumps.

For skill feedback, note whether the guidance helped you choose a release boundary or find the evidence you needed. If you switched to Git, explain what the skill left unclear or what the report lacked.

## Reviewing a downstream build

**2027-01-02** — The local release report for TestMints identified six commits since 12.9.5 through 4d64057d. The commit IDs established the range. Git supplied the subjects and changed files to distinguish the release workflow changes from runner tuning.

## Closing the v6 handoffs

**2027-01-01** — The local JVM CLI with `release . --tag=6.0.0 --only=stories --no-require-fresh-tags` returned both exact endpoints but only TOOL-156, TOOL-331 and TOOL-325. The register connected the other five handoffs to that diff. This was local history only.

## Commit evidence in a contribution

Follow-up — [TOOL-318](work_completed/TOOL-318-digger-commit-evidence.md) — Return the commits behind a Digger contribution on request.

- **2026-12-21** — For [TOOL-168](work_completed/TOOL-168-digger-contribution-impact.md), local JVM `all-contribution-data` found adjacent windows sharing TOOL-134. Replaying `current-contribution-data` at 69f0b100 and comparing with 5.11.2 showed the same story IDs. Git showed why the draft still needed revision. The later change at 58ff161b exempted snapshots from the publishing pause.

- **2026-12-09** — Ran the locally installed JVM build with `--show-commands current-contribution-data . --format=json` while evaluating Digger for agent workflows. It summarized three commits and returned the first and last SHAs. An agent that needs the complete SHA list would have to query Git over the selected range.
- **Desired outcome** — Request the complete SHA list per contribution when the task needs commit-level evidence. Keep the default summary compact.
- **Related finding** — The CLI README's JSON example shows a `commits` array. The current serializer and observed output expose aggregate fields and endpoint SHAs. See the [CLI README](../command-line-tools/digger-cli/README.md) and [serializer](../tools/digger-json/src/commonMain/kotlin/com/zegreatrob/tools/digger/json/ContributionDataJson.kt).

## Contribution range for a PR

- **2026-12-09** — While evaluating the same run for PR handoffs, the trace showed Digger querying `^4.0.1 HEAD`. The CLI selects its own contribution window. A PR with a different base or head would need an explicit Git range to select the intended commits. This is a workflow gap identified during evaluation. The trial did not measure a mismatched PR.
- **2026-12-28** — RoB cancelled [TOOL-319](work_completed/TOOL-319-digger-explicit-range.md). Revisit only if an actual handoff exposes a need.

## Story IDs in a contribution

- **2026-12-10** — Adopted a `[TOOL-<n>]` subject standard with `storyIdRegex` `\[(?<storyId>TOOL-[0-9]+)\]` in `.digger`, then ran the locally installed JVM build with `current-contribution-data . --format=json`. Two-card subjects contributed only their first ID. A probe commit `[none] probe [TOOL-1] [TOOL-2]` reported `TOOL-1` and dropped `TOOL-2`. Git log is the fallback for the other cards.
- **Desired outcome** — Report every story ID that matches in a commit message, or document that only the first match per commit counts.
- **2026-12-10, resolved by TOOL-91** — Built the JVM CLI from the checkout and ran `current-contribution-data . --format=json` in a throwaway clone with a probe commit `[none] probe [TOOL-9] [TOOL-10]`. Its body linked `[TOOL-12](../work/TOOL-12-foo.md)` and mentioned `[docs](url)`. `storyIds` ended with `TOOL-9`, `TOOL-10`, `TOOL-12`, and `storyId` joined the same IDs. Both subject IDs were kept in message order. `TOOL-12` came from the body link because this repo's `.digger` sets a custom pattern, which scans the whole message. `[docs](url)` did not match that pattern.
- **Desired outcome** — Keep Markdown card links in bodies out of story IDs, for example with a `(?!\()` guard in `.digger`.
- **2026-12-10, resolved** — Added the `(?!\()` guard to `.digger`. A repeat probe skipped the linked `[TOOL-12](…)` and kept a plain body `[TOOL-13]`.

## Reading Gradle task output

Follow-up — [TOOL-317](work_completed/TOOL-317-gradle-task-discovery.md) — Find the right Gradle report and its output from task help.

- **2026-12-10** — While correcting dogfooding guidance, ran `./gradlew currentContributionData -q --console=plain`. It printed nothing and wrote `build/digger/current.json`, which the agent found by listing recent build files. The CLI prints JSON on stdout; the Gradle task's output location is not discoverable from `help --task`.
- **Desired outcome** — Print the output path, or the JSON, from the Gradle task, or document its location in the task description.

## Which release first shipped a commit

- **2026-12-10** — During TOOL-91, used `git tag --contains <sha>` to find the first release carrying `d998fe39` and `fe4d54fb`. This was avoidance: Digger summarizes the contribution window for a tag, but cannot answer "which tag first contains this commit."
- **Desired outcome** — None yet; `git tag --contains` answers this directly. Revisit only if release lookups become frequent in agent work.

## Compare release intent with a contribution

- **2026-12-20** — For [TOOL-157](work_completed/TOOL-157-assess-tagger.md), local JVM `current-contribution-data --format=json .` returned count one, both endpoint IDs, TOOL-150 and Minor together. That established the same commit and bump in one read. Tagger still had to decide whether that change could ship.

## Check credits at a release tag

Follow-up — [TOOL-315](work_completed/TOOL-315-digger-release-query.md) — Answer a release question without returning all Digger history.

- **2026-12-20** — [TOOL-166](work_completed/TOOL-166-digger-release-example.md), local builds at ab84cd4c. One exact `tagName` selection from all reports reproduced the tagged current result on four platforms after HEAD advanced to d27a2742. The current report there included an address absent from the release (rob@zegreatrob.com) and TOOL-135. Git supplied the individual trailers needed to check attribution.

- **2026-12-20** — At `7523f823`, JVM `current-contribution-data . --format=json` counted 10 commits with tags and 1,654 at the same HEAD in a full clone without tags. Neither report warned. Checking the clone’s origin exposed 632 tags absent locally. [TOOL-181](work_completed/TOOL-181-digger-missing-release-tags.md) isolated one missing lower tag at `25f3220c`. Both JVM reports still named v2 but included v1’s author and story. The Git range and CLI trace exposed the missing exclusion.

- **2026-12-20** — For [TOOL-158](work_completed/TOOL-158-assess-digger.md), local JVM b204f148 current JSON at 5.11.2 gave five commits, two IDs and three addresses. A depth-one checkout reported success with one commit, no IDs and two addresses. Git rejected the missing lower ref. [Example](work_completed/TOOL-166-digger-release-example.md) and [diagnostic](work_completed/TOOL-167-digger-shallow-history.md) proposals.

## Release boundary verification

- **2026-12-31** — Preparing the first post-pause push at `81eb3268`, `currentContributionData` refused SSH access and left an older JSON file in place. A command-scoped Git URL rewrite to HTTPS let the same task verify origin and report three commits since 5.31.0 with semver None.

- **2026-12-28** — [TOOL-322](work_completed/TOOL-322-digger-release-boundary.md). Local Gradle current and all reports measured 352 and 245,914 bytes respectively. Adding compact `previousTagName` and `previousTagCommit` members would add about 90 bytes to current and 58,755 bytes across 656 rows (23.9%). Estimate uses the 655 reported tag names and 40-character IDs once each, omitting fields for the oldest row. This models serialized size only. It does not recover actual boundaries from adjacent rows or measure token cost.

- **2026-12-22** — [TOOL-271](work_completed/TOOL-271-dogfood-major-defaults.md), local Gradle at 9f4003f1. Both reports refused an unavailable SSH publisher, then identified missing 5.23.0 over HTTPS. The earlier current.json still named 8ef186e3. After fetching just that tag, both reports and JVM CLI current agreed on one pending commit for TOOL-270.

- **2026-12-20** — [TOOL-182](work_completed/TOOL-182-digger-tag-freshness.md), working build at ecf7968b with verification enabled during the trial. `./gradlew currentContributionData` reported that origin advertised 5.15.1 but the checkout lacked it. Git confirmed the target 395741fe was already an ancestor. The local 5.15.0..HEAD range contained 17 commits. After fetching only 5.15.1 at the same HEAD, `./gradlew currentContributionData allContributionData` reported eight pending commits and nine in 5.15.1. The failure identified the missing boundary without requiring us to know the release number in advance.
