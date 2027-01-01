# TOOL-333 — Reuse unaffected CLIs when the Yarn lockfile changes

**Work card protocol: 8**

## Goal

Let release maintainers publish a dependency update without issuing new versions of commands it cannot affect. Keep one release origin per command across npm, JVM and Linux x64.

## Flow

1. A maintainer previews a release after a dependency update. The [CLI build](../../command-line-tools/build.gradle.kts) fingerprints each command’s production sources, build scripts, packaging logic, toolchain and resolved JVM, JS and Linux classpaths. Yarn installation remains part of the build and verification.
2. The [publication planner](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/CliPlan.kt) compares each candidate with its recorded fingerprint. A change outside a command's build and runtime dependencies should leave that command eligible for reuse.
3. The maintainer sees affected commands in the publish plan. For retained commands, `cli-versions.tsv` and download links still point to the previous packages, archives and checksums.

## Constraints and acceptance evidence

- With a fixed toolchain and baseline, change only an unrelated lockfile entry. Verify the preview retains every command and stages no CLI uploads. Compare packaged outputs across targets to establish that reuse is safe.
- Change a transitive dependency used by one command, then a shared packaging input. Verify the first selects only its consumer and the second selects every affected command, including all distribution formats.
- Preserve [existing reuse safeguards](../work_completed/TOOL-200-cli-release-reuse.md). Missing or incompatible fingerprints must never establish a match. Verify retained origins and account for any one-time refresh when changing fingerprint inputs.

## Outcome

A Yarn lockfile edit alone leaves every CLI eligible for reuse. The shared build script change selects all commands once. The v3 format and origin checks are unchanged.

### Component map and test walkthrough

- The [npm packager](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/NpmCliPlugin.kt) waits for installation and copies documentation, jsPackageJson and jsProductionExecutableCompileSync outputs. Neither node_modules nor a lockfile ships. The [Tagger dependency declaration](../../tools/tagger-core/build.gradle.kts) supplies the @js-joda/core request in package.json. Consumers resolve that request when installing. JVM and Linux archives use their own classpaths and resources.
- [NpmCliPluginTest](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/NpmCliPluginTest.kt) checks the tarball passed to npm in `releaseUsesTheBuiltArchiveWithProvenanceOnCacheReuse`, including a changed README, license and JS resource. The three removed CliYarnTest cases tested the discarded parser. The actual manifest comparison below checks the build wiring without maintaining a second composite build fixture.
- [DistributionTest](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/DistributionTest.kt) checks the planner separately. `unchangedReleaseLinksToOriginalChecksumsAndRequiresNoNpmDownloads` checks all six links and empty npm staging. `onlyChangedDiggerNeedsANewTarballAfterTwoSkippedReleases` checks saved origins and the sole selected package. `legacyCliHashesCannotAuthorizeReuseEvenWhenTheyMatch` and `githubUploadsCannotAuthorizeReuseUntilFailedNpmDeliveryIsRecovered` cover incompatible records, missing npm delivery and a corrupt checksum.
- The [root build](../../build.gradle.kts) uses the same selected commands for npm, both ZIPs and their checksums. The shared input change below and [TOOL-204](TOOL-204-cli-publication-inputs.md) cover all-command invalidation. Evidence combines actual manifests, planner tests and released files. No scratch rehearsal, fixed-version archive rebuild or live publication.

**Independent review** — The first Codex review fixed parser whitespace and test coverage but missed the premise. On reopening, a read-only Codex reviewer checked the removal, task wiring, generated manifests and local Tagger archive. It found no stale CLI path and confirmed that the removed tests only exercised the parser. It noted that source-map-support can appear as a dev dependency in other task graphs. The archive still carries a declaration, without installed code. No subsequent code change. Review took about 20 seconds, token count unavailable.

## Execution log

- 2027-01-01 — Release 5.31.1 retained every Maven Central and Plugin Portal publication but selected Tagger, Digger and Work Cards again. Compared with 5.31.0, the regular files in each npm tarball differed only by release version in the package manifest and generated JavaScript. The shared Yarn lockfile changed too. Its contribution to selection and the equivalence of the JVM and Linux archives remain unverified.

- 2027-01-01 — Of the files changed across the two tags, only the CLI yarn.lock appeared in the three command manifests. Mocha reaches minimatch and @isaacs/nonrecursive-glob-match. Compared the published regular files, including nested JAR contents. After normalizing release versions the npm and JVM payloads matched. Each Linux executable differed only in the GNU build ID, UTF-16 version and its stored string hash (0x5d10feb9 to 0x5d10feba).
- Gradle 9.9.4, Java 22+36-FR, Kotlin 2.5.0, Linux x64 inputs at 9.9.6. Tagger alone recorded @js-joda/core from tagger-core. Digger and Work Cards recorded empty Yarn values. Editing only shared CliYarn.kt changed all three hashes. Warm cliReleaseInputs elapsed time was 1.60 s before and 1.50 s after. Initial runs varied from 20 to 30 s with build logic compilation. No speedup inferred.

- 2027-01-01 — Reopened after RoB asked whether the lockfile belonged in publication fingerprints at all. The [initial review](../failure-log.md#tool-333) assumed a transitive Yarn change affected shipped bytes. The transitive dependency criterion applies to inputs that reach the distribution, such as tagger-core's npm declaration or a resolved KLIB.
- The Gradle dry run for all three main package JSON and production sync tasks had no installation, Yarn or bundling tasks. The published Tagger tarball requests @js-joda/core 6.3.2. No packaging step reads its installed files. Revisit this decision if packaging begins bundling or generating code from installed packages.
- At the same 9.9.6 candidate and toolchain, compared all three cliReleaseInputs manifests against b4129c93. Only the shared script digest, deleted parser source and removed Yarn value differed. The tagger-core script remained exclusive to Tagger. All classpath rows and the shared npm packager remained intact. The planning graph no longer schedules jsPackageJson.
