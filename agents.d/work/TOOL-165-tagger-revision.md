# TOOL-165 — Tag only the release revision selected at calculation

**Work card protocol: 6**

## Goal

Proposed by [TOOL-157](../work_completed/TOOL-157-assess-tagger.md). A build can carry its version and exact source into tagging and stop if HEAD moved, even when both revisions calculate the same version. RoB decides whether this warrants a supported opt-in and whether to transport a single calculation result or a separate expected revision.

## Flow

1. Common Tagger calculation identifies the full Git commit used for history, detects movement during calculation and returns that identity with version, snapshot reasons and warnings. Preserve public Gradle result compatibility and existing JSON consumers. Show version and SHA together.
2. The caller builds with that version and retains the revision. Offer the handoff through CLI JSON and tag input, Action outputs and inputs, Gradle task export, extension queries and tag/release configuration. Keep repository policy in conventions. Never silently substitute current HEAD for a missing required revision in guarded mode.
3. Common tagging checks identity before idempotency or writes, reports both IDs on mismatch and fails regardless of warning policy. Create the annotated tag against the checked object ID. Keep independent branch, snapshot and collision safeguards. On mismatch restore the intended checkout or recalculate and rebuild.

## Constraints and acceptance evidence

- Extend [shared scenarios](../../tools-tests/tagger-test/src/commonMain/kotlin/com/zegreatrob/tools/tagger/TagTestSpec.kt). Calculate at A, advance the clean tracking release branch to B with identical version, then request the first tag. Today the bare origin points to B. Require failure with neither ref created and no downstream publication, including Gradle finalizers. Also cover a pre-existing tag at B and movement after validation.
- On unchanged A verify the peeled local and remote IDs and build version. Keep detached, warning, snapshot, conflicting tag, push failure and retry behavior explicit. A local ref after a failed push cannot prove remote success. Source identity alone says nothing about dirty files or artifact contents.
- Exercise common JVM and Node specs, Gradle TestKit with simulated GitHub, JVM and Linux x64 archives and local macOS ARM64, and a following Action step using a compatible npm build. Document minimum versions and exercise old explicit version calls alongside guarded ones. Coordinate Action changes with [TOOL-164](TOOL-164-tagger-action-policy.md) without requiring its policy changes.

## Plan

1. Deliver opt-in guarded calculation through tagging across adapters with a consuming example and the moved-HEAD regression. Keep plain text, existing public signatures and unguarded callers working.
2. No removal proposed. Route any later deprecation through [TOOL-156](TOOL-156-january-major-removals.md) only after shipping and testing both paths.
