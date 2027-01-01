# TOOL-333 — Reuse unaffected CLIs when the Yarn lockfile changes

**Work card protocol: 8**

## Goal

Let release maintainers publish a dependency update without issuing new versions of commands it cannot affect. Keep one release origin per command across npm, JVM and Linux x64.

## Flow

1. A maintainer previews a release after a dependency update. The [CLI build](../../command-line-tools/build.gradle.kts) passes the main jsPackageJson output and stored lock to [cliYarnInputs](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/CliYarn.kt). Each command fingerprints its reachable Yarn Classic entries as a named value alongside its existing sources, toolchain and classpaths.
2. The [publication planner](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/CliPlan.kt) compares each candidate with its recorded fingerprint. A change outside a command's build and runtime dependencies should leave that command eligible for reuse.
3. The maintainer sees affected commands in the publish plan. For retained commands, `cli-versions.tsv` and download links still point to the previous packages, archives and checksums.

## Constraints and acceptance evidence

- With a fixed toolchain and baseline, change only an unrelated lockfile entry. Verify the preview retains every command and stages no CLI uploads. Compare packaged outputs across targets to establish that reuse is safe.
- Change a transitive dependency used by one command, then a shared packaging input. Verify the first selects only its consumer and the second selects every affected command, including all distribution formats.
- Preserve [existing reuse safeguards](../work_completed/TOOL-200-cli-release-reuse.md). Missing or incompatible fingerprints must never establish a match. Verify retained origins and account for any one-time refresh when changing fingerprint inputs.

## Outcome

The next release selects all commands once because the shared build script and source list changed. The v3 encoding and origin verification stay intact. Later changes to Mocha's private dependencies leave the command hashes alone. Unknown formats and unresolved or ambiguous selectors retain the entire lock. Removing the lock outright would lose evidence of a change beneath an unchanged npm request.

### Component map and test walkthrough

- The [npm packager](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/NpmCliPlugin.kt) copies the manifest and compiled Kotlin output, without bundling node_modules. The CLI build uses the same manifest producer, avoiding an install or link for selection. [CliYarnTest](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/CliYarnTest.kt) exercises this decision with fixed manifests. `updatingOnlyTheTestRunnerDependencyKeepsTheCommandInputs` caught whole-lock selection. `changingATransitiveDependencySelectsOnlyItsConsumer` caught ignoring a nested selector and distinguishes unrelated and empty graphs. `ambiguousResolutionKeepsTheWholeLockAsEvidence` caught silently taking the last entry. The focused suite took 0.085 s.
- [DistributionTest](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/DistributionTest.kt) checks the planner separately. `unchangedReleaseLinksToOriginalChecksumsAndRequiresNoNpmDownloads` checks all six links and empty npm staging. `onlyChangedDiggerNeedsANewTarballAfterTwoSkippedReleases` checks saved origins and the sole selected package. `legacyCliHashesCannotAuthorizeReuseEvenWhenTheyMatch` and `githubUploadsCannotAuthorizeReuseUntilFailedNpmDeliveryIsRecovered` cover incompatible records, missing npm delivery and a corrupt checksum.
- The [root build](../../build.gradle.kts) uses the same selected commands for npm, both ZIPs and their checksums. The shared input change below and [TOOL-204](TOOL-204-cli-publication-inputs.md) cover all-command invalidation. Evidence combines actual manifests, planner tests and released files. No scratch rehearsal, fixed-version archive rebuild or live publication.

**Independent review** — A read-only Codex reviewer checked the build, generated manifests, planner and tests. It identified the first-entry whitespace issue and the need for a second nonempty graph and rechecked both fixes (about a minute, token count unavailable). Subsequent duplicate-selector fallback and malformed-edge handling received author review only.

## Execution log

- 2027-01-01 — Release 5.31.1 retained every Maven Central and Plugin Portal publication but selected Tagger, Digger and Work Cards again. Compared with 5.31.0, the regular files in each npm tarball differed only by release version in the package manifest and generated JavaScript. The shared Yarn lockfile changed too. Its contribution to selection and the equivalence of the JVM and Linux archives remain unverified.

- 2027-01-01 — Of the files changed across the two tags, only the CLI yarn.lock appeared in the three command manifests. Mocha reaches minimatch and @isaacs/nonrecursive-glob-match. Compared the published regular files, including nested JAR contents. After normalizing release versions the npm and JVM payloads matched. Each Linux executable differed only in the GNU build ID, UTF-16 version and its stored string hash (0x5d10feb9 to 0x5d10feba).
- Gradle 9.9.4, Java 22+36-FR, Kotlin 2.5.0, Linux x64 inputs at 9.9.6. Tagger alone recorded @js-joda/core from tagger-core. Digger and Work Cards recorded empty Yarn values. Editing only shared CliYarn.kt changed all three hashes. Warm cliReleaseInputs elapsed time was 1.60 s before and 1.50 s after. Initial runs varied from 20 to 30 s with build logic compilation. No speedup inferred.
