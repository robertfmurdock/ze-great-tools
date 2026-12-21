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

## Outcome

The [operator procedure](../context/GITHUB_ACTIONS_PLAYBOOK.md#verify-published-cli-downloads) verified public downloads for [5.18.4](https://github.com/robertfmurdock/ze-great-tools/releases/tag/5.18.4). All commands retained [5.18.3](https://github.com/robertfmurdock/ze-great-tools/releases/tag/5.18.3). No delivery gap observed. Neither stable tag after 5.18.2 mixed selected and retained commands.

## Execution log

- 2026-12-21 — [TOOL-200](../work_completed/TOOL-200-cli-release-reuse.md) verified planned installations in #1596. All three commands shipped at 5.18.2, leaving links to earlier command releases unexercised.
- 2026-12-21 — Compared the published notes and download guide with both v3 records. Tagger, Digger and Work Cards each matched the selected origin's version, tag and fingerprint. No CLI archives, sidecars or tarballs appeared on 5.18.4. All 15 linked files matched GitHub SHA-256 digests, all six ZIPs matched their sidecars and all three tarballs matched public npm SHA-512 integrity.
- Ran all nine launchers without release credentials. JVM (Temurin 21) and Linux x64 (Debian Bookworm) used offline amd64 containers on arm64 with read-only inputs. npm used the advertised global pins in a fresh prefix and HOME on macOS arm64 with Node 26.15.1. Every `--version` reported 5.18.3. Tagger and Digger `generate-settings-file` returned identical per-command JSON across platforms, including 5.18.3 schema URLs. `work-cards explain TOOL-208 --section Goal` returned the same goal from an isolated copy of this active card. These operations exercised serialization and card reading, leaving Git operations outside the sample.
