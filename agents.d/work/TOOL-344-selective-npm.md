# TOOL-344 — Publish a changed npm package and resume safely

**Work card protocol: 8**

## Goal

Let a Gradle caller publish only a changed package at the shared release version and recover an interrupted upload [#431](https://github.com/robertfmurdock/ze-great-tools/issues/431). Preserve the [local comparator](../work_completed/TOOL-301-compare-npm-packages.md) on 6.x. Coordinate future changes with [TOOL-345](TOOL-345-release-upgrades.md).

## Flow

The caller builds and checks a tarball. Its local manifest participates in release selection without network access. For authorized delivery, resolve latest once per attempt, compare that exact version and retain it on equality. For a change, bind the verified bytes to the intended package and version. Check exact target integrity before upload or recovery and report the actual delivered version.

## Constraints and acceptance evidence

- Exercise Kotlin/JS and npm-produced packages. A version-only bump retains the previous version. A README or executable-bit change can trigger a JS-only release. Preserve explicit metadata policies. Comparison cannot publish.
- Require explicit first publication. Reject malformed archives, wrong identity, changed bytes after verification, integrity conflicts and uncertain registry responses. Simulate acceptance followed by lost acknowledgement. Retry must recognize the exact accepted bytes without resubmission, even if latest moved.

### Tools dogfooding

Use the public delivery path for Tools’ CLI tarballs. Trace [CliPlan](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/CliPlan.kt) through [Distribution](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/Distribution.kt) and replace duplicated missingNpm and npmPublished decisions where applicable. Show the caller diff and how Tools keeps npm aligned with the approved JVM and native origins. Exercise retention, a selected upload and a lost acknowledgement through Tools against a controlled registry. Verify the recorded version and submission count. If latest disagrees with the approved origin, prevent silent substitution. Avoid a second independent release decision.

If Tools cannot use part of the API, document the concrete mismatch, show equivalent evidence from another consumer and assess whether changing Tools or simplifying the public API would remove the mismatch safely.

## Plan

1. Compare Tools, Coupling and TestMints JS caller steps. Identify which decisions can be removed by binding comparison and delivery to the same verified package. Keep construction and consumer checks with the project.
2. Deliver read-only registry comparison and retained-version reporting. Then exercise authorized publication and interrupted recovery against a controlled registry with no public writes.
3. Obtain independent review of the retry path and the boundary between local comparison and publication.

## Execution log

- 2027-01-01 — [TOOL-301](../work_completed/TOOL-301-compare-npm-packages.md) covers local comparison. A GitHub release cannot prove npm delivery.
