# TOOL-227 — Write an end-to-end Fingerprint release guide

**Work card protocol: 7**

## Goal

Give a Gradle release maintainer one worked example in the [Fingerprint README](../../tools/fingerprint-plugin/README.md#compare-a-release) that connects publication coverage, a safe snapshot override and the next release baseline. A reader should be able to follow it without consulting the [release cycle review](../selective-publication-ideas.md#release-cycle-review).

## Flow

1. Start with one Maven publication. Wire its inventory into the aggregate, select targets consistently and [audit coverage](../../tools/fingerprint-plugin/README.md#audit-maven-publication-coverage) against the intended publication graph. Explain when to repeat the audit and establish a new baseline.
2. Resolve a trusted previous tag. Start each decision with a fresh false flag. Run `compareRelease` at the previous version with `--reports=all --export-match`. Show how only a successful comparison with a fresh true export can force a snapshot in the separate required version calculation. Cover first release, uncertain history and failed comparison.
3. Regenerate at the calculated candidate version. Preserve the four named files through publication. Show where required draft attachments gate release and how a separate best-effort upload can fail after release. Read the exact saved stable candidate back as the next baseline.
4. Explain how to retry with preserved release bytes. If a replacement leaves the digest’s origin uncertain, skip the override until verified. Show why stale reports can mislead diagnosis even when the version decision is right.

## Constraints and acceptance evidence

- Documentation only. Keep the public API and existing caller policies. Identify the caller’s responsibilities and distinguish local commands from illustrative CI steps. No credentials, live uploads, publishing, client edits or permanent fixtures.
- Rehearse the published instructions in a disposable copy of the [Java sample](../selective-publication-ideas.md#start-with-a-saved-digest) using the current plugin. Verify an unchanged readback exports true, a POM-only change identifies the POM without exporting true, and an absent digest leaves the default false. Show the resulting input to version calculation in each case. A successful task exit alone cannot authorize an override.
- Reuse the [candidate handoff evidence](../selective-publication-ideas.md#candidate-handoff-evidence) and [partial replacement results](../selective-publication-ideas.md#partial-replacement) for failure cases. Keep local observations separate from assumptions about remote upload order. Apply the [documentation checks](../context/DOCUMENTATION.md).

## Outcome and walkthrough

The [Java release guide](../../tools/fingerprint-plugin/README.md#work-through-a-java-release) takes a maintainer from one publication to the next baseline. Documentation only. No automated tests changed.

1. The sample feeds the main publication inventory into the aggregate. The trial dry run verified one publication and three files.
2. With the current local plugin JAR (trial label 9.221.0), `compare_saved` read the saved 1.2.3 candidate unchanged and printed `-PtaggerForceSnapshot=true`. Changing only the POM description produced `changed pom` with unchanged log and project. Omitting the digest produced `unavailable`. Both exited successfully and printed false. The helper shows the input only. The [worked release sequence](../selective-publication-ideas.md#from-a-trusted-tag-to-the-next-baseline) supplies prior Tagger evidence.
3. With the POM edit retained, `save_candidate` regenerated all four files at 1.2.4. Reading that directory back at 1.2.4 matched and printed true.
4. The linked handoff and replacement probes above support the retry guidance. The Actions example and remote delivery policies are illustrative. No hosted execution or upload order was tested.

## Execution log

- 2026-12-21 — The maintainer requested this card after TOOL-226 showed that a surviving old digest could authorize the wrong snapshot override even with fresh reports.
- 2026-12-21 — Rehearsed the README in a disposable Java build. Reviewed the full guide against the task options and prior probes, including the successful-step guard after export. IDEA formatting and inspections were clean. Verified local links with `checkMarkdownLinks`.
