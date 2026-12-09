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
- **Build verified through the snapshot path.** The [hardening Build run](https://github.com/robertfmurdock/ze-great-tools/actions/runs/43306318419) passed and skipped the stable release summary. Stable publication remains open for closeout. A normal stable Build run must show that the published artifacts are signed and the published npm package has provenance.
- **Maintenance PR creation and automerge remain open for closeout.** Each maintenance workflow needs an ordinary hosted run that generates changes and creates a PR. Capture the PR and evidence that automerge was enabled or completed. A successful run without changes leaves those write paths unexercised.

## Plan

1. **Collect hosted compatibility evidence.** The contributor resuming TOOL-66 should first check existing post-hardening Build runs, published artifacts, and maintenance PRs against the acceptance criteria above. If qualifying evidence is missing, the repository maintainer can verify the next normal stable release and the next run of each maintenance workflow that creates a PR. Those eligible events are the blocker only where existing evidence is insufficient.
2. **Close out TOOL-66.** Once the evidence is complete, record it, review the integrated change, and add the component map and test walkthrough before archiving.

## Execution log

- Established the advisory Scorecard baseline. The initial hosted SARIF identified token-permission issues, mutable action references, the floating npm install, and dependency advisories.
- Landed read-only workflow defaults with narrowly scoped job grants and release credentials. Pinned external actions in the Build, Gradle Update, Update Gradle Wrapper, and GitHub Action test workflows and in the root composite action. The hosted comparison and remaining compatibility checks are recorded above.
- The [Tagger action smoke test](https://github.com/robertfmurdock/ze-great-tools/actions/runs/43306318421) failed with `option --force-snapshot requires a value`. The [pre-hardening run](https://github.com/robertfmurdock/ze-great-tools/actions/runs/43281504161) showed the same failure. The [Tagger wrapper work card](../work_completed/TOOL-50-create-github-action-wrapper.md#tagger-smoke-test-addendum) records the fix.
