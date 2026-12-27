# TOOL-300 — Simplify CLI distributions across JVM, Node and native

**Work card protocol: 8**

## Goal

Help RoB decide which distribution changes reduce recurring work without losing consumer or release features. Follow [TOOL-299](../work_completed/TOOL-299-kotlin-npm-publishing.md) beyond the packer. Reconsider internal conventions freely. Production migration awaits review of measurements.

## Flow

CLI declaration → Kotlin production outputs, guides and metadata → JVM, npm and native downloads → verification and fingerprints → selective release and retry → installed command.

## Constraints and acceptance evidence

Use disposable exports of 7e41198b. Preserve installed commands, help, filenames, local development and release behavior. Compare file contents and modes, task inputs and dependencies, custom tasks, maintained code, cache reuse, timing and fourth CLI effort. Separate source evidence from executed checks. No uploads.

## Outcome

**Advice** — Adopt [archive assembly](../work/TOOL-303-assemble-cli-archives.md) and [shared identity and guides](../work/TOOL-304-cli-identity-and-guides.md) after review. They can land separately. The [Digger consumer check](TOOL-302-digger-npm-verification.md) is useful independently. Keep snapshot validation and jsLink. No separate task retirement or verification rewrite is justified.

**Independent review** — A fresh reviewer repeated all six byte comparisons and traced the build, tests and release record readers in about 25 seconds. Token usage unavailable. Review added rollout constraints for linked documentation, existing copy-task tests, guide filtering and one-time reselection. The fourth CLI experiment followed that review.

## Execution log

- RoB requested the proposed investigation with agents and disposable experiments. Adoption remains separate.
- Independent assembly and identity exports each matched baseline. Combined on Gradle 9.9.4 with `./gradlew -p command-line-tools jsCliTar jvmDistZip :work-cards-cli:jsNodeTest nativeTestHelp -PnativeCli=macosArm64 -Pversion=9.8.7 --configuration-cache`. All three npm tarballs and three JVM ZIPs matched byte for byte. Work Cards passed 179 JS tests. Repeat reused configuration cache. Native test guide sources matched, native executables were not run on the prototype.
- Combined changes across [CLI root](../../command-line-tools/build.gradle.kts), three CLI builds, [NpmCliPlugin](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/NpmCliPlugin.kt), [CliVerification](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/CliVerification.kt) and [CopyPackageFile](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/CopyPackageFile.kt) reduced nonblank lines from 900 to 776 and removed one task type and eight copy tasks. Counts exclude fixture migration. Shared script names must be assigned after Kotlin sets defaults.
- Kotlin exposed sync output but no JS distribution task for these Node targets. Eight explicit jsCliTar dependencies became one npm install plus two producer outputs. Dropping installation removed source-map-support. Preserve LICENSE, README, metadata and executable source ordering. One parallel warm profile for Work Cards, Tagger and Digger measured 66/121/122 ms before and 55/105/104 ms after assembly changes. Too little data to claim a speedup.
- [Snapshot CI](../../.github/workflows/main.yml) still selects all three jsPublish dry runs. Stable CI uses [staged distribution](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/Distribution.kt). No uploads exercised. Isolated jsLink returned version 9.8.7 for all three, but linked docs were absent from clean directories. Changing shared build inputs selects all three once even if bytes match.
- A minimal unguided sample-cli in both exports produced byte-identical JVM and npm archives. Its script fell from 19 to 18 nonblank lines. Three repeated metadata fields disappeared but two imports were added. Both builds still required settings inclusion and fingerprint membership. No sample release attempted. [CliPlan](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/CliPlan.kt) checks exact membership and ordered round trips. Preserve older three-command formats and legacy staging before adding a fourth release member.
