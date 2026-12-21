# TOOL-192 — Assess which tags Tagger publishes for a verified version

**Work card protocol: 6**

## Goal

Determine whether a successful provenance check gives callers enough information about which refs and destination a tag operation can change. RoB owns any change to push scope or compatibility.

## Flow and component map

[Preview](../../command-line-tools/tagger-cli/src/commonMain/kotlin/com/zegreatrob/tools/tagger/cli/Tag.kt) names one tag and origin. [TaggerCore](../../tools/tagger-core/src/commonMain/kotlin/com/zegreatrob/tools/tagger/core/Tag.kt) verifies the requested pair and creates an annotated tag. [GitAdapter.pushTags](../../tools/git-adapter/src/commonMain/kotlin/com/zegreatrob/tools/adapter/git/GitAdapter.kt) runs git push --tags without specifying a remote. Git selects the destination. Preview bypasses verification and push selection.

## Evidence and test walkthrough

The [shared TagTestSpec](../../tools-tests/tagger-test/src/commonMain/kotlin/com/zegreatrob/tools/tagger/TagTestSpec.kt) cases `whenUserNameAndEmailAreConfiguredTagWillTagAndPush` and `whenUserNameAndEmailAreParametersTagWillTagAndPush` check success and the local tag at HEAD. A skipped push could pass both. [ordinaryTagReachesOrigin](../../command-line-tools/tagger-cli/src/jvmTest/kotlin/com/zegreatrob/tools/tagger/cli/TaggerActionTest.kt) peels the requested remote tag. [movementDuringAnnotatedTagCreationLeavesBothTagsOnVerifiedCommit](../../command-line-tools/tagger-cli/src/commonTest/kotlin/com/zegreatrob/tools/tagger/cli/TagCommandTest.kt) checks the verified commit locally and on origin after HEAD moves. Extra tags would pass all four.

### Local measurements

Installed JVM CLI at `c0e165fd3f`, Git 2.56.1, file transport only, disposable bare receivers. Each fresh clean main tracked origin/main. With or without a local lightweight tag on HEAD~1, `calculate-version --release-branch main --provenance required` recorded stable 1.2.1 at HEAD. Ran `tag` with the same settings and `--version 1.2.1`, first with `--dry-run true`, then live.

Complete `git show-ref --head -d` inventories, abbreviated IDs. Before each run the checkout and origin had HEAD and refs/heads/main at `c0e165fd3f`. The checkout also had refs/remotes/origin/{HEAD,main} there. The releases receiver was empty with unborn main. All non-tag refs stayed unchanged. Tag keys under refs/tags/ are:

- B = 1.2.0 object `1f884d59ca` peeled to `5611f24fbb` (HEAD~3).
- P = private-note directly at `08b2cb0341` (HEAD~1).
- V = 1.2.1 object `9bebb61079` peeled to `c0e165fd3f`.

Every preview exited 0, named only 1.2.1 at HEAD on main, printed “Would push to remote 'origin'.” and changed no refs. All four live commands printed `Success!` and exited 0.

| remote.pushDefault | Checkout before → after | origin before → after | releases before → after |
| --- | --- | --- | --- |
| unset | B → B V | B → B V | ∅ → ∅ |
| unset | B P → B P V | B → B P V | ∅ → ∅ |
| releases | B → B V | B → B | ∅ → B V |
| releases | B P → B P V | B → B | ∅ → B P V |

- **Mismatch.** From the last row's starting state, requested 1.2.2 against the 1.2.1 record. Preview again named origin and the requested version (0). Live reported expected 1.2.1, got 1.2.2 at the same commit (1). Both left all three inventories unchanged.
- **Retry.** After row one, set remote.pushDefault to releases and repeated the verified 1.2.1 command. It returned `Success!` (0) with all inventories unchanged and releases still empty. The same-commit return precedes tag creation and push.

## Outcome

No. Verification binds the requested version to a commit. A fresh push can also publish unrelated tags and reach a different receiver than preview names. The [guide](../../tools/tagger-guide/src/commonMain/resources/help/tagger-guide.md) limits verification to source identity and explains retry, but does not describe those extra writes. The [CLI README](../../command-line-tools/tagger-cli/README.md) and [plugin README](../../tools/tagger-plugin/README.md) describe pushing a tag back to the repository. CLI troubleshooting shows `git push --tags` in an error. Neither those sources nor the [Action inputs](../../action.yml) establish a compatibility promise to publish all tags, restrict publication to one, or force origin. These local observations cannot establish downstream reliance. RoB retains the scope and compatibility decision. [TOOL-195](../work/TOOL-195-tagger-publication-scope.md) carries the publication cases, open decisions and preview checks into delivery.

## Execution log

2026-12-21 — [TOOL-164](../work_completed/TOOL-164-tagger-action-policy.md) checked the requested remote tag and [TOOL-165](../work_completed/TOOL-165-tagger-revision.md) checked the calculated pair. Neither establishes exclusivity. The broad push predates those changes. No unintended external publication was observed.

2026-12-21 — Reproduced both extra publication and destination divergence. Whole-card and Testmints review distinguished local assertions from receiver evidence. No implementation, test or policy changes.
