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

## Candidate register

For each entry record affected users, interfaces and targets, old behavior, migration example, shipped versions and evidence for both paths, implementation card, removable code and tests, decision source and disposition. For defaults show how to opt into the future behavior before upgrading. Record unknowns explicitly.

Unverified leads from the checkout, both pending release proof, cleanup scope and decision:

- [Tagger](../work_completed/TOOL-157-assess-tagger.md) — [TaggerExtension.core](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/tagger/TaggerExtension.kt) exposes low-level operations. The in-tree compatibility fixture covers core.lastVersionAndTag() → lastVersionAndTag(). Configured calculateVersion() cannot replace arbitrary Git operations. External usage, shipped parity and approval remain unknown. Defer removal of the getter and its legacy test pending evidence.
- [Digger](../work_completed/TOOL-158-assess-digger.md) — [TOOL-91](../work_completed/TOOL-91-digger-multiple-story-ids-per-commit.md) deprecated Contribution.storyId. Kotlin JVM/JS and Gradle callers can use storyIds.ifEmpty { null }?.joinToString(", ") for the old display. Defer getter and deprecatedStoryIdJoinsTheStoryIds cleanup pending shipped consumer proof and RoB’s decision. Keep the joined JSON field and older-file fallback independently.
- [Work Cards](../work_completed/TOOL-159-assess-work-cards.md) — [archive ordering](../../tools/work-cards-plugin/README.md#order-by-completion) moves from `--completion=git` to `--sort=entered` and from `--completion=field:done` to `--sort=field:done`. [TOOL-120](../work_completed/TOOL-120-sort-work-cards-by-history.md) delivered both paths. npm 5.11.1 exercised both Git flags on Dashboard. Rename dates differ and the replacement dates active cards too. Defer removal of the CLI flag, settings key, Gradle task property and option, path history and legacy-only scenarios pending shipped migration evidence across targets, usage evidence and RoB’s decision. Keep shared Git execution and status history.

- [Certifier](../work_completed/TOOL-177-verify-certifier-import.md) — RoB chose opt-in until the upcoming major on 2026-12-20. Gradle installCert callers can [enable verifyInstallation](../../tools/certifier-plugin/README.md) with one PEM, DER or single-certificate PKCS#7 input. The default can accept bundles and English alias conflicts, and fail localized repeats. Local TestKit covers both paths including defaultStillImportsFirstBundledCertificateAndAcceptsEnglishCollision. Shipped versions and external reliance unknown. Confirm the major default and any removal separately after release proof. Review the file-based import, validateResult and legacy-only scenario then. Preserve strict rotation, readback and property checks.

## Constraints and acceptance evidence

Follow [compatibility rules](../context/PLAYBOOK_CODE_STYLE.md#backward-compatibility). Link consumer evidence from actual current-major distributions for the old and migrated examples. Run the migrated examples against major candidates on affected platforms. Verify the intended break or default explicitly, preserve unrelated safeguards and exercise deferred paths. Check upgrade instructions against the same examples. Keep shared scenarios still protecting supported behavior.

## Plan

1. Reconcile the leads with implementation cards and shipping records as available. No assessment needs to wait for another.
2. Review readiness and decisions per item before cutting the major. If none qualify, state which contracts remain supported in the release guidance and verify the retained examples.
3. Deliver approved changes at the boundary, verify consumers and publish upgrade guidance with the release through the normal release process.

## Possible default changes

- [TOOL-164](../work_completed/TOOL-164-tagger-action-policy.md) — Action calculation currently passes false when force-snapshot is omitted, overriding file true. Inheritance could turn stable builds into snapshots. No opt-in shipped or change approved by this assessment. Preserve the explicit values and current fallback until both paths have consumer evidence and RoB decides.
- [TOOL-165](../work_completed/TOOL-165-tagger-revision.md) — Today CLI, Action and Gradle callers can tag an explicit version without calculation evidence. RoB favors default verification next major with an opt-out. RoB chose disabled by default and required as the only opt-in on this major. TOOL-165 verified the 5.14.0 JVM CLI and Action with the matching npm tarball. An isolated Gradle plugin build produced a record consumed by the released Action. After the [Tools pause](../work_completed/TOOL-136-pause-maven-publishing.md), install the first public plugin with provenance support from the Plugin Portal, record its minimum version and verify the same handoff. Skipped versions are not backfilled. To migrate, enable required verification, transfer the calculation file with the build across runners, or explicitly disable verification for independent versions. Before switching, verify unchanged, moved and missing-record cases, transfer diagnostics and the opt-out on shipped adapters. Only the implicit disabled default would retire. Keep explicit disabled behavior and tests. Shipping evidence and approval pending.

- [TOOL-195](../work_completed/TOOL-195-tagger-publication-scope.md) — Tagger publication scope. RoB approved switching the unconfigured default from all tags to only the requested tag in the next major on 2026-12-21. Keep Git’s configured destination in both modes. Opt in with `tagger tag --version 1.2.1 --push-scope=requested`, Action `push-scope: requested`, Gradle `tagger { pushScope.set("requested") }` or `.tagger` `"pushScope": "requested"`. Local JVM CLI, packaged Action and Gradle TestKit checks cover the opt-in. On 2026-12-21 GitHub main was at 33cd16f2, before dd261392 and 0eb3407c. Minimum shipped versions remain unverified. Callers relying on publication of unrelated tags must account for those separately. Record the first verified releases here after publication. Repeat the empty alternate receiver check with unrelated tags and omitted scope on the major candidate. Only the implicit all-tags default is approved to retire. Explicit all-tags support remains undecided.

## Execution log

- 2026-12-21 — The register separates removal candidates from possible default changes. RoB approved the TOOL-195 default switch for the next major. Delivery evidence is pending.
