# TOOL-222 — Rehearse attaching Fingerprint outputs to a release

**Work card protocol: 7**

## Goal

How much customer code can disappear when handing candidate fingerprints to a release publisher while preserving the customer's upload policy? Add worked before-and-after examples and a recommendation to the [release design notes](../selective-publication-ideas.md#from-candidate-to-release). Compare documented providers with a shared convenience API. Should Fingerprint own the standard asset names and derive the file set from the selected producers? The maintainer decides whether any API or migration is warranted.

## Flow

1. Start at a calculated candidate version and known target selection. In a disposable Gradle consumer, use the [existing providers](../../tools/fingerprint-plugin/README.md#archive-fingerprints) to collect digest and log, then include the project and Maven TSVs. Stage the files locally without Tagger. Show the equivalent handoff to Tagger's release asset collection.
2. Trace the [Tools build](../../build.gradle.kts) from its included Maven producer through the saved uniform candidate, validation and draft asset selection. Rehearse Jsmints' separate best-effort upload list with two and four files. Compare a smaller configuration with the same behavior for each.
3. Use the exact publisher handoff directory as the next baseline for [`compareRelease`](../../tools/fingerprint-plugin/README.md#compare-a-release). Compare at the saved candidate version and targets without GitHub, Tagger or a live publisher.

## Constraints and acceptance evidence

- Start from [TOOL-151](../work_completed/TOOL-151-fingerprint-assets.md). Identify any remaining burden beyond selecting output providers. Compare nonblank lines added, removed and retained across Gradle and Actions, including helper code. Show which filenames, producer dependencies, validation, credentials and upload decisions the customer still maintains. Separate shared savings from Tools-specific planning.
- Compare exact names and bytes with candidate outputs from a clean build. Use distinct previous and candidate versions. Regenerate at a different version after saving the Tools candidate and verify the selected files still match the saved set. Preserve unrelated release assets and the Tools-only Maven selection.
- Round-trip both sets without repairing filenames or copying extra files after handoff. Expect a match on unchanged inputs. Then edit a resource and verify the saved log explains the difference with `--reports=log`. For four files use `--reports=all` and verify both inventories are readable, including a POM-only change. Equality alone never exercises the diagnostic filenames.
- For a relocated and renamed output, trace who maps the producer path to the name the reader expects. Check whether selecting the Maven producer once can also select the right outgoing inventory, including Tools' included build. Keep the customer in control of which reports to attach.
- Check missing or incomplete required files and a failed Maven producer. A two-file consumer without Maven inputs should remain independent of that producer. Distinguish generation failures from upload failures. Show whether each alternative preserves Tools' required validation and Jsmints' best-effort delivery. Account for snapshot behavior.
- Use disposable copies, local staging and simulated publisher outcomes only. Inspect live-upload wiring by source. No release or publishing tasks, credentials, registry writes, client edits, permanent prototype or API commitment. Label unverified behavior.

## Plan

1. Measure the smallest two-file and four-file handoffs with current APIs and round-trip each set through `compareRelease`. Identify duplicated naming and producer decisions.
2. Rehearse the simplest alternative against both consumer policies. Report where documentation suffices and what, if anything, warrants a shared contract.

## Execution log

- [TOOL-221's consumer patches](../selective-publication-ideas.md#consumer-patches) added two Jsmints upload paths for four files. Use those paths and the audited 140-file selection as the starting point. Check whether a convenience API can remove the paths while keeping the separate best-effort upload. Count producer selection, local plugin resolution and [incoming comparison](../work_completed/TOOL-223-fingerprint-release-comparison.md) outside attachment savings. The earlier trial inspected the upload list only. The candidate byte and failure checks remain open.
- [TOOL-223](../work_completed/TOOL-223-fingerprint-release-comparison.md) established a reader for standard release filenames. The rehearsal can now check the publisher handoff against that reader directly.
