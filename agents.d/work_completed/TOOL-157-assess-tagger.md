# TOOL-157 — Assess Tagger for the January major release

**Work card protocol: 6**

## Goal

A software maintainer needs to choose the next version based on what changed and make sure it identifies exactly the source they intend to ship.
Give RoB ranked advice for January 2027. Keeping current behavior is a valid finding.

## Pass 1 — Imagine

Start a fresh subagent with no inherited conversation (`fork_turns="none"`). Send only the quoted brief below. Omit the title, card, repository context and your own suggestions.

> A software maintainer needs to choose the next version based on what changed and make sure it identifies exactly the source they intend to ship.
>
> Use only this brief. No tools, research or file access. Challenge the premise if you like. Dream up a few genuinely different experiences, including one where the job disappears or no dedicated tool exists. Show what the person does and sees. Which is most exciting? Which is simplest? Feel free to invent possibilities. Label assumptions about people and avoid claims about existing products. Keep it short.

Record the initial ideas in the execution log before evaluating them. Keep the original framing visible even if the investigation changes your mind.

## Pass 2 — Investigate

Use evidence already at hand, like repository examples, CI workflows, tests and documented commitments. No user testing needed. Where visibility ends, label your assumptions and keep going. A missing example here tells us little about outside users.

Compare the sketches with today’s experience. Where does work disappear, and where does it move to another person or into the implementation? Keep promising ideas that are impractical today with a note on what would have to change. Only recommendations go to implementation cards.

Treat these questions as optional leads. Can a release owner calculate once and tag the intended commit without copying branch policy or losing a warning? What if the release owner never had to pass a version between steps? How would they know exactly which commit was about to ship?

## Outcome for January 2027

