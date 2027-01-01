# TOOL-331 — Prepare the 5.x to 6.x upgrade guide

**Work card protocol: 8**

## Goal

Give users one guide they can follow on 5.x before upgrading, ready for publication with v6. See [TOOL-156](TOOL-156-january-major-removals.md) for activation.

## Flow

Start with a caller's current version and omitted settings. Show the verified 5.x pin, opt-in, observable result, v6 omission and explicit way to retain supported behavior. Separate approved changes from unchanged features.

## Constraints and acceptance evidence

Trace each example to consumer evidence and the owning card. Cover publisher access and offline behavior, tag destinations, changed Maven coverage and fresh baselines. Identify retained deprecations and unsupported combinations. Label unreleased behavior clearly.

## Outcome and component map

2027-01-01 — The [published guide](../../docs/upgrading-to-v6.md) maps the eight changed omissions and three retirements in the [register](TOOL-156-january-major-removals.md#candidate-register) to settings and replacements. The 5.30.0 npm and 5.31.0 Gradle examples use the [verified pins](TOOL-325-verify-5x-delivery.md). The Action wrapper and selected package remain independent.

### Test walkthrough

Checked the guide against 5.31.1..6.0.0 and the five register walkthroughs. Explicit legacy settings remain available for each default. Kotlin clients must rebuild for the removed APIs. No adopter installation, hosted transfer or reproduction of the historical experiments below was required or performed.

See the [6.0.0 release evidence](TOOL-156-january-major-removals.md#release-evidence) and [migration steps](../../docs/upgrading-to-v6.md).

**Independent review** — See [cutover reviews](TOOL-156-january-major-removals.md#execution-log) and the preparation reviews below. The coordinator reconciled the final tag diff and guide after fixes. No second registry inspection or independent review of this closeout text.

## Execution log

- 2026-12-30 — Existing incubation notes below preserve evidence leads. Historical rehearsal suggestions require a separate maintainer request under [testing guidance](../context/TESTING.md#tests-and-temporary-experiments).
- 2026-12-30 — Drafted the four approved defaults with explicit 5.x alternatives and opt-outs. Checked the preview against Tagger's actual message, the Digger report paths against the shared tag lookup, and the standard, cleared and custom Maven cases against the Fingerprint guide. Only npm pins are public. Selective publication, recovery and agent skills remain separate opt-ins. None is a prerequisite for the ordinary upgrade.

- Independent review (~23 seconds, tokens unavailable) caught stale file risk with text-mode Digger, prerequisites for Tagger previews, and root versus subproject coverage. Verified against the implementation and corrected all three. No installations or registry writes.

- 2026-12-30 — Expanded to all eight approved defaults, explicit opt-outs, three API retirements and retained Tagger core. A second reader reviewed the guide with Certifier (30 s total, tokens unavailable). Clarified conflict warnings, provenance and compact Digger coverage. IDEA inspection and formatting applied.
- 2027-01-01 — Promoted the [upgrade guide](../../docs/upgrading-to-v6.md) with the public plugin and BOM versions from [TOOL-325](../work_completed/TOOL-325-verify-5x-delivery.md). Updated the README and relative links. The 5.x advice applies before migrating compiled callers.

## Prior evidence and decision history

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
- [TOOL-237](../work_completed/TOOL-237-fingerprint-publication-selection.md) verified which Maven projects the caller selects. Carry its configurations into the [inclusion checks](TOOL-328-prepare-fingerprint-defaults.md#prior-evidence-and-decision-history). RoB approved independent Maven project selection for January.
- [TOOL-239](../work_completed/TOOL-239-tagger-asset-validation.md) verified existing caller wiring for required assets. Check the documented path and existing callers on the candidate. No earlier validation default approved.
