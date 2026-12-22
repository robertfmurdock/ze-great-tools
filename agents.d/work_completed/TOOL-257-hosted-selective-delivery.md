# TOOL-257 — What can a release owner safely deliver and resume on hosted services?

**Work card protocol: 7**

## Goal

Give RoB a go or hold decision for moving the [local selective workflow](../selective-publication-ideas.md#releasing-the-two-plugins-independently) to Maven Central, Gradle Plugin Portal and GitHub Releases. Determine what a release owner can run today, how to recover partial success and what must ship before enabling it. RoB owns rollout and any change to release policy or credentials.

## Flow

1. Start from a published uniform tag on a clean runner. Trace how the owner obtains the previous record, proof and actual destination files for capture or planning. Account for the persistent staging directory and destination snapshots assumed by the [root workflow](../../docs/fingerprint-plugin-bom.md#run-the-composite-release-from-a-clean-checkout).
2. Follow one processor release from stable verification through plan, approval, staging, tag, Central submission and close, Portal publication and GitHub draft assets. Establish actual ordering, authentication and what each success response proves. Include a library-only release with no Portal work and the paused path.
3. Resume on a fresh runner after partial success. Trace independent consumer visibility of both plugin IDs and the umbrella, publication of the trusted record and the next clean plan.

## Constraints and acceptance evidence

- Use current official service documentation, existing code and available release evidence. Cite each material contract and date. Exercise local simulations only. No live writes, provisioning, secrets or changes to release gates. Distinguish documented guarantees, observed behavior and assumptions. Local copies cannot establish hosted visibility.
- For each boundary record the caller, durable state, credentials, retry identity, readback, proof and safe next command or stop condition. Reconcile actual hosted artifacts with what [verified capture](../work_completed/TOOL-247-verified-release-baseline.md) expects, including signatures, markers and retained versions. Explain how a clean runner obtains each required input without manual reconstruction.
- Exercise an ambiguous Central submission, Central success followed by Portal failure, delayed visibility and failed GitHub asset transfer after delivery. Contrast a missing upload with a conflicting version. Show what prevents duplicate publication, overwrite and promotion of an incomplete or unverified baseline. Include the evidence required to resume after a stop. Use [local retry](../work_completed/TOOL-248-selective-release-delivery.md) as a control.
- Trace any proposed recovery through the next owner's ordinary entry point. Count requests, persistent storage and manual handoffs. Preserve approval, pause, snapshot and credential boundaries. Surface any essential external check as soon as identified with its owner, timing and decisive observation.

## Outcome

2026-12-22 — RoB chose “Hold both paths and conclude the assessment” after reviewing the marker, Central and draft gaps. Hold processor and library-only hosted selective delivery. Keep ordinary policy and credentials unchanged. No hosted rollout or implementation approved. The [release owner guide](../selective-publication-ideas.md#hosted-selective-delivery) gives the last safe steps, costs and conditions for reconsideration.

### Proposed follow-ups

- [TOOL-263](../work/TOOL-263-portal-marker-evidence.md) — Verify hosted plugin markers independently.
- [TOOL-264](../work/TOOL-264-restore-selective-release.md) — Restore a signed baseline and interrupted candidate.
- [TOOL-265](../work/TOOL-265-central-selective-resume.md) — Resume selected Central deployments by attempt.
- [TOOL-266](../work/TOOL-266-portal-selective-resume.md) — Resume Portal publication after Central delivery.
- [TOOL-267](../work/TOOL-267-verify-release-draft.md) — Verify GitHub draft contents before promotion.
- [TOOL-268](../work/TOOL-268-hosted-selective-verification.md) — Verify hosted selective recovery with a release owner.

## Execution log

- 2026-12-22 — RoB requested conclusive investigations after [TOOL-254](../work_completed/TOOL-254-testmints-selective-release-rehearsal.md). Local destinations and simulated services leave hosted behavior open. This card authorizes no rollout.

- 2026-12-22 — Public readback found two incompatible Portal markers at 12.8.0 and two immutable aggregate-only tags. Local retry passed. Simulating Tagger with a same-name incomplete transfer exposed a promotion risk. Even library-only delivery needs the retained markers. RoB accepted the hold without waiting for live writes.

## Closeout review

- **Intent and question.** Can the next release owner safely select and resume hosted work? [Public readback](../selective-publication-ideas.md#what-a-new-runner-actually-finds) compares both IDs and the umbrella to capture requirements. Ten matching implementation payloads cannot overcome two different marker POMs. Signature availability was sampled without validating trust.
- **Component map.** [Readiness](../selective-publication-ideas.md#readiness-and-recovery-by-boundary) traces TestMints CI → Fingerprint stage and guards → Tagger → Nexus and Portal → GitHub assets → export. The proposed recovery separates remote status from destination bytes. Simply mirroring Central would hide both marker discrepancies.
- **Evidence walkthrough.** [Local rehearsal](../selective-publication-ideas.md#failure-rehearsal-and-next-release) starts with [plugin delivery waits for approval and retries only the failed Portal request before replay](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/RootSelectivePublicationFunctionalTest.kt). TestMints review confirmed the substituted JAR survives failure, only publishPlugins executes on retry and the next plan retains all. The scenario shares state across transitions. It cannot prove fresh-runner recovery. The disposable decision model and upload stub isolate the missing controls. Hosted submission, authorization, propagation, consumer execution and next-run recovery remain unverified.
- Independent production review (~one minute, token count unavailable) changed the guide after checking path-bound receipts, local tag reuse, approval and request counts. Rechecked those claims against the receipt digest, Tagger and main.yml. No production or test changes.
