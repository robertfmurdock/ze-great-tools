# TOOL-156 — Remove approved compatibility paths at the January 2027 major release

**Work card protocol: 7**

## Goal

Let migrated callers upgrade safely. RoB decides each removal or breaking default change.
Keep all current-major releases compatible. No candidate below is approved by inclusion.

Deliver upgrade guidance with the major release so callers can identify changes and retained behavior even if no candidate qualifies.

## Flow

1. A contributor delivering a replacement from the [assessment inventory](../work_completed/TOOL-155-plan-january-major-release-assessments.md#inventory) links the implementation card here and back. Update the candidate as evidence arrives.
2. At the major boundary, reconcile each old contract with the released replacement and RoB’s explicit decision. Defer incomplete or rejected items with reasons.
3. For approved, ready items only, remove the obsolete path and its dedicated tests together. An upgrading caller follows the migration guide and gets the intended result on the new major.

## Compatible additions

- [TOOL-322](../work_completed/TOOL-322-digger-release-boundary.md) — RoB approved including the previous release tag name and commit ID by default in both current and historical Digger reports. Verify current-major compatibility and document any migration needed at the major boundary.

- Agent workflows include optional skills ([TOOL-310](../work_completed/TOOL-310-digger-skill.md), [TOOL-311](../work_completed/TOOL-311-tagger-skill.md), [TOOL-312](../work_completed/TOOL-312-project-skills.md)), compact release and card queries ([TOOL-315](../work_completed/TOOL-315-digger-release-query.md), [TOOL-316](../work_completed/TOOL-316-bounded-work-card-list.md)) and Digger commit evidence ([TOOL-318](../work_completed/TOOL-318-digger-commit-evidence.md)). Preserve existing commands, default payloads and Kotlin callers. No removal or default change proposed.

- [TOOL-297](../work_completed/TOOL-297-configurable-card-checks.md) adds opt-in Work Cards field checks. Keep existing field declarations and unconfigured checks working. No default change or removal proposed.

- [TOOL-291](../work_completed/TOOL-291-warnings-as-errors.md) warns on the current major when callers omit a setting whose default is approved to switch (Tagger push scope, Digger fresh tags, Fingerprint Maven inclusion and selection) or use Work Cards `--completion`. Callers can enforce migration with `warningsAsErrors`. At the boundary, remove each warning with its emission test when its default switches.
- [TOOL-278](../work_completed/TOOL-278-fingerprint-archive-planning-api.md) narrowed the unshipped archive planning experiment. No shipped API removal or default switch proposed.

- [TOOL-272](../work_completed/TOOL-272-plugin-release-orchestration.md) uses [staged comparison assets](../../tools/fingerprint-plugin/README.md#compare-a-release) and [verified draft notes and asset digests](../../tools/tagger-plugin/README.md#verify-and-resume-a-github-draft). Replay the Tools comparison and signed recovery rehearsal alongside unchanged callers. No default switch.

- [TOOL-271](../work_completed/TOOL-271-dogfood-major-defaults.md) exercises fresh Digger tags, required Tagger provenance, requested push scope, Maven inclusion and independent project selection in Tools. Repeat the strict signed rehearsal with the same setting through release and Portal resume. This is checkout evidence only. Keep the shipped and major candidate checks below.

- RoB clarified on 2026-12-22 that TestMints will not use selective delivery before Tools v6. For any delivered opt-ins, carry the consumer setup and recovery examples for marker verification [TOOL-263](../work_completed/TOOL-263-portal-marker-evidence.md), clean restore [TOOL-264](../work_completed/TOOL-264-restore-selective-release.md), Central [TOOL-265](../work_completed/TOOL-265-central-selective-resume.md), Portal [TOOL-266](../work_completed/TOOL-266-portal-selective-resume.md) and draft verification [TOOL-267](../work_completed/TOOL-267-verify-release-draft.md) into candidate checks. Replay the integrated workflow [TOOL-268](../work_completed/TOOL-268-hosted-selective-verification.md). Check unchanged callers and signed-v1 separately. No v6 release prerequisite, default change or TestMints rollout is implied.

- Approved opt-in signed selective release work from [TOOL-255](../work_completed/TOOL-255-signed-selective-release.md) covers [trusted delivery](../work_completed/TOOL-258-signed-delivery-evidence.md) and [retry after re-signing](../work_completed/TOOL-259-signed-staging-retry.md). Check signed and unsigned replay separately. No default change proposed.

- [TOOL-274](../work_completed/TOOL-274-fingerprint-tools-distribution.md) adds [published release recovery](../../tools/fingerprint-plugin/README.md#retry-delivery-from-a-published-release). Replay deferred catch-up alongside protected attempts on the candidate. No default switch.

- [TOOL-275](../work_completed/TOOL-275-tools-selective-publication.md) uses one root declaration and two selective requests in Tools. Carry the resulting client example and unchanged-caller checks into candidate verification. No default switch or removal approved.

- [TOOL-276](../work_completed/TOOL-276-fingerprint-delivery-api.md) narrowed recovery before its first release. Replay the typed history example and the unchanged protected attempt. No shipped path needs removal or a default switch.
- Selective release targets [one root opt-in and two requests](../work_completed/TOOL-249-selective-release-workflow.md). Carry the delivered examples for [portable records](../work_completed/TOOL-243-selective-release-record.md), [local retry](../work_completed/TOOL-244-resume-selective-staging.md), [version references](../work_completed/TOOL-245-selective-version-references.md), [root staging](../work_completed/TOOL-246-root-selective-publication.md), [verified baselines](../work_completed/TOOL-247-verified-release-baseline.md) and [distribution](../work_completed/TOOL-248-selective-release-delivery.md) into the candidate check. Verify ordinary publication remains unchanged. No removal or selective default approved.
- [TOOL-253](../work_completed/TOOL-253-selective-comparison-handoff.md) exports the comparison version during stable verification. Carry the simplified example and explicit local planning control into candidate verification.
- [TOOL-242](../work_completed/TOOL-242-stage-selective-plugin-update.md) adds opt-in [planning and local staging](../../docs/fingerprint-plugin-bom.md#6-plan-and-stage-a-selective-update-locally). The TestKit baseline published normally without staging. At upgrade, repeat ordinary publication and selective replay with the released plugin. No default change or removal approved.
- [TOOL-237](../work_completed/TOOL-237-fingerprint-publication-selection.md) verified which Maven projects the caller selects. Carry its configurations into the [inclusion checks](#fingerprint-maven-inclusion). RoB approved independent Maven project selection for January.
- [TOOL-239](../work_completed/TOOL-239-tagger-asset-validation.md) verified existing caller wiring for required assets. Check the documented path and existing callers on the candidate. No earlier validation default approved.

## Candidate register

For each entry record affected users, interfaces and targets, old behavior, migration example, shipped versions and evidence for both paths, implementation card, removable code and tests, decision source and disposition. For defaults show how to opt into the future behavior before upgrading. Record unknowns explicitly.

Unverified leads from the checkout, both pending release proof, cleanup scope and decision:

- [TOOL-290](../work_completed/TOOL-290-tagger-task-inputs.md) — Migrate eager tag and release `version` assignments to `tagger { releaseVersion.set(providers.gradleProperty("candidate")) }` or the task's `versionProperty.set(...)`. Test with matching publication coordinates and a provider available at graph construction. Keep the String field and accessors for compiled callers. Compiler deprecation broke warnings-as-errors callers. Verify migration and shipped availability before deciding on warnings or removal.

- [Tagger](../work_completed/TOOL-157-assess-tagger.md) — [TaggerExtension.core](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/tagger/TaggerExtension.kt) exposes low-level operations. The in-tree compatibility fixture covers core.lastVersionAndTag() → lastVersionAndTag(). Configured calculateVersion() cannot replace arbitrary Git operations. External usage, shipped parity and approval remain unknown. Defer removal of the getter and its legacy test pending evidence.
- [Digger](../work_completed/TOOL-158-assess-digger.md) — [TOOL-91](../work_completed/TOOL-91-digger-multiple-story-ids-per-commit.md) deprecated Contribution.storyId. Kotlin JVM/JS and Gradle callers can use storyIds.ifEmpty { null }?.joinToString(", ") for the old display. Defer getter and deprecatedStoryIdJoinsTheStoryIds cleanup pending shipped consumer proof and RoB’s decision. Keep the joined JSON field and older-file fallback independently.
- [Work Cards](../work_completed/TOOL-159-assess-work-cards.md) — [archive ordering](../../tools/work-cards-plugin/README.md#order-by-completion) moves from `--completion=git` to `--sort=entered` and from `--completion=field:done` to `--sort=field:done`. [TOOL-120](../work_completed/TOOL-120-sort-work-cards-by-history.md) delivered both paths. npm 5.11.1 exercised both Git flags on Dashboard. Rename dates differ and the replacement dates active cards too. Defer removal of the CLI flag, settings key, Gradle task property and option, path history and legacy-only scenarios pending shipped migration evidence across targets, usage evidence and RoB’s decision. Keep shared Git execution and status history.

- Tagger warning format — shipped `calculate-version` warnings use `⚠️  ` or, for an unknown revert, no prefix, and `tag` skip messages have no prefix and use JSON code `TAG_ERROR`. The [warnings convention](../context/TOOL_DESIGN.md#warnings) prints `WARNING: ` and `WARNINGS_AS_ERRORS`. Callers that parse the old text would break. No change proposed or approved; RoB decides whether to align it at the major.
- Tagger `calculateVersion` order — with `warningsAsErrors` on and exporting, the Gradle task writes `TAGGER_VERSION` to `GITHUB_ENV` before it fails on a calculation warning. A step with `continue-on-error` leaves the rejected version for later steps. This predates [TOOL-291](../work_completed/TOOL-291-warnings-as-errors.md). No change proposed or approved.

- [Certifier](../work_completed/TOOL-177-verify-certifier-import.md) — RoB chose opt-in until the upcoming major on 2026-12-20. Gradle installCert callers can [enable verifyInstallation](../../tools/certifier-plugin/README.md) with one PEM, DER or single-certificate PKCS#7 input. The default can accept bundles and English alias conflicts, and fail localized repeats. Local TestKit covers both paths including defaultStillImportsFirstBundledCertificateAndAcceptsEnglishCollision. Shipped versions and external reliance unknown. Confirm the major default and any removal separately after release proof. Review the file-based import, validateResult and legacy-only scenario then. Preserve strict rotation, readback and property checks.

## Constraints and acceptance evidence

Follow [compatibility rules](../context/PLAYBOOK_CODE_STYLE.md#backward-compatibility). Link consumer evidence from actual current-major distributions for the old and migrated examples. Run the migrated examples against major candidates on affected platforms. Verify the intended break or default explicitly, preserve unrelated safeguards and exercise deferred paths. Check upgrade instructions against the same examples. Keep shared scenarios still protecting supported behavior.

## Plan

1. Reconcile the leads with implementation cards and shipping records as available. No assessment needs to wait for another.
2. Review readiness and decisions per item before cutting the major. If none qualify, state which contracts remain supported in the release guidance and verify the retained examples.
3. Deliver approved changes at the boundary, verify consumers and publish upgrade guidance with the release through the normal release process.

## Possible default changes

- [TOOL-296](../work_completed/TOOL-296-tagger-skip-status.md) adds an opt-in only. No default switch approved. Verify release availability and follow the [CI migration example](../../command-line-tools/tagger-cli/README.md#stop-publication-on-a-conflicting-tag) with 1.0.3 on HEAD and requested 1.0.9. With explicit requested scope and warnings allowed, unchanged callers receive TAG_ERROR and exit 0. With `--fail-on-tag-conflict=true` expect exit 1 before publication. On an untagged wrong branch expect `skipped` and no publication. Upgrade older Action wrappers and JSON readers before enabling the file setting. Repeat both paths and the successful release against any proposed default.
  - 2026-12-26 — [5.26.0](https://github.com/robertfmurdock/ze-great-tools/releases/tag/5.26.0) includes `failOnTagConflict` in the schema. The Action at `a13b4bff` accepts the input and npm resolves `@continuous-excellence/tagger@5.26.0`. The publication record selects the plugin for Central and the Plugin Portal. Both deliveries are deferred. Verify registry availability separately before relying on the Gradle plugin.

- [TOOL-269](../work_completed/TOOL-269-selective-extra-inputs.md) — RoB favors strict checks by default within root selective publication with an explicit opt-out (2026-12-22). Carry the [local recipe](../../docs/fingerprint-plugin-bom.md#6-plan-and-stage-a-selective-update-locally) with `-PstrictSelectiveInputs=true` and producer `extra["selectivePublicationInputs"]` into v6 candidate verification. Repeat both stale edits with an unchanged caller, strict caller and explicit opt-out. Preserve receipt checks throughout and ordinary publication outside selective staging. Confirm the switch after consumer evidence. Shipped versions pending.

- [TOOL-164](../work_completed/TOOL-164-tagger-action-policy.md) — Action calculation currently passes false when force-snapshot is omitted, overriding file true. Inheritance could turn stable builds into snapshots. No opt-in shipped or change approved by this assessment. Preserve the explicit values and current fallback until both paths have consumer evidence and RoB decides.
- [TOOL-165](../work_completed/TOOL-165-tagger-revision.md) — Today CLI, Action and Gradle callers can tag an explicit version without calculation evidence. RoB favors default verification next major with an opt-out. RoB chose disabled by default and required as the only opt-in on this major. TOOL-165 verified the 5.14.0 JVM CLI and Action with the matching npm tarball. An isolated Gradle plugin build produced a record consumed by the released Action. After the [Tools pause](../work_completed/TOOL-136-pause-maven-publishing.md), install the first public plugin with provenance support from the Plugin Portal, record its minimum version and verify the same handoff. Skipped versions are not backfilled. To migrate, enable required verification, transfer the calculation file with the build across runners, or explicitly disable verification for independent versions. Before switching, verify unchanged, moved and missing-record cases, transfer diagnostics and the opt-out on shipped adapters. Only the implicit disabled default would retire. Keep explicit disabled behavior and tests. Shipping evidence and approval pending.

- [TOOL-195](../work_completed/TOOL-195-tagger-publication-scope.md) — Tagger publication scope. RoB approved switching the unconfigured default from all tags to only the requested tag in the next major on 2026-12-21. Keep Git’s configured destination in both modes. Opt in with `tagger tag --version 1.2.1 --push-scope=requested`, Action `push-scope: requested`, Gradle `tagger { pushScope.set("requested") }` or `.tagger` `"pushScope": "requested"`. Local JVM CLI, packaged Action and Gradle TestKit checks cover the opt-in. On 2026-12-21 GitHub main was at 33cd16f2, before dd261392 and 0eb3407c. Minimum shipped versions remain unverified. Callers relying on publication of unrelated tags must account for those separately. Record the first verified releases here after publication. Repeat the empty alternate receiver check with unrelated tags and omitted scope on the major candidate. Only the implicit all-tags default is approved to retire. Explicit all-tags support remains undecided.

### Fingerprint Maven inclusion

[TOOL-233](../work_completed/TOOL-233-fingerprint-maven-convention.md) verified the [migration examples](../../tools/fingerprint-plugin/README.md#include-maven-files-in-the-aggregate-digest) with the 5.20.0 release JAR and Gradle 9.9.4 following [TOOL-232](../work_completed/TOOL-232-fingerprint-major-default.md)’s [two current-major choices](../selective-publication-ideas.md#january-maven-default).

**Approved for the January 2027 major release.** When Gradle callers omit `publicationManifest`, include the selected Maven inventory by default. Keep omission production-only throughout 5.x. The following checks govern release readiness.

1. Record shipped versions and verify both examples on supported Gradle versions. Check larger producer costs and rehearse real version changes separately from fixed-input parity. The plugin version contributes to the digest.
2. At the major boundary, have [FingerprintPlugin](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/FingerprintPlugin.kt) install the standard manifest as a lazy aggregate convention before caller configuration. Retire only the implicit production-only default and its dedicated expectations. Preserve explicit overrides and production-only coverage. No API removal proposed.
3. On the major candidate compare omitted wiring with explicit inclusion, including empty and included-only inventories. Verify cleared and custom inputs, producer dependencies, labels, independent selections, lifecycle costs and staged evidence against TOOL-233. Defer on failed migration.
4. Deliver the upgrade diff showing when to drop the standard assignment, retain the opt-out or custom wiring, and establish a fresh trusted baseline before allowing a snapshot override.

**Maven project selection approved for January 2027.** In FingerprintPlugin replace `publicationProjects.convention(extension.includedProjects)` with `publicationProjects.convention(emptySet())` at the major boundary. This selects all subprojects in each selected build even when production is restricted. Keep inheritance throughout 5.x. See [TOOL-237 evidence](../selective-publication-ideas.md#publication-project-selection). On 5.20.0 [try all or pin a subset](../../tools/fingerprint-plugin/README.md#cover-a-bom-outside-the-production-list) before upgrade. Pin the old rule with `publicationProjects.set(includedProjects)` where production determines the release.

On the candidate verify omitted selection against `publicationProjects.set(emptySet())` for standalone generation, audit and aggregation. Preserve explicit empty, subset and inherited providers, publisher name filters and production rows. Replay the BOM constraint and internal publisher cases and the Jsmints disabled variants. Check for newly scheduled producers, including under Isolated Projects. Require exact intended coverage, unchanged replay and no match export on covered edits. Separate plugin-version churn from membership changes. Rebaseline before trusting a match.

### Digger release tag verification

[TOOL-182 implementation](../work_completed/TOOL-182-digger-tag-freshness.md) · [TOOL-190 consumer trial](../work_completed/TOOL-190-digger-rollout-evidence.md) · [Recovery guide](../../tools/digger-guide/src/commonMain/resources/help/digger-guide.md)

**Approved for the January 2027 major release.** When verification is unspecified, both CLI and Gradle must verify release tags for current and all reports. On major candidates, check that omission matches the Required column below in all three cases. Preserve local reporting for omission and explicit false throughout the current major. RoB left permanent opt-out support open. No concrete offline caller was identified. Retain explicit settings and their coverage unless RoB separately approves removal.

When changing the default, keep the twelve [TOOL-285](../work_completed/TOOL-285-git-fixture-cost.md#outcome) `canReplace*Regex` cases local. Supply `requireFreshTags = false` for those histories so publisher lookup cannot preempt the regex assertions. Keep the omitted-setting and verified publisher cases separate.

**Earliest verified consumers (2026-12-21).** Ran `@continuous-excellence/digger@5.16.0` from npm on Node 26 and the [5.16.0 JVM and Linux x64 downloads](https://github.com/robertfmurdock/ze-great-tools/releases/tag/5.16.0) (Linux under Docker). The Gradle consumer loaded local plugin classes at 5a8c7d53. The [Plugin Portal](https://plugins.gradle.org/plugin/com.zegreatrob.tools.digger) lists 5.11.1, predating verification. After the [publishing pause](../work_completed/TOOL-136-pause-maven-publishing.md), install the first public plugin supporting verification and record its version. Skipped releases will not be backfilled. Repeat the comparison on that plugin and all major candidates before switching.

**Try both reports** in a full checkout. Confirm that origin publishes releases with `git remote -v`. Only a sole remote can be inferred. Start without file overrides.

- Run `digger current-contribution-data . --format=json` and `digger all-contribution-data . --format=json`. Repeat with `--no-require-fresh-tags`, then with `--require-fresh-tags --tag-remote=origin`.
- With the Gradle plugin applied, run `./gradlew currentContributionData allContributionData --continue` unconfigured, then with `digger { requireFreshTags.set(false) }`, then with `digger { requireFreshTags.set(true); tagRemote.set("origin") }`. Read fresh successes in `build/digger/current.json` and `all.json`. Discard stale files on failure.
- Both adapters accept `{"requireFreshTags":true,"tagRemote":"origin"}` in the target repository’s `.digger`. Flags and extension values override the file. On the current major, naming a remote alone leaves verification off by default.

**Observed at fixed v2 HEAD** across all four consumers. The publisher had v0, v1 and v2. Each of the last two releases added one commit.

| Checkout | Omitted and explicit false, each run separately | Required |
| --- | --- | --- |
| Only v1 missing | Current and all assigned TOOL-198 and TOOL-191 to v2. All omitted v1. | Both blocked credit and identified v1. CLI returned `TAG_MISMATCH`. |
| After `git fetch --no-tags origin tag v1` | Current showed only TOOL-191 for v2. All also showed TOOL-198 for v1. | Same split. |
| Tags restored, origin points to absent directory | Same split using local tags. | Both blocked credit. CLI returned `TAG_PUBLISHER_UNAVAILABLE`. |

CLI failures exited 1 with no data. Both Gradle tasks failed with the corresponding diagnostic. A [live recovery](../digger-dogfooding.md#release-boundary-verification) also separated nine released commits from eight pending ones.

**Connectivity cost.** Each verified report adds one read-only publisher query with a 30-second deadline. In one npm current report against GitHub over HTTPS, Git traced 313 ms for `ls-remote` and no such query with omission or false. This single mismatch sample cannot predict CI latency or private authentication costs. Prepare unattended credentials and trusted SSH host keys. Verification compares filtered names and tag object IDs, so reannotation can block reports. Agreement cannot establish complete history or reveal hidden tags.

## Execution log

- 2026-12-21 — The register separates removal candidates from possible default changes. RoB approved the TOOL-195 default switch for the next major. Delivery evidence is pending.
- 2026-12-21 — After reviewing TOOL-190, RoB approved enabling Digger release tag verification by default in the January 2027 major. Public Gradle and major candidate checks remain pending.
- 2026-12-21 — RoB assigned major transition checks and cleanup here so compatible incubation cards can close independently.
- 2026-12-21 — RoB clarified after TOOL-233 that Maven inclusion by default is approved for the January major. Candidate verification remains pending.
- 2026-12-22 — After reviewing TOOL-237, RoB approved selecting all subprojects for Maven by default in the January 2027 major. Explicit selections and production scope remain unchanged.
