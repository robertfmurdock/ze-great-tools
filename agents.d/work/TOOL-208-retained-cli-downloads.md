# TOOL-208 — Verify published CLI downloads across retained versions

**Work card protocol: 7**

## Goal

Give release operators a repeatable way to confirm that users following a stable release's download instructions get the advertised CLI versions, including commands retained from earlier tags.

## Flow

[Publication preview](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/CliPlan.kt) verifies earlier origins and writes cli-versions.tsv and cli-downloads.md. [Release](../../build.gradle.kts) attaches new command assets and [npm distribution](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/Distribution.kt) stages selected packages. A user follows the notes to an origin tag or installs the named npm version.

## Constraints and acceptance evidence

- Use one naturally published stable release with at least one retained CLI. A retained library alone does not qualify. Prefer a mixed release when available. No new release, rerun, registry write or monitoring job.
- For each command compare the advertised version, origin tag and fingerprint with the origin record. Follow the published links, check both ZIPs against sidecars and GitHub digests, and compare npm registry integrity with the origin tarball. Check that retained commands have no replacement assets on the new tag.
- Run the advertised JVM, Linux x64 and npm commands in an isolated environment without release credentials. Verify the recorded version and a representative read-only operation that loads dependencies. Distinguish unavailable evidence from a broken download or launcher.

## Plan

1. Check stable records after [5.18.2](https://github.com/robertfmurdock/ze-great-tools/releases/tag/5.18.2). If none qualifies, a release maintainer can resume at the first ordinary stable release retaining a command. The [TOOL-204 rehearsal](../work_completed/TOOL-204-cli-publication-inputs.md) used a registry stand-in and cannot establish public availability.
2. Add the verified operator procedure to the [release playbook](../context/GITHUB_ACTIONS_PLAYBOOK.md#stable-distribution). Record the sampled tag, origins, commands and any delivery gaps here. If all commands were retained, identify mixed delivery as unobserved.

## Execution log

- 2026-12-21 — [TOOL-200](../work_completed/TOOL-200-cli-release-reuse.md) verified planned installations in #1596. All three commands shipped at 5.18.2, leaving links to earlier command releases unexercised.
