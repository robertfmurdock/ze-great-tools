---
load_when: adding or modifying GitHub Actions workflows
cost: ~1800 tokens
brief: thin YAML (GitHub-specific only), logic in Gradle tasks, local equivalence required
---

# GitHub Actions Playbook

## Purpose
Use GitHub Actions to provide the execution environment and report results. Follow [Let Gradle schedule the work](GRADLE_PLAYBOOK.md#let-gradle-schedule-the-work) when choosing workflow steps and Gradle entry points.

## When To Use
- Adding or modifying GitHub Actions workflows
- Moving CI logic between YAML and Gradle

## Critical Facts
- Workflow YAML is thin and declarative
- Business logic lives in `./gradlew` tasks, not workflow YAML
- All automation must run locally with equivalent behavior
- Failures must terminate with non-zero exit codes

## Constraints
- Use `run: ./gradlew <task>` instead of multi-line shell scripts
- YAML contains only GitHub-specific concerns:
  - Triggers, permissions, checkout/setup/auth
  - Artifact and PR plumbing
- Business rules and gating logic belong in Gradle tasks
- No non-trivial parsing/branching in workflow shell blocks
- Configuration values defined once (in Gradle, not duplicated in YAML)
- Required preconditions must fail explicitly (no silent skips)
- `GITHUB_STEP_SUMMARY` for diagnostics only, not as failure substitute

## Key Files
- `.github/workflows/*.yml` — workflow orchestration only
- Gradle task definitions — actual automation logic

## Decisions
- Actions owns runner selection, permissions and GitHub integration. Gradle owns build orchestration.
- Repository policy independent of GitHub event payload shape where possible

## Common Mistakes
- Duplicating configuration values in YAML and Gradle
- Embedding business logic in workflow shell blocks
- Silent failures when preconditions missing
- Using `GITHUB_STEP_SUMMARY` instead of failing the run

## Validation
- Test workflow syntax with `workflow_dispatch`
- Test automation logic locally via Gradle first
- Verify the same Gradle entry points produce equivalent results locally

## Change Reporting
Report for each workflow change:
- What moved out of YAML and destination
- Which Gradle tasks now own decision logic
- Which Gradle invocations were added or removed and why any new boundary is necessary
- Local command for dry-run verification

## Release checks

Put every ordinary release prerequisite in the Build step's Gradle `check` graph. This is the invocation monitored by GitHub Checks and included in test reporting. Verify that `check` selects the work even without dashboard reporting tasks. Keep publication side effects in the release and distribution steps.

## Planned Tools publication

Full publication remains the default. After the Tools pause expires, the maintainer can set the repository Actions variable `PLANNED_PUBLICATION` to `true` for stable releases. Clear it to resume full publication at the next fresh stable version. Never rebuild a partially deployed version. Keep the existing aggregate comparison, Tagger decision, native checks, downloads, npm and Dashboard steps.

For local verification, use the [workflow](../../.github/workflows/main.yml) checkout and staged inputs. Set `TAGGER_VERSION` to the fresh candidate, `PREVIOUS_VERSION` to the previous tag and `PREVIOUS_ASSETS` to the absolute directory containing the successful release listing and downloaded files. `previewPublication --require-listing` refreshes distribution history when previous assets are configured. Use `./gradlew stageDistributionHistory` alone for diagnosis. Only a confirmed first release uses `PUBLICATION_ABSENCE=first-release` with both previous variables unset. From the repository root run:

```sh
./gradlew saveCandidateFingerprints -Pversion="$TAGGER_VERSION" --no-configuration-cache
./gradlew previewPublication --candidate="$TAGGER_VERSION" --require-listing --prepare -Pversion="${PREVIOUS_VERSION:-0.0.0}" --no-configuration-cache
./gradlew generatePublicationVersions -PplannedPublication=true -Pversion="$TAGGER_VERSION" --no-configuration-cache
./gradlew releaseAndDistribute -I gradle/release.init.gradle.kts --parallel --continue --dry-run -PplannedPublication=true -Pversion="$TAGGER_VERSION" --no-configuration-cache
```

Keep the same checkout and inputs throughout. The first step preserves the uniform comparison assets. Preview owns selective and full recovery decisions. The third step verifies assigned metadata and writes the consumer record. The last step checks the plan and selects publication tasks without uploading. Retry uncertain retrieval from a clean staging directory. Never substitute an absence override or fall back to full publication on retrieval failure.

## Stable distribution

The root `release` publishes one GitHub release. Tagger checks the uploaded asset set and SHA-256 values before publishing its draft. The release includes the version record, fingerprints, CLI downloads, npm tarballs, Dashboard JAR and, when Central has additions, `central.zip` from the same signed Gradle publications. Keep signing credentials and `GITHUB_SHA` available during preparation. Snapshots retain their earlier workflow.

The [commit workflow](../../.github/workflows/main.yml) asks Gradle for one stable release and distribution graph. Keep the earlier monitored Linux check and the Tagger smoke test. For a fresh stable candidate in that workspace, inspect the graph without uploading:

```sh
./gradlew releaseAndDistribute -I gradle/release.init.gradle.kts --parallel --continue --dry-run \
  -Pversion="$TAGGER_VERSION" -PplannedPublication="$PLANNED_PUBLICATION" --no-configuration-cache
```

The combined command tags and publishes when run without `--dry-run`. Supply credentials as in the workflow. The [release init script](../../gradle/release.init.gradle.kts) strips registry and signing variables from Gradle fork tasks across the composite. The Gradle process itself still receives them.

The tag waits for verification and assembly. Each destination stages only after `githubReleasePublish` succeeds. Portal publisher selection uses the pause policy or planned assignments during configuration, then checks the published record and uniform inventory before upload. A failure leaves unrelated branches eligible with `--continue`. The GitHub publication output gates the release summary and status writes even if a registry fails. Missing channel success then counts as failure. Central maintains its own delivery history.

The standalone `release` command retains its original scope. `distributeRelease` remains available for all-channel distribution after publication in the original workspace with the same `PLANNED_PUBLICATION` setting.

### Retry one channel

Check out the exact tag with authenticated `gh`. Inspect the failed step and registry first. Never rerun release or create another tag to repair delivery. Add `-Pversion=X.Y.Z --no-configuration-cache` to each command. For Tools Portal and Dashboard, run the stage command first and stop on failure. Central and npm automatically stage fresh inputs.

| Destination | Stage | Deliver | Retry considerations |
| --- | --- | --- | --- |
| Central | Automatic (`stageCentral`) | `:tools:distributeCentral` | Requires Sonatype credentials and GitHub status write access. See below. |
| Tools Portal | `stagePortal` | `:tools:distributePortal` | Use signing and Portal credentials. Verify published markers and pending reviews. Exclude already confirmed publishers with scoped `-x :tools:<project>:publishPlugins` only for an authorized manual partial retry. |
| Dashboard | `stageDashboard` | `:tools-plugins:release` | Use Portal credentials. Check pending review before retrying. |
| npm | Automatic (`stageNpm`) | `distributeNpm` | Use the authorized provenance environment. Matching tarball integrity skips an existing version. A mismatch blocks delivery. |

Portal publishing runs the Gradle publisher on the tagged checkout and checks the implementation JAR against the archived binary. Central and npm use the downloaded bytes directly. Verify the workflow step and [commit statuses](https://docs.github.com/en/rest/commits/statuses) under `distribution/X.Y.Z/<destination>`. Success reports channel completion. Confirm public availability separately. After a manual Portal repair, record success only when the entire selected set is confirmed.

Selective CI requires successful Central and Tools Portal status for each retained origin on its own channel. Missing or uncertain evidence blocks retention. Inspect the original deployment. Do not trigger a full release to clear an unknown status. Pre-rollout versions lack this history. Keep the normal full publication default for the first eligible stable release to establish the archive and delivery evidence. The existing quota pause and full fallback for unusable release records remain in effect.

## Maven incident recovery

A fresh Central delivery records pending before opening Nexus staging, then success after close and release. An interrupted run stays pending. A successful replay skips uploads. A paused or all-retained release has no candidate Central deployment. GitHub archival and previews do not publish files to Central. An actual retry can consume [Central publishing quota](https://central.sonatype.org/publish/maven-central-publishing-limits/).

1. Select the actual published Tools BOM version from the record. Run `./gradlew :tools:previewMavenRecovery --bom=X.Y.Z`. It follows POM and Gradle references to the original release for each version. Check missing assets, access and release history. Never substitute a rebuild.
2. PRESENT means matching payloads and signatures. MISSING requires absence of expected files and the version directory. CONFLICT means differing bytes. UNCERTAIN includes partial results and retrieval errors. Resolve blockers first. Check [OSSRH staging repositories](https://central.sonatype.org/publish/publish-portal-ossrh-staging-api/) and [Portal deployment state](https://central.sonatype.org/publish/publish-portal-api/). Wait for propagation and exclude concurrent publishers. Public 404s cannot rule out pending work.
3. Only after incident authorization and staging clearance, with `SONATYPE_USERNAME` and `SONATYPE_PASSWORD`, choose the affected scope. For just a published BOM graph run `./gradlew :tools:previewMavenRecovery --bom=X.Y.Z --staging-clear :tools:retryMaven --no-configuration-cache`. This does not certify other coordinates. To reconcile a whole deployment including an absent BOM, check out that tag and run `./gradlew :tools:prepareCentralDistribution --staging-clear :tools:distributeCentral -Pversion=X.Y.Z --no-configuration-cache`. This checks all selected coordinates and records success after reconciliation. Do not exclude tasks. Append `--dry-run` to inspect either graph without sending files.
4. On interruption inspect staging before another attempt. After propagation repeat preview and resolve affected dependencies from a fresh consumer using the original BOM. Escalate persistent discrepancies to Sonatype.
