# TOOL-132 — Publish signed and notarized native macOS CLIs

**Work card protocol: 8**

## Goal

Let Apple silicon users download `tagger`, `digger` and `work-cards` from the ordinary GitHub release, verify each download and run it under normal macOS protections without installing Java, Node or Kotlin. Deliver a ZIP, checksum and installation instructions for each macOS ARM64 command. Preserve JVM and npm packages, Gradle plugins, the Tagger action and credential-free local builds.

## Flow

1. The [main workflow](../../.github/workflows/main.yml) compares fingerprints at the previous version and calculates one release version. Pass that version and the exact checkout SHA to a trusted Apple silicon job for stable releases.
2. On macOS, run the [native builds and specs](../work_completed/TOOL-130-native-cli-distributions.md#local-validation) with `-PnativeCli -Pversion=<release-version>`. Sign a staged copy of each executable before [packaging](../../command-line-tools/build.gradle.kts). Keep executable permissions and adjacent resources intact.
3. Verify the Developer ID signature, submit each ZIP with `xcrun notarytool`, wait for acceptance and review the notary log. Verify the extracted signed commands, compute SHA-256 over the final ZIP bytes and transfer the verified assets with their revision, version and target to the release job.
4. The [root release](../../build.gradle.kts) validates the complete set and adds it to the existing draft before publication. Only the existing release job creates and publishes the release. Keep `-PnativeCli` out of library publication.
5. A user downloads the ZIP and digest, checks the hash, extracts the directory, puts it on PATH and runs the command from another directory. Git operations still need Git.

## Constraints and acceptance evidence

### Maintainer setup

- Confirm the Apple Developer Program team, signing owner, minimum supported macOS version and access to an ARM64 runner with compatible Xcode. The local ad hoc signatures in [TOOL-130](../work_completed/TOOL-130-native-cli-distributions.md) establish local execution only. A maintainer with Apple team and repository access must provision the distribution identity and authorize a protected CI run.
- Arrange a Developer ID Application certificate with its private key and export password, plus separate notarization authentication such as an App Store Connect API key with the required identifiers. Record secret names, responsible owner, rotation and expiry recovery in the maintainer guide. Keep credential values out of Git, logs, caches, build scans and artifacts.
- Restrict secrets to trusted release steps. Import the identity into a [temporary runner keychain](https://docs.github.com/en/actions/how-tos/deploy/deploy-to-third-party-platforms/sign-xcode-applications), verify the expected team and identity, and clean up key material even on failure. PRs, snapshots and ordinary development must work without these credentials.

### Release checks

- Show that unchanged inputs at the same version leave the aggregate fingerprint stable and a native-only code or resource change can trigger a release. Exclude signing timestamps, notarization records and runner-specific paths from release selection. Compare ordinary assemble, check, metadata and release graphs for regressions. Measure clean and incremental hosted build time.
- Follow [Apple's notarization guidance](https://developer.apple.com/documentation/security/notarizing-macos-software-before-distribution). Enable hardened runtime and secure timestamps. Verify the signed executable's architecture, identity, team and version. Treat rejected or timed-out submissions and missing credentials as release failures. Retain safe diagnostics and submission IDs for retries. Prove first launch after a quarantined download with online ticket lookup. Document connectivity requirements and verify any offline claims separately.
- Require exactly one `<tool>-<version>-macos-arm64.zip` and matching `.zip.sha256` per tool among the native assets. Recompute hashes after transfer. Exercise missing, duplicate, stale revision, wrong version, tampered, unsigned and failed job cases. Each must stop publication before the release becomes immutable. A retry must use the intended revision and avoid duplicate releases.
- Keep GitHub orchestration thin and verification in Gradle per the [Actions playbook](../context/GITHUB_ACTIONS_PLAYBOOK.md). Before merging, exercise the CI version input, representative task graph and extracted archives. A dry run cannot establish signing trust, Apple acceptance or successful downloads.
- Update the [Tagger](../../command-line-tools/tagger-cli/README.md), [Digger](../../command-line-tools/digger-cli/README.md) and [Work Cards](../../command-line-tools/work-cards-cli/README.md) guides with compatibility, verification, installation, upgrade and troubleshooting instructions. Never advise disabling Gatekeeper or removing quarantine.
- On the first ordinary authorized release, record the release URL, SHA, checksums and tested OS versions. Download all three assets onto a clean supported Mac including coverage of the oldest advertised OS. Verify signatures and first launch, then exercise version, help, bundled guides where available, version calculation, contribution JSON and a workspace listing outside the checkout. Do not publish a test release solely for evidence.

## Plan

1. Exercise unsigned hosted builds, fingerprint selection and asset validation independently of publication. Signing awaits maintainer credentials, signing ownership and the supported OS floor. Keep the existing Linux job as sole publisher.
2. Prove signing, notarization and the extracted consumer checks on a protected macOS run. Confirm cleanup and failure handling before enabling publication.
3. Integrate verified downloads into the single stable release, deliver the installation guides and verify the first public downloads.
4. Record who checked the published downloads and which supported macOS versions they exercised.

## Execution log

- 2026-12-18 — Split public distribution from TOOL-130 after local builds passed for all three CLIs at `f14d0a78`. The current Ubuntu workflow selects JVM downloads and has no native signing step. Publication remains deferred pending maintainer setup. The [subprocess performance investigation](../work_completed/TOOL-131-native-git-subprocess-overhead.md) is independent.

- 2026-12-26 — RoB is waiting on signing credentials and asked about Linux. [Kotlin/Native](https://kotlinlang.org/docs/native-target-support.html) needs a Mac to produce final Apple binaries and run ARM64 tests. Linux can publish verified assets. [Apple’s Notary API](https://developer.apple.com/documentation/notaryapi) accepts web submissions and [rcodesign](https://github.com/indygreg/apple-code-sign-action/blob/main/README.md) offers third-party Linux signing. Prefer the existing Mac build job design for signing and verifying the same binaries, then transfer to Linux. No new signer selected.
