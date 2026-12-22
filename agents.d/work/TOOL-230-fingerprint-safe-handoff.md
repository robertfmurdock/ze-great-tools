# TOOL-230 — Investigate a simpler safe Fingerprint release handoff

**Work card protocol: 7**

## Goal

Make the safest complete Fingerprint integration the easiest to adopt. Which customer steps for preserving, attaching, retrying and verifying release fingerprints can disappear without weakening either required draft delivery or best-effort uploads? Deliver a recommendation and worked handoff examples in the [release design notes](../selective-publication-ideas.md#from-candidate-to-release). The maintainer owns API, workflow and release policy decisions.

## Flow

1. Start with the four outputs generated at the calculated stable version. Trace how Tools and the Jsmints four-file example identify the selected inventory, preserve names and bytes through later builds and pass them to the publisher.
2. Follow required draft validation and upload separately from a best-effort upload after publication. Identify who can detect missing files, replacements or interrupted attempts, and which evidence survives a retry.
3. Read the released candidate at its tag on the next run. Show when the caller can verify the digest belongs to that release, when to skip the override and what makes diagnostics trustworthy.

## Constraints and acceptance evidence

- Design for the [January 2027 major](TOOL-156-january-major-removals.md). Compare a redesigned handoff with the best compatible option. Show how to incubate it now, then read a current-major release after upgrading. If old assets cannot establish trust, show safe fallback and the first usable new baseline. Separate one-time migration from recurring work. Keep both delivery policies intact. Record warranted breaking candidates for maintainer review.
- Build on the [attachment trial](../selective-publication-ideas.md#candidate-handoff-evidence) and [partial replacement results](../selective-publication-ideas.md#partial-replacement). Prior local staging helpers saved no lines at equal behavior. Examine the whole path through retry and readback. Compare current providers and explicit paths with plausible alternatives, including keeping the existing interface.
- Show customer diffs for both policies. Count nonblank Gradle, workflow and helper lines, repeated names and decisions, invocations and manual recovery steps. Identify costs moved elsewhere, compatibility with existing four-file releases, and any new trust assumptions. Reject apparent savings that silently change release gates.
- Trace a clean readback, overwritten build outputs, a missing attachment and a failed replacement at the same tag. Contrast an old digest with fresh reports against a correct digest with stale reports. Show the override input and diagnostic consequence before and after recovery. Local staging alone cannot attest to remote completeness.
- Reuse prior evidence and probe only gaps in disposable copies. Separate observed results from assumptions about remote order or atomicity. No credentials, live uploads, publication, client changes or permanent tooling.

## Plan

1. Map the two handoffs and identify residual customer work and failure points beyond local staging.
2. Evaluate options at equivalent safety and coverage. Rank by failure prevention, recovery effort, code reduction and compatibility. Explain any evidence gaps that affect adoption.
3. Before closing, create and link actionable work cards for every distinct warranted follow-up. Reuse matching active cards. Give each the supporting evidence, intended outcome, first action and acceptance checks. Write implementation cards for [current-major incubation](../context/TOOL_DESIGN.md#designing-for-a-major-release). Hand off breaking changes and cleanup to TOOL-156. If none are warranted, record why.

## Execution log

- 2026-12-21 — Requested after the [worked guide](../../tools/fingerprint-plugin/README.md#carry-the-candidate-into-the-next-release) documented the customer’s remaining delivery responsibilities.
