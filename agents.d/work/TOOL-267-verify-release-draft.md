# TOOL-267 — Recover and verify a GitHub release draft

**Work card protocol: 7**

## Goal

Let an owner finish an interrupted GitHub draft through packaged Tagger tasks without re-running registry publication. Today [upload](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/tagger/GithubReleaseUploadArguments.kt) skips by name even for an empty starter.

Incubate as a compatible opt-in for the [v6 transition](TOOL-156-january-major-removals.md#compatible-additions). The [hosted assessment](../selective-publication-ideas.md#hosted-selective-delivery) remains in force. Preserve ordinary releases, snapshots, approval, pause and credentials. No live writes.

## Flow

1. Configure opt-in verified upload with saved assets and an expected remote tag SHA. Start from the existing draft lifecycle. Bind the repository, release ID and tag to the attempt. Preserve the owner’s intended file hashes across invocations.
2. On a fresh runner resume the same draft using documented inputs. Enumerate all asset pages, upload only missing names and verify uploaded state and downloaded bytes. Block promotion on uncertainty.
3. After publish or a lost edit reply, read back the published tag and files. Allow the next reader to consume them only on exact agreement. Keep Tagger independent of Fingerprint file formats.

## Constraints and acceptance evidence

- Exercise packaged Tagger with a controlled gh boundary and local Git. Use the saved aggregate pair, record and proof from a signed local release. Fail the fourth transfer and restart. Observe exactly one remaining upload, one promotion and zero registry writes.
- An empty starter, same-name wrong bytes, duplicate across pages, mismatched remote SHA or changed release ID blocks promotion without deletion or overwrite. A lost successful publish response must never cause another edit. Refuse an incomplete immutable release.
- Download the published four files using the ordinary reader and verify aggregate comparison, export and next plan. Preserve unconfigured callers. No hosted publisher required.

## Plan

1. Expose the same-name starter through the existing upload and publish tasks, then deliver the opt-in promotion check.
2. Deliver asset-only resume and final readback. Show the documented command can run without release finalizers or the previous workspace.
