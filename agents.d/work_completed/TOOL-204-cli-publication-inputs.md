# TOOL-204 — Keep verification-only changes from republishing CLIs

**Work card protocol: 7**

## Goal

Let release maintainers change verification wiring without giving users new CLI versions when shipped inputs are unchanged. Preserve [one decision per command](../work_completed/TOOL-185-selective-cli-publication.md) across npm, JVM and Linux x64. TOOL-200 covers reuse of verification work.

## Flow and component map

1. The [workflow](../../.github/workflows/main.yml) runs [cliReleaseInputs](../../command-line-tools/build.gradle.kts) with Linux enabled. Each v3 command manifest still covers the complete shared packaging script, command build, main sources and resolved runtime inputs. [CliVerification](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/CliVerification.kt) owns shared check and result aggregation, JVM test exclusion, native test setup and distribution verification. It consumes the ZIP and checksum tasks and stays outside those manifests.
2. [Publication preview](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PreviewPublication.kt) uses [CliPlan](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/CliPlan.kt) to select changed commands and verify retained origins. The [root build](../../build.gradle.kts) takes all five draft assets per selected command. Download notes use each recorded origin and [npm staging](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/Distribution.kt) takes selected packages only.

## Outcome

Maintain shared verification separately following the [CLI fingerprint guidance](../context/GRADLE_PLAYBOOK.md). The extraction itself changes every command hash once. No format migration or new check task. Changes to remaining fingerprinted scripts, including individual command builds, still select conservatively.

## Test walkthrough

- The historical edit exposed a gap before preview. Tests supplied equal hashes but the actual manifests included check wiring. Replayed the edit through real Gradle manifests and archives locally. Keeping that comparison off the push path avoids repeated native links. Linux check dry-run still includes JVM, Node, Linux and native distribution tests for each command. [NativeArchiveSpec](../../tools-tests/native-cli-test/src/main/kotlin/com/zegreatrob/tools/cli/NativeArchiveSpec.kt) compares relocated versions with JVM and the expected release in `relocatedCommandReportsReleaseVersion` and recomputes both archive checksums.
- [DistributionTest](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/DistributionTest.kt) exercises origin rejection for missing npm delivery and bad checksums in `githubUploadsCannotAuthorizeReuseUntilFailedNpmDeliveryIsRecovered`. `unchangedReleaseLinksToOriginalChecksumsAndRequiresNoNpmDownloads` asserts the six sidecar links and empty staging. `onlyChangedDiggerNeedsANewTarballAfterTwoSkippedReleases` checks saved origins and the sole selected package. Gradle and Testmints review found no further changes needed. Dropping the shared script from the manifest would lose packaging coverage.

## Execution log

- 2026-12-21 — All three commands were selected in every v3 record from 5.16.0 through 5.18.2. Between [5.18.1](https://github.com/robertfmurdock/ze-great-tools/releases/tag/5.18.1) and [5.18.2](https://github.com/robertfmurdock/ze-great-tools/releases/tag/5.18.2), unpacked JVM and npm contents matched after substituting version strings. All three Linux executables still differed. The shared script changed in that window. The release comparison alone cannot attribute the binary differences to that edit.
- 2026-12-21 — Built 7af02272 with its parent CLI script, then its own script, then unchanged again at 9.9.6 (Gradle 9.9.4, Java 22+36-FR, Kotlin 2.5.0, Linux x64 cross-link on macOS arm64, build cache off). Forced relinking and repackaging. Only the shared script row differed in each manifest. All nine archives and three executables matched byte for byte across those builds and after extraction.
- Replayed measured hashes through the preview planner, origin checks, saved records, draft asset selection, download notes and staged npm lookup in a scratch Gradle test. Used real 9.9.6 archive digests, local release listings and a registry stand-in. Adding the Linux check dependency in CliVerification at 9.9.7 retained all origins. Changing Digger’s native launcher at 9.9.8 selected only Digger. Restoring the launcher and changing shared native ZIP permissions at 9.9.9 selected all three. Draft CLI files and staged packages were 0/0, 5/1 and 15/3 respectively. Extracted JVM, Node and Debian amd64 Linux commands all reported 9.9.6. No live delivery or registry requests.
- With only the candidate changed from 9.9.6 to 9.9.7, each Linux executable differed at exactly 22 bytes. The 20-byte GNU build ID changed, the final UTF-16 version digit changed and the adjacent string hash advanced from 0x0339008c to 0x0339008d. This explains a version-dependent binary difference locally. The fixed-version control isolates the wiring change independently of historical runner differences.
