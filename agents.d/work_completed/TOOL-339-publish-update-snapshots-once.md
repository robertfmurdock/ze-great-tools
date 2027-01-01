# TOOL-339 — Publish automated dependency update snapshots once, from main

**Work card protocol: 8**

## Goal

Give reviewers full verification on automated Gradle dependency updates while leaving snapshot delivery to the build on `main`. Avoid signing and uploading a branch snapshot that the merge would replace. Preserve developer branch snapshots and stable releases.

## Flow and component map

1. [Gradle Update](../../.github/workflows/gradle-update.yml) pushes `cpr-gradle-update/create-update-branch/<run_id>` and enables rebase automerge. [Build](../../.github/workflows/main.yml) calculates the version independently on each push.
2. Monitored Linux [checkRelease](../../build.gradle.kts) keeps check and Dashboard. Snapshot checks also produce [Digger](../../tools/digger-plugin/src/main/kotlin/com/zegreatrob/tools/DiggerPlugin.kt) data for Update Contributions. [CLI check](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/CliVerification.kt) selects [npm dry runs](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/NpmCliPlugin.kt) by module version. Each archive feeds npm after its module check.
3. After Tagger smoke verification, only a snapshot push matching the entire generated ref skips credentialed release. A main snapshot still reaches [Tools publication](../../tools/build.gradle.kts) from the actual merge checkout. Stable distribution, main-only cache writes, always-run Dashboard upload, result collection and test artifacts retain their conditions.

## Outcome and test walkthrough

- No pre-merge consumer found in workflows, settings, catalogs or published guidance. Automerge consumes checks. An unmerged update produces no new public snapshot. An unknown external consumer cannot be excluded.
- Parsed YAML and syntax-checked the Bash step. The anchored pattern matched #1662's run ID 53048205371 and rejected a suffix, extra path, leading zero, text and main. By inspection, dispatch on the same ref leaves the output unset so snapshot release runs. Stable main bypasses both snapshot steps and distributes. An exact numeric name is reserved by convention, with no actor check.
- Compared Linux `checkRelease --continue -PnativeCli=linuxX64 -Pversion=5.31.1-SNAPSHOT --no-configuration-cache --dry-run` before and after. Only gitHead, currentContributionData and three jsPublish tasks were added. No signing, tagging or remote publication selected. Ordinary snapshot check also selects all three dry runs. Snapshot release without the native override retained its entire task set including 53 Sonatype publications. Publishing snapshots repeat the dry runs and contribution calculation across invocations. [Tagger](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/TaggerPlugin.kt) skips asset validation for snapshots, confirmed in #1662.
- [CliVerificationTest.checkSelectsNpmDryRunsWithoutPublishingStablePackages](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/CliVerificationTest.kt) checks both module checks and exactly the snapshot npm task. It failed with just the two checks before wiring. ProjectBuilder avoids another TestKit build. [NpmCliPluginTest](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/NpmCliPluginTest.kt) checks actual arguments and tar contents in snapshotDryRunUsesTheBuiltArchiveOnCacheReuse and releaseUsesTheBuiltArchiveWithProvenanceOnCacheReuse. Standalone currentContributionData produced parseable build/digger/current.json using the same origin via HTTPS because local SSH authentication failed.
- [TOOL-340](../work/TOOL-340-rank-remaining-ci-costs.md) owns hosted comparison and remaining opportunities. Local task selection cannot prove hosted execution or elapsed savings.

**Independent review** — No separate reviewer. A widened match could silently suppress a developer snapshot. The lookalike ref checks distinguish that error. Normal Actions logs showing Release snapshot and Sonatype tasks on a lookalike or dispatched snapshot would verify the runner decision.

## Execution log

- 2027-01-01 — [Update branch #1662](https://github.com/robertfmurdock/ze-great-tools/actions/runs/53048413288) and [main #1663](https://github.com/robertfmurdock/ze-great-tools/actions/runs/53050000775) had Git tree `9d983c32b85a25ec594d4b4ef8e8aa102acac5af`. Both ran the same 53 Sonatype publication tasks for `5.31.1-SNAPSHOT`. Gradle reported 3m28s and 3m25s for release respectively. The branch interval includes verification and packaging, so it bounds the opportunity. Matching source trees alone cannot establish byte identity or consumer intent.

- 2027-01-01 — Kept branch recognition in Actions and package selection in Gradle. Whole-change review checked the release-only tasks and reporting inputs. No added Gradle invocation.
