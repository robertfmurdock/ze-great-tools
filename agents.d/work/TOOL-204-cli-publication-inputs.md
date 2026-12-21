# TOOL-204 — Keep verification-only changes from republishing CLIs

**Work card protocol: 7**

## Goal

Let release maintainers change verification wiring without giving users new CLI versions when shipped inputs are unchanged. Preserve [one decision per command](../work_completed/TOOL-185-selective-cli-publication.md) across npm, JVM and Linux x64. TOOL-200 covers reuse of verification work.

## Flow

1. The [workflow](../../.github/workflows/main.yml) runs [cliReleaseInputs](../../command-line-tools/build.gradle.kts) with Linux enabled. Each command currently hashes the entire shared build script, including verification wiring.
2. [Publication preview](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PreviewPublication.kt) compares those hashes with prior evidence. A changed hash selects every format of that command.
3. For an unchanged command, the release should keep its verified origin in `cli-versions.tsv`, link the original downloads and skip npm publication. Continue verifying all commands.

## Constraints and acceptance evidence

- Isolate the removal of the check dependency on cliReleaseInputs in 7af02272. Hold the candidate version, Linux toolchain and dependencies fixed. Compare per-command manifests and packaged outputs against an unchanged rebuild. Explain native differences before treating this as a safe skip. Keep selection conservative where a shipping effect remains unresolved.
- Replay stable planning with verified origins. Demonstrate retention for verification-only wiring, selection of just the affected command for a launcher or native-only change, and selection of all affected commands for a shared packaging change. Keep packaging inputs covered when separating verification logic.
- Check preview, draft assets, download links and staged npm packages together. Run retained downloads and verify their reported versions. Use existing checks and local fixtures without live uploads or an extra full native build on every push.

## Plan

1. Reproduce the historical selection using the [CLI fingerprint comparison guidance](../context/GRADLE_PLAYBOOK.md). Identify which inputs changed and establish the native control.
2. Separate proven verification-only inputs at their owner, then demonstrate the release decisions above. Account for any one-time baseline change when comparing successive plans.

## Execution log

- 2026-12-21 — All three commands were selected in every v3 record from 5.16.0 through 5.18.2. Between [5.18.1](https://github.com/robertfmurdock/ze-great-tools/releases/tag/5.18.1) and [5.18.2](https://github.com/robertfmurdock/ze-great-tools/releases/tag/5.18.2), unpacked JVM and npm contents matched after substituting version strings. All three Linux executables still differed. The shared script changed in that window. The release comparison alone cannot attribute the binary differences to that edit.
