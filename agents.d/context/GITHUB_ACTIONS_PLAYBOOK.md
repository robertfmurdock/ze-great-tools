---
load_when: adding or modifying GitHub Actions workflows
cost: ~500 tokens
brief: thin YAML (GitHub-specific only), logic in Gradle tasks, local equivalence required
---

# GitHub Actions Playbook

## Purpose
Orchestrate CI/CD via GitHub Actions while keeping logic in Gradle tasks.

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
- GitHub Actions = orchestrator, not implementation surface
- Repository policy independent of GitHub event payload shape where possible

## Common Mistakes
- Duplicating configuration values in YAML and Gradle
- Embedding business logic in workflow shell blocks
- Silent failures when preconditions missing
- Using `GITHUB_STEP_SUMMARY` instead of failing the run

## Validation
- Test workflow syntax with `workflow_dispatch`
- Test automation logic locally via Gradle first
- Verify local command sequence produces equivalent results

## Change Reporting
Report for each workflow change:
- What moved out of YAML and destination
- Which Gradle tasks now own decision logic
- Local command for dry-run verification

## Release checks

Put every ordinary release prerequisite in the Build step's Gradle `check` graph. This is the invocation monitored by GitHub Checks and included in test reporting. Verify that `check` selects the work even without dashboard reporting tasks. Keep publishing side effects in Release.

## Planned Tools publication

Full publication remains the default. After the Tools pause expires, the maintainer can set the repository Actions variable `PLANNED_PUBLICATION` to `true` for stable releases. Clear it to resume full publication at the next fresh stable version. Never reuse a partially deployed version. Keep the existing aggregate comparison, Tagger decision, native checks, downloads, npm and Dashboard steps.

For local verification, use the [workflow](../../.github/workflows/main.yml) checkout and staged inputs. Set `TAGGER_VERSION` to the fresh candidate, `PREVIOUS_VERSION` to the previous tag and `PREVIOUS_ASSETS` to the absolute directory containing the successful release listing and downloaded files. Only a confirmed first release uses `PUBLICATION_ABSENCE=first-release` with both previous variables unset. From the repository root run:

```sh
./gradlew saveCandidateFingerprints -Pversion="$TAGGER_VERSION" --no-configuration-cache
./gradlew previewPublication --candidate="$TAGGER_VERSION" --require-listing --prepare -Pversion="${PREVIOUS_VERSION:-0.0.0}" --no-configuration-cache
./gradlew generatePublicationVersions -PplannedPublication=true -Pversion="$TAGGER_VERSION" --no-configuration-cache
./gradlew release --dry-run -PplannedPublication=true -Pversion="$TAGGER_VERSION" --no-configuration-cache
```

Keep the same checkout and inputs throughout. The first step preserves the uniform comparison assets. Preview owns selective and full recovery decisions. The third step verifies assigned metadata and writes the consumer record. The last step checks the plan and selects publication tasks without uploading. Retry uncertain retrieval from a clean staging directory. Never substitute an absence override or fall back to full publication on retrieval failure.

## Maven incident recovery

Use full publication for the first eligible stable release to establish archived origins before retaining versions. Stable Tools staging now requires the checkout revision in `GITHUB_SHA`, signing credentials and authenticated `gh` with repository write access. Keep the separate `maven-X.Y.Z` GitHub drafts unpublished and intact. Each holds a signed deployment in `central.zip`. They are independent of the normal tagged comparison release. An existing draft blocks another deployment at that version. Investigate the original attempt.

1. Select the published Tools BOM version from the consumer record. A paused release or unchanged BOM may point to an earlier version. From the root run `./gradlew :tools:previewMavenRecovery --bom=X.Y.Z`. It reads the draft for each origin in the BOM graph, including platform variants. Coordinates outside that graph are excluded. A missing archive (including pre-rollout versions) requires checking access and release history. Never substitute rebuilt artifacts.
2. PRESENT means matching payloads and signatures. MISSING requires absence of the expected files and version directory. CONFLICT means different bytes. UNCERTAIN includes partial results and retrieval errors. Resolve any blockers first. Confirm the original BOM is present. Drafts remain mutable to writers. Compare the source revision and GitHub asset digest against the original release log. Check [OSSRH staging repositories](https://central.sonatype.org/publish/publish-portal-ossrh-staging-api/) and [Portal deployment state](https://central.sonatype.org/publish/publish-portal-api/). Wait for propagation. Coordinate with other publishers. If any deployment might still complete, investigate that deployment before authorizing another. Never overwrite or delete published coordinates.
3. Only after incident authorization and confirmation of no pending work, with the usual `SONATYPE_USERNAME` and `SONATYPE_PASSWORD`, run `./gradlew :tools:previewMavenRecovery --bom=X.Y.Z --staging-clear :tools:retryMaven --no-configuration-cache`. This reruns the preview before opening fresh staging. Do not set a build version, exclude tasks, run a release or retag. To inspect the graph without executing it, append `--dry-run`.
4. On interruption, inspect the new staging ID and Portal before any further attempt. After propagation, repeat the read-only preview and resolve affected dependencies from a fresh consumer using the original BOM. Escalate persistent discrepancies to Sonatype.