Least certain is how often release workspaces move and who uses the deprecated Gradle getter. No external usage data. Immutable checkouts with verified provenance reduce the value of a guard. Evidence of unprotected multi-job builds would put it first. Evidence of downstream low-level Git calls would require a migration decision before removal. These are local findings and advice for RoB under [TOOL-155](TOOL-155-plan-january-major-release-assessments.md#constraints-and-acceptance-evidence).

| Rank | Immediate caller benefit and risk | Complexity, effort and migration | Only at removal |
| --- | --- | --- | --- |
| 1 [Action policy](../work/TOOL-164-tagger-action-policy.md) | Restore preview and strictness, expose skipped tags and warnings. Stop guessing whether exit zero means tagged. | Small argument repair, moderate result handling. Existing workflows keep outputs. Opt-in file inheritance could eliminate a repeated switch. | Changing the omitted force default could retire a fallback but strand workflows relying on file overrides. |
| 2 [Revision guard](../work/TOOL-165-tagger-revision.md) | Prevent a valid version landing on unbuilt source. Highest consequence. | Replaces caller checks with one shared identity check. Higher effort across adapters, opt-in build wiring and result compatibility. | None needed. Keep manual versions for external authorities. |

Keep the existing classification, separate build gate and Gradle publishing controls. The [CLI guide](../../command-line-tools/tagger-cli/README.md) and [Gradle guide](../../tools/tagger-plugin/README.md) describe the supported entry points. Defer `core` removal and any default change to [TOOL-156](../work/TOOL-156-january-major-removals.md). No implementation or break approved.

## Flow and evidence

### Release intent → choose the source

Today the author marks a commit. CI checks out full history, resolves policy and calculates before building. The [Action example](../../examples/github-actions-action/README.md) prints version and snapshot. A real consumer passes version to the build (e.g. `-Pversion`), checks success and snapshot == false, then supplies that version to a write-enabled tag step. A branch alone cannot identify the tested revision.

- Remove the second branch input today. Put releaseBranch in .tagger once. Leave both Action overrides empty. CLI options or Gradle DSL override the tool file, then [shared conventions](TOOL-75-shared-tagger-digger-conventions.md) supply defaults. Central CI serving unrelated repos may still need overrides.
- Keep the blind diff sketch's explicit selection. Proposed display `1.3.0 at 87865b22`, followed on drift by `Expected 87865b22, found ee2957b7. No tag created.` Restore the tested source or rebuild. Full IDs travel internally. Selecting an older commit also needs a branch authorization policy. A diff alone cannot infer downstream compatibility.
- The announcement would move annotation work to release time. It needs links from changes to user-facing effects and someone to resolve omissions. Digger can supply story IDs but cannot make that judgment. Keep as a possibility for teams already reviewing release notes.
- Build promotion could remove manual version transfer. This repo already stages from a verified [published record](../../build.gradle.kts#L229-L240). Extending that upstream requires review answers, immutable build storage and a trustworthy source-to-artifact record. Versioned packages need their version before assembly. Combining calculation and immediate tagging would lose the test gate. Promotion transfers work to reviewers and CI.

### Calculation → build

In a disposable clone without inherited tags, a lightweight 1.2.3 alone failed. Added annotated 1.2.4 on the parent of `87865b22`, with that commit on clean tracking branch ship and a local bare origin. Its subject starts with [minor].

- `tagger generate-settings-file` emitted null releaseBranch, implicitPatch true, forceSnapshot and warningsAsErrors false and the bracketed minor pattern. The [editor schema](../../schemas/tagger.schema.json) accepts a nullable minorRegex and describes subject matching. A unified named-group versionRegex supersedes individual patterns. [VersionRegex](../../tools/tagger-core/src/commonMain/kotlin/com/zegreatrob/tools/tagger/core/VersionRegex.kt) reuses Digger's classifier. [Calculation](../../tools/tagger-core/src/commonMain/kotlin/com/zegreatrob/tools/tagger/core/ChangeType.kt) reads commits after the described tag, applies implicit patch to unmatched commits and takes the highest bump. Minor reset patch to zero. Digger reported one commit, Minor, TOOL-150 and identical endpoints. Reporting that impact confers no authority over clean state, upstream, branch, unchanged version or forced snapshots.
- JVM `tagger calculate-version --format=json` without branch returned 1.3.0-SNAPSHOT with NOT_RELEASE_BRANCH. Adding `--release-branch=ship` returned `{"status":"success","data":{"version":"1.3.0","snapshot":false}}` on JVM, Node and local macOS ARM64 5.8.1. No commit ID. Detached calculation failed CONFIGURATION_ERROR. With explicit allow-detached-head=true Node reported AHEAD, BEHIND and NOT_RELEASE_BRANCH. An attached release branch without upstream also trips the default upstream check. With opt-in it produced AHEAD, BEHIND and a warning about unintended releases. Strict mode returned WARNINGS_AS_ERRORS. Restore tracking and sync before releasing.
- [Action](../../action.yml) uses Node 24 and npm latest by default. It consumes only version and snapshot from [calculation JSON](../../docs/cli-json-schemas.md), hiding reasons and warnings. It forwards implicit-patch only for false but always forwards force-snapshot by default. With generated settings edited to releaseBranch candidate and forceSnapshot true on a synced branch, Node returned FORCED. Replaying the Action's default `--force-snapshot=false` returned stable 1.3.0. Explicitly match the file in CI today. Bare allow-detached-head, warnings-as-errors and dry-run emitted “requires a value” with the rebuilt parser. Direct CLI `=true` worked. This tests argument translation locally, not hosted execution or every npm release.
- [Gradle extension](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/tagger/TaggerExtension.kt) and calculateVersion task require a configured branch. The query returns VersionResult, the task logs warnings, can escalate and exports TAGGER_VERSION on request. previousVersion prints the version before a suffix, lastVersionAndTag() also retains the tag. commitReport groups tags by year and week. Only the compatibility fixture used core.lastVersionAndTag() in the inspected builds. calculateVersion() covers configured evaluation but cannot express arbitrary adapter operations or every explicit core argument.
- [Build](../../.github/workflows/main.yml#L100-L164) uses Gradle and a fingerprint force decision, feeds TAGGER_VERSION to check and release or releaseAndDistribute, and exercises the Action separately as a forced snapshot smoke check. That check cannot reveal a skipped tag.

### Tag → publication

- Fast-forwarded ship and its origin to `ee2957b7`. Recalculation still said 1.3.0. JVM `tagger tag --version=1.3.0 --release-branch=ship --format=json` succeeded. The bare remote's peeled tag resolved to **ee2957b7**, not the original 87865b22. [Core](../../tools/tagger-core/src/commonMain/kotlin/com/zegreatrob/tools/tagger/core/Tag.kt) checks local tag and branch state, then tags HEAD. It does not replay calculation safeguards. Detached tagging can bypass branch matching with explicit opt-in.
- Back at A, [dry run](../../command-line-tools/tagger-cli/src/commonMain/kotlin/com/zegreatrob/tools/tagger/cli/Tag.kt) showed A even with a conflicting tag. Actual Node tag emitted TAG_ERROR and exited zero. The Action sets version and snapshot=false after a zero exit. [Policy warnings](TOOL-61-fix-tagger-operation-failure-exit-code.md) differ from failed Git writes. A local same-commit retry can succeed without repairing a failed push.
- Today use an isolated checkout with no concurrent writers. Save full HEAD at calculation, verify clean state and equality immediately before tagging, use strict CLI warnings and check the peeled origin ID before publishing. Inspect local and remote refs after failure. A pre-check alone leaves a race.
- [Gradle plugin](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/TaggerPlugin.kt) takes project.version, skips snapshot tag, orders tag after scheduled checks and makes release depend on assemble and tag. Release rejects a snapshot on the release branch. Finalizers include publish tasks and optional GitHub creation, upload and draft publication. Configured asset existence gates upload. Empty is allowed. Creation can precede validation and defaults to public when enabled. [Upload](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/tagger/GithubReleaseUploadArguments.kt) skips matching names, which cannot prove content.
- For complete releases, the [root build](../../build.gradle.kts#L251-L350) explicitly validates before tagging, uses drafts and [compares remote names and digests](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/Distribution.kt#L315-L326) before publication. Repair a partial draft and verify again before making it public. Keep that extra work where required. [Linux delivery](TOOL-134-linux-native-clis.md) documents an actual missing digest probe and published downloads. Imposing the repository's publication record and extra GitHub calls on tag-only or asset-free builds lacks comparable support. Repeated fixtures alone cannot establish demand or who originated a convention.

## Test walkthrough and review

1. **Calculation → build.** [canReplaceMinorRegex](../../tools-tests/tagger-test/src/commonMain/kotlin/com/zegreatrob/tools/tagger/CalculateVersionTestSpec.kt) places a custom middle marker between patches. Ignoring the pattern yields 1.2.4 instead of the asserted 1.3.0. [CLI](../../command-line-tools/tagger-cli/src/commonTest/kotlin/com/zegreatrob/tools/tagger/cli/CalculateVersionCommandTest.kt) and [Gradle TestKit](../../tools-tests/tagger-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/tagger/CalculateVersionFunctionalTest.kt) inherit the convention suite. [versionAndReportTasksReadTheConfiguredRepository](../../tools-tests/tagger-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/tagger/AdditionalTasksFunctionalTest.kt#L349-L385) checks legacy and replacement tag strings, task success and report delimiters. It cannot prove downstream binary compatibility or calculation parity.
2. **Platform handoff.** [calculationFindsAnEarlierMinorChangeBeyondALargeGitMessage](../../command-line-tools/tagger-cli/src/jvmTest/kotlin/com/zegreatrob/tools/tagger/cli/NativeDistributionTest.kt) makes truncation observable as 1.0.1 instead of 1.1.0. Keep shared Kotlin decisions above [Git process adapters](../../tools/git-adapter/src) for JVM ProcessBuilder, Node spawnSync and native Linux and macOS process capture. TOOL-134 records Linux x64 archive parity and public 5.11.2 and 5.13.0 downloads. [Mac evidence](TOOL-130-native-cli-distributions.md) is local. Linux was not rerun here.
3. **Tag → publication.** [whenTagExistsOnDifferentCommitTagWillFailWithError](../../tools-tests/tagger-test/src/commonMain/kotlin/com/zegreatrob/tools/tagger/TagTestSpec.kt) tags once in setup, advances and retries strictly. Failure containing “already exists” protects collision handling. The first result is unchecked and no remote ID is asserted. A first tag after drift has no collision. TOOL-165 isolates that case. [missingReleaseAssetBlocksUpload](../../tools-tests/tagger-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/tagger/AdditionalTasksFunctionalTest.kt#L497-L534) requires failed validation, the missing path and no upload or fake gh invocation. It excludes githubRelease, so cannot prove creation was prevented.

## Execution log

- 2026-12-20 — Blind pass, before investigation. Assume maintainers recognize breaking changes and sometimes ship older revisions.
  - Simplest — select a revision, inspect its diff since release, mark a break to change 2.5.0 to 3.0.0 and ship the selection even if the branch moves.
  - Most exciting — write the announcement, link paragraphs to commits, flag omissions and approve the suggested version and source together.
  - Eliminate the job — authors answer compatibility and capability questions in review. Policy versions each passing build with its source. Promote the tested build.
- 2026-12-20 — At 428a6438 the same-version drift probe ruled out recalculation alone. Rebuilt JVM and Node entry points and reproduced the Action argument failures on Node. Reviewed the full assessment against the original brief, caller examples and Testmints assertions. Separated Action repairs from source binding and plugin guarantees from repository safeguards. No product code, tests or release changed.
