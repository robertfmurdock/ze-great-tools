# TOOL-235 — Rehearse a retained Fingerprint baseline on the current major

**Work card protocol: 7**

## Goal

Give best-effort release owners a worked, verified way to reuse the winning candidate through the existing 5.x directory reader. Measure whether [independent retention](../selective-publication-ideas.md#best-effort-after-release) is practical before the maintainer considers workflow adoption. [Same-tag replacements](../selective-publication-ideas.md#partial-replacement) can otherwise force a snapshot for the wrong checkout.

## Flow

Generate the four selected files with assemble/check. Preserve them outside build, associate only the winning attempt with a published release, retry attachment from its copy and restore that copy for compareRelease at the previous tag. Leave calculation required and upload tolerant.

## Constraints and acceptance evidence

- Use disposable consumers, a released current-major plugin and a local stand-in for protected storage and publication results. No credentials, client edits, live uploads or permanent helper. Separate caller-supplied trust from observed behavior.
- Show generation failure still blocks release, capture failure cannot feed a partial set or block release, later builds cannot overwrite the copy and a failed upload leaves release success intact. Preserve snapshot attempt behavior.
- Replay A and B at one tag including a successful no-op rerun, missing or corrupted archive and wrong release identity. Only verified B may enable export. Check changed POM attribution, retry bytes and public completeness separately.
- Count actual customer lines, invocations, retained bytes and manual steps including storage and lookup. Identify which real release evidence could select the winner. If unavailable, demonstrate the false fallback and document the gap.

## Outcome

The [worked 5.20.0 example](../selective-publication-ideas.md#retained-copy-on-5200) shows how to compare and retry independently of public attachment. The publisher must supply an authoritative binding. No workflow adoption, default change or [TOOL-156](../work/TOOL-156-january-major-removals.md) cleanup.

## Evidence walkthrough

- **Generate and retain.** The [Java sample](../selective-publication-ideas.md#start-with-a-saved-digest) with Maven input failed assemble/check on missing input. A missing file during optional capture left only pending bytes. A later snapshot build changed the live digest and still attempted attachment.
- **Select and retry.** [Tagger creation](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/tagger/GithubReleaseCreateArguments.kt) can succeed on an existing release. The local publisher supplied B's identity and rejected C's no-op. After partial replacement the independent audit exposed the stale Maven report. Retrying restored B repaired all four.
- **Read back.** Fresh A reported the POM difference, B alone exported true. Wrong ID, missing capture, altered digest and absent binding each preserved false. The example includes measured lines, operations and bytes. Hosted trust and storage costs remain unverified.

## Execution log

- Follow-up — [TOOL-236](../work/TOOL-236-tagger-publication-evidence.md) investigates whether Tagger can supply the missing evidence.

- 2026-12-21 — [TOOL-230](../work_completed/TOOL-230-fingerprint-safe-handoff.md) identified a storage and release identity cost outside the attachment trial.
- 2026-12-21 — Rehearsed with the released 5.20.0 JAR and Gradle 9.9.4. Whole-change review separated publisher assertions from observed reader behavior and counted both restores. No retained helper or changes to clients, tests or build logic.
