# TOOL-195 — Make Tagger preview and publication scope agree

**Work card protocol: 7**

## Goal

Let release operators determine which tags a fresh Tagger invocation can publish and where they can go before running it. Deliver an accurate CLI preview and matching caller guidance for the CLI, Action and Gradle plugin. Let callers opt into pushing only the requested tag through an argument. Keep all tags as the current-major default. Both modes respect Git’s configured push destination. [TOOL-156](../work/TOOL-156-january-major-removals.md#possible-default-changes) owns the approved switch to requested-only by default in the next major.

## Flow

1. The [CLI](../../command-line-tools/tagger-cli/src/commonMain/kotlin/com/zegreatrob/tools/tagger/cli/Tag.kt) accepts `--push-scope=requested` or `all`. The [Action](../../action.yml) forwards a supplied tag input. The [plugin](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/TaggerPlugin.kt) wires the extension provider to the tag task. Both paths inherit `.tagger` pushScope when omitted.
2. [TaggerCore](../../tools/tagger-core/src/commonMain/kotlin/com/zegreatrob/tools/tagger/core/Tag.kt) resolves omitted scope to all and rejects other values. Preview and live calls share provenance, local retry and branch checks. Preview reports the policy before any write. A matching local tag skips publication.
3. [GitAdapter](../../tools/git-adapter/src/commonMain/kotlin/com/zegreatrob/tools/adapter/git/GitAdapter.kt) keeps `git push --tags` for all. Requested reads Git’s branch pushRemote, remote.pushDefault and branch remote in precedence order, then uses the sole remote or configured origin, an explicit tag refspec and `--no-follow-tags`. The [guide](../../tools/tagger-guide/src/commonMain/resources/help/tagger-guide.md#choose-which-tags-to-push) explains destination and retry limits.

## Constraints and acceptance evidence

- Use disposable local bare remotes. Start with main tracking origin/main, an annotated baseline tag on an ancestor and an empty second remote named releases. Calculate a stable version with required provenance. Compare with and without a local unpublished tag on another commit, each with remote.pushDefault unset and set to releases.
- Run each case with scope omitted and with the opt-in. With no scope configured, expect all missing tags at the selected receiver. With the opt-in, expect only the requested tag added, even when the receiver lacks the baseline. The other receiver must stay unchanged. Include an unrelated annotated tag eligible for Git’s follow-tags behavior.
- For each case compare preview and live status with all local and receiver refs and peeled commits. Preview must leave refs unchanged and accurately describe the approved scope and destination policy. Verify the requested annotated tag reaches the intended commit and check the entire ref delta against that policy.
- Preserve no writes on a mismatched record. Verify a same-commit retry independently with an empty receiver. Keep the distinction between local success and confirmed remote delivery.

## Defect escape

The [shared success cases](../../tools-tests/tagger-test/src/commonMain/kotlin/com/zegreatrob/tools/tagger/TagTestSpec.kt) check the requested local tag. [ordinaryTagReachesOrigin](../../command-line-tools/tagger-cli/src/jvmTest/kotlin/com/zegreatrob/tools/tagger/cli/TaggerActionTest.kt) checks the requested remote commit. Neither exposes additional tags or a different configured destination. See [dryRunAndRequestedPushExcludeOtherTagsAtConfiguredDestination and dryRunAndDefaultPushIncludeUnpublishedTagsAtConfiguredDestination](../../command-line-tools/tagger-cli/src/commonTest/kotlin/com/zegreatrob/tools/tagger/cli/TagCommandTest.kt) to compare the preview with actual receiver changes in the redirected case with an unpublished tag.

## Outcome

The [Tagger guide](../../tools/tagger-guide/src/commonMain/resources/help/tagger-guide.md#choose-which-tags-to-push) shows how to preview and restrict publication today in a local build. Unconfigured callers still push all tags. [TOOL-156](../work/TOOL-156-january-major-removals.md#possible-default-changes) tracks shipped versions and the next major default.

### Test walkthrough

1. The [Action tests](../../command-line-tools/tagger-cli/src/jvmTest/kotlin/com/zegreatrob/tools/tagger/cli/TaggerActionTest.kt) `omittedScopeInheritsRequestedFromSettings` and `requestedInputOverridesAllTagsSetting` require the new tag at HEAD without private-note. The [shared requestedScopeLeavesUnpublishedBaselineLocal](../../tools-tests/tagger-test/src/commonMain/kotlin/com/zegreatrob/tools/tagger/TagTestSpec.kt) catches dropped CLI or Gradle settings by requiring both tags locally and only the new tag on the receiver.
2. In [TagCommandTest](../../command-line-tools/tagger-cli/src/commonTest/kotlin/com/zegreatrob/tools/tagger/cli/TagCommandTest.kt), `dryRunRejectsVersionThatDoesNotMatchCalculation` checks both versions in the error and unchanged tag lists. `dryRunReportsSkippedPushWhenTagAlreadyExistsLocally` requires an explicit skip and an empty receiver.
3. The two redirected cases in Defect escape compare all refs before and after preview, then compare releases with the expected local tag objects. Following extra tags, pushing to origin or peeling to the wrong commit fails the comparison. `emptyPushDefaultDoesNotFallBackToOriginForRequestedTag` requires failure before even a local tag is added.

## Execution log

- 2026-12-21 — [TOOL-192](TOOL-192-tagger-push-scope.md#local-measurements) reproduced a successful verified 1.2.1 push that also sent private-note to origin. With remote.pushDefault set to releases, that empty receiver gained 1.2.0, 1.2.1 and private-note while origin stayed unchanged. Preview named only 1.2.1 and origin in both cases. Downstream reliance remains unknown.
- 2026-12-21 — RoB approved requested-only publication with Git selecting the destination. Make it opt-in by argument in this major and the default in the next. The argument spelling is proposed. The decision does not settle whether to retain an explicit all-tags mode after the switch.

- 2026-12-21 — JVM CLI, Git 2.56.1, disposable bare origin and releases. All eight combinations above passed with push.followTags enabled and an annotated 1.2.0 eligible for following. Compared complete for-each-ref inventories with object and peeled IDs. Preview and live exited 0. Only the checkout and selected receiver gained 1.2.1 at HEAD. Default also sent 1.2.0 and private-note when present. Both mismatch paths exited 1 with no changes. Redirecting a same-commit retry to empty releases left it empty.
- The [local Action test](../../command-line-tools/tagger-cli/src/jvmTest/kotlin/com/zegreatrob/tools/tagger/cli/TaggerActionTest.kt) `omittedScopeInheritsRequestedFromSettings` verifies file inheritance. `requestedInputOverridesAllTagsSetting` exposed private-note before forwarding the input. The [shared spec](../../tools-tests/tagger-test/src/commonMain/kotlin/com/zegreatrob/tools/tagger/TagTestSpec.kt) `requestedScopeLeavesUnpublishedBaselineLocal` checks the receiver and local tags through CLI flags, settings and Gradle TestKit. Both redirected preview tests compare the actual tag objects on releases and verify origin stays unchanged.
- Review found that treating an empty Git setting as unset could send a requested tag to origin. `emptyPushDefaultDoesNotFallBackToOriginForRequestedTag` reproduced that write. The adapter now preserves empty values and the core rejects a missing destination before tag creation. Repeated all eight cases. Independent destination review changed the patch (about a minute, token count unavailable).
- TestMints review separated calculation from the additional annotated tag to keep git describe from choosing a non-version baseline. The tag is present before both preview and push. IDEA inspections and formatting passed for both READMEs and the guide. Markdown links verified with the pre-existing TOOL-192 move staged.
- Delivered in dd261392. Full Gradle check passed with the existing TOOL-192 move and this card staged for link validation. Restored their original unstaged state afterward. Shipped consumer versions remain pending.
- 2026-12-21 — 0eb3407c unified preview and execution around Publication.All or Publication.Requested(remote). Reviewed the combined changes from dd261392 through closeout. Using git push --tags for both modes would publish unrelated tags. The explicit refspec and --no-follow-tags belong only to requested mode. Testmints review found no further changes needed. Local reports include JVM and Node CLI, packaged Action and Gradle TestKit. GitHub main was still at 33cd16f2, the parent of dd261392. No release version inferred.
