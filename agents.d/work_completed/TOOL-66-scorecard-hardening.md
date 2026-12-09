# TOOL-66 — Scorecard hardening

**Work card protocol: 4**

## Goal

Reduce GitHub Actions supply-chain risk while preserving direct pushes to main and the existing release and maintenance flows.

## Flow

- [OpenSSF Scorecard](../../.github/workflows/scorecard.yml) runs on its schedule, a push to main that changes its workflow, or manual dispatch. It checks the repository and uploads `scorecard-sarif` with five-day retention and public API publishing disabled. The artifact is available for advisory review.
- A branch push or manual dispatch starts [Build](../../.github/workflows/main.yml). Build calculates the version and passes it to `./gradlew check` and `./gradlew release`. The build job retains contents write for releases and ID-token write for npm provenance. The Gradle release step receives signing and Sonatype credentials. A stable release exercises publication.
- A scheduled or manually dispatched [Gradle Update](../../.github/workflows/gradle-update.yml) or [Update Gradle Wrapper](../../.github/workflows/update-gradle-wrapper.yml) run passes generated changes to the PR creation step. Both workflows use SSH for checkout and a PAT to enable automerge on newly created PRs. Gradle Update also uses the PAT to create its PR. Update Gradle Wrapper grants its job contents and pull-requests write so it can create its PR with the GitHub token.

## Constraints and acceptance evidence

- Keep Build as the only required check. The initial CLI baseline was 4.6/10, with Code-Review at 0/10 and Branch-Protection at 3/10. The trunk workflow accepts those deductions. Dependency advisories and the floating npm installation are deferred.
- **Scorecard verified.** The [first hosted run](https://github.com/robertfmurdock/ze-great-tools/actions/runs/43305542964) produced SARIF with 30 findings. The [post-hardening run](https://github.com/robertfmurdock/ze-great-tools/actions/runs/43306654638) reported nine. The three token-permission findings and all action-pin findings cleared. The report emitted no findings for the retained job-level permissions. Pinned-Dependencies rose from 1/10 to 9/10. The floating npm install remained flagged.
## Outcome

The hardening shipped in [the Scorecard setup](https://github.com/robertfmurdock/ze-great-tools/commit/bfc4e4351320c02022fb4df1cacdcd35c6d3b3e8) and [the permission and pinning changes](https://github.com/robertfmurdock/ze-great-tools/commit/77e602515ec53ec72ac5c6d8ebf344db7ba81982). Hosted evidence confirmed stable publication, maintenance PR creation, and automerge under the scoped permissions.

## Component map

- **OpenSSF Scorecard** invokes the pinned scanner and requires the pinned upload step to find the SARIF output. The artifact is the handoff to maintainers.
- **Build** uses pinned setup and artifact actions. Its release job grants GitHub contents write and npm OIDC access, then gives signing and Sonatype credentials to the Gradle release step. The root [Tagger composite action](../../action.yml) pins Node setup. Its original standalone test workflow was replaced by the Build smoke check that calls the composite action and checks its version and snapshot outputs.
- **Gradle Update** passes the dependency and lockfile changes to the pinned PR action with a PAT. **Update Gradle Wrapper** validates the generated wrapper and passes wrapper and lockfile changes to the same pinned action with the write-enabled GitHub token. Both pass the new PR number to the PAT-backed automerge step only when the action reports a newly created PR.

## Test walkthrough

- **OpenSSF Scorecard** completed the hosted rerun linked above. The recorded SARIF comparison exercises the reporting boundary and shows the targeted findings clearing. The remaining findings are advisory.
- **Build** passed on [the hardening revision](https://github.com/robertfmurdock/ze-great-tools/actions/runs/43306318419) with the stable summary skipped. The [4.0.2 Build](https://github.com/robertfmurdock/ze-great-tools/actions/runs/48383515053) passed the Tagger output checks, ran Gradle signing and Sonatype publication, and published the [stable GitHub release](https://github.com/robertfmurdock/ze-great-tools/releases/tag/4.0.2). Maven Central serves PGP signature files for the [Tagger plugin](https://repo.maven.apache.org/maven2/com/zegreatrob/tools/tagger-plugin/4.0.2/tagger-plugin-4.0.2.jar.asc) and [Digger plugin](https://repo.maven.apache.org/maven2/com/zegreatrob/tools/digger-plugin/4.0.2/digger-plugin-4.0.2.jar.asc). The npm provenance statements name the 4.0.2 [Tagger](https://registry.npmjs.org/-/npm/v1/attestations/@continuous-excellence%2ftagger@4.0.2) and [Digger](https://registry.npmjs.org/-/npm/v1/attestations/@continuous-excellence%2fdigger@4.0.2) packages and point to that Build invocation. The registry check confirmed signature file availability and inspected the attestation contents.
- **Gradle Update** succeeded on its [scheduled run](https://github.com/robertfmurdock/ze-great-tools/actions/runs/43320352052). PR creation and automerge both ran successfully. [PR #395](https://github.com/robertfmurdock/ze-great-tools/pull/395) records auto-rebase being enabled and the merge.
- **Update Gradle Wrapper** succeeded on its [scheduled run](https://github.com/robertfmurdock/ze-great-tools/actions/runs/43308420442) at the hardening revision. Wrapper validation, PR creation, and automerge all ran successfully. [PR #394](https://github.com/robertfmurdock/ze-great-tools/pull/394) records auto-rebase being enabled and the merge. The two maintenance runs exercise the changed write paths. The no-change case follows the existing creation guard in each workflow.

## Execution log

- Established the advisory Scorecard baseline. The initial hosted SARIF identified token-permission issues, mutable action references, the floating npm install, and dependency advisories.
- Landed read-only workflow defaults with narrowly scoped job grants and release credentials. Pinned external actions in the Build, Gradle Update, Update Gradle Wrapper, and GitHub Action test workflows and in the root composite action. The hosted comparison is recorded above.
- The [Tagger action smoke test](https://github.com/robertfmurdock/ze-great-tools/actions/runs/43306318421) failed with `option --force-snapshot requires a value`. The [pre-hardening run](https://github.com/robertfmurdock/ze-great-tools/actions/runs/43281504161) showed the same failure. The [Tagger wrapper work card](TOOL-50-create-github-action-wrapper.md#tagger-smoke-test-addendum) records the fix.
- Reviewed the setup and hardening diffs and traced the current workflows from trigger through publication or PR creation. The hosted release and maintenance evidence satisfied the compatibility checks. The closeout required only this card update.
