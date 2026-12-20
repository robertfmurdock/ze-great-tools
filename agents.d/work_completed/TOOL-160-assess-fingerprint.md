# TOOL-160 — Assess Fingerprint for the January major release

**Work card protocol: 6**

## Goal

Someone shipping software needs to know what has to be rebuilt or distributed again and what can safely be left alone.
Give RoB ranked advice for January 2027. Keeping current behavior is a valid finding.

## Outcome and uncertainties

RoB clarified that changing a POM must change the aggregate. Whether a particular change warrants a release remains a separate Tagger decision. The biggest uncertainty is how often checkout paths vary on actual runners. Two local checkouts establish a reproducibility defect, not its hosted frequency. Stable runner paths could lower the second priority. No hosted run, registry check or external usage census.

**January 2027 advice, in order.** Ranked under [TOOL-155](TOOL-155-plan-january-major-release-assessments.md#constraints-and-acceptance-evidence). RoB owns adoption.

1. [Include Maven publications in the aggregate](../work_completed/TOOL-171-fingerprint-maven-publications.md). High benefit and risk reduction. Prevent a false match from suppressing changed files. Removes manual reconciliation of the snapshot gate with Maven evidence. Moderate effort to share validated publication identity and test selective releases. Adds producer work for aggregate-only runs here. Existing CI already requests both. Opt in here with a possible first mismatch against an old digest.
2. [Make CLI KLIBs reproducible](TOOL-172-reproducible-cli-klibs.md). Avoid unnecessary release investigation and false mismatches on relocated builds. Moderate benefit, lower risk than missing a change. Small to moderate producer and verification effort. Removes checkout noise with no caller migration, though old archive bytes may differ once.

Both gains are available on the current major. No January removal proposed for [TOOL-156](../work/TOOL-156-january-major-removals.md).

## Which evidence earns its place?

After TOOL-171, the simplest workflow would compare one digest at the previous version. A match would cover both tracked production inputs and selected Maven files. A mismatch leaves versioning to Tagger. Only someone explaining a change or planning publication needs more detail.

| Remove or combine | What remains possible | What breaks or moves |
| --- | --- | --- |
| Replace the aggregate with the Maven inventory | Detect the two POM changes | The CLI edit below changed a distributed tarball with all 50 Maven coordinates unchanged. Adding non-Maven inputs back recreates the aggregate’s scope. |
| Derive the decision from both TSVs at comparison time | A new reader could combine two complete reports | Requires two prior downloads even for a match. Project rows omit the plugin prefix and binary lengths. A missing prior TSV would now disable the decision. The existing digest costs 64 bytes. |
| Drop the publication TSV after hashing | Detect that something changed | A digest cannot recover affected coordinates or file roles. Selective planning needs that baseline even for projects outside production selection. Regeneration requires rebuilding the previous revision. |
| Drop the project TSV | Snapshot and Maven selection can work without it | Lose build and project attribution, participation and direct versus dependency explanations. The diagnostic log showed changed archive names but lacks these ownership relationships. |

The project TSV is the strongest removal candidate for a gate-only caller. In the a4e7d9e7 sample it was 197,876 bytes versus 35,829 for Maven and 148,129 for the separate diagnostic log. Removing its release asset would save transfer and storage after migrating [asset validation](../../build.gradle.kts#L306-L316) and [planned release checks](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PlannedPublication.kt#L73). It would leave the same production discovery and hashing. Combining both TSVs into one download still needs distinct owners, matching rules and failure states. No evidence that transfer dominates or that users can give up project explanations. Revisit if a smaller diagnostic can reproduce the owner and dependency cases below. Keep all three roles, sharing the publication comparison rules at generation.

## Flow and evidence

### Release question → project explanation

The release owner needs to distinguish “what inputs moved?” from “which delivered version can I reuse?” In [Build](../../.github/workflows/main.yml#L58-L116), previousVersion and fresh staging choose the baseline for them. A local investigator follows the [two-revision guide](../../tools/fingerprint-plugin/README.md). The 5.11.1 tag generated only aggregate evidence. Used a source archive of cd87babf as a stand-in release revision and a4e7d9e7 as candidate, default targets without nativeCli throughout.

```sh
./gradlew aggregateFingerprints -Pversion=5.11.1
cp build/project-fingerprints.tsv /tmp/release.tsv
# In the candidate checkout
./gradlew -q compareProjectFingerprints --baseline=/tmp/release.tsv -Pversion=5.11.1
```

Observed `:command-line-tools :work-cards-cli dependency-affected | changed classpath main`. Three hashes under that key differed. The candidate’s inputs.txt listed work-cards-core, cli-tools and tools-annotations JS directories all named main. The row cannot attribute a producer or require a CLI upload. A separate a4e7d9e7 archive reproduced the candidate project TSV exactly. Multiple inputs changed across revisions, so no single cause inferred.

### Project explanation → snapshot decision

[FingerprintPlugin](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/FingerprintPlugin.kt) reads fingerprintConfig. Root participates, includedProjects selects by name (empty means all), includedBuilds opts in named builds. Ordinary root application installs input support on subprojects. Under isolation apply the plugin to each participating project. Java main, reflective Kotlin Main discovery, resources, outgoing binaries and resolvable non-test compile classpaths feed local indexes. Project paths and file URIs travel via outgoing variants. Absolute indexes stay local. Root resolves them, groups by kind and retains ownership.

[Generation](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/FingerprintTask.kt) feeds plugin version, binary names, lengths and hashes, relative sources and bytes to the digest. Files use raw bytes, directories sorted relative entries. Gradle classpath normalization needs separate name inputs for renames. [Project evidence](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/ProjectEvidence.kt) uses the same pass. [Aggregation](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/AggregateFingerprintsTask.kt) hashes sorted build digests, merges diagnostic logs and labels sorted project rows with version and target. Older missing project data yields incomplete. [Project comparison](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/CompareProjectFingerprintsTask.kt) compares owner/kind/name groups. Those rows lack the digest prefix and binary lengths. The log helps debug a mismatch but lacks the portable owner contract. Zip consumers can already select just the needed providers.

For the same revisions [aggregate comparison](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/CompareAggregateFingerprintsTask.kt) printed FINGERPRINT_MATCH=false and failed. CI continues. Only a successful match runs the [root export](../../build.gradle.kts#L159-L168). Otherwise the initialized false leaves [Tagger](../../tools/tagger-core/src/commonMain/kotlin/com/zegreatrob/tools/tagger/core/ChangeType.kt) to apply its other rules. The CLI row never enters Tagger. Even a mismatch promises no stable release.

### Snapshot decision → publication evidence

In a disposable a4e7d9e7 archive, ran aggregateFingerprints and :tools:generatePublicationFingerprints, saved both reports and the digest, then changed only [pom.description](../../tools/fingerprint-plugin/build.gradle.kts#L85) to “Updated description”. Repeated the three CI comparisons at 5.11.1. FINGERPRINT_MATCH=true, identical project TSV, yet fingerprint-plugin and its plugin marker each printed `changed | changed pom`. The other 48 coordinates were unchanged. CI would force snapshot and skip stable preview. TOOL-171 should yield FINGERPRINT_MATCH=false from the changed digest itself. The publication report identifies both POMs. Tagger still decides release eligibility.

Offline saved-file probe with synthetic jar and POM rows and explicit candidate returned `g:app:5.11.1 changed | changed pom` for a digest-only POM difference. Changing the candidate label to jvm yielded `unavailable` with target mismatch (default vs jvm). A missing baseline yielded `unavailable` with missing baseline. Both succeeded with zero result rows. Check the header, recover the actual release asset and regenerate with matching version and targets. Relabeling cannot change the compiled targets. A valid subset can silently omit files.

[Publication indexing](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationFingerprintsTask.kt) follows producers for Maven artifacts, POM and advertised module metadata, streaming size and hash per role. Included inventories need matching complete headers at default paths. [Tools](../../tools/build.gradle.kts#L30-L48) selects all publication projects separately. Inheriting the production filter once covered [32 of 50 pairs](../fingerprint-dogfooding.md#covering-the-release-graph). Folding this into every input scan would impose Maven assembly on nonpublishers and lose independent selection. The [reader](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/ComparePublicationFingerprintsTask.kt) matches coordinates across owner moves, requires consistent versions and unique roles and compares bytes by extension/classifier. A marker can consist entirely of a POM.

### Publication evidence → retention

[Root preview](../../build.gradle.kts#L170-L184) compares again from staged assets and the Tools inventory. [PreviewPublication](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PreviewPublication.kt) checks release evidence, coverage and version records, propagates changes through references and pairs Portal markers. An equal JAR with changed POM, an unchanged dependent pointing to an advancing library, or an origin lacking channel success cannot justify retention. Require confirmed delivery for each retained version under CI listing checks. Uncertain retrieval can block planning. Known absence or unusable records can yield full plans. A channel success still cannot establish public availability. Preview is advisory in ordinary full mode. Planned stable delivery separately saves uniform candidate assets, prepares assignments and verifies versions. Neither mode infers npm delivery from Maven rows.

The initial comparisons already share one Gradle invocation. Stable preview repeats comparison after version and listing are available. Reusing the earlier report alone loses linkage to current inputs after a failed run or intervening edit. No measured resolution bottleneck. A trustworthy binding to both inputs and successful generation could change that tradeoff. Gradle up-to-date checks avoid local producer work. They cannot identify the last delivered release on another runner. Explicit saved candidates already avoid producer resolution for offline readers.

### Counterexamples from the second review

- **Same Maven inventory, changed distribution.** In a fresh a4e7d9e7 archive at 5.11.1, default targets and build cache disabled, changed “Suggest” to “Recommend” in Work Cards CLI next help. The project comparison named NextWorkCard.kt, the JS KLIB, JVM JAR and @build work-cards-js.tgz. The aggregate changed. All 50 Tools publications compared unchanged. Reverting restored FINGERPRINT_MATCH=true.
- **Same sources, different aggregate.** Two fresh archives at distinct paths with those settings produced identical Tools inventories. Aggregate prefixes cf1fef55 and 2f55be64 differed. Only three project rows differed, the CLI JS KLIBs. Each had different default/manifest and default/ir/strings.knt entries. The latter contained absolute generated Version.kt paths. This narrows the investigation to producers. It does not establish that changing one compiler option suffices.
- **Same files, different owners.** Rewrote the three owner fields in a saved inventory and reversed all 228 rows. Explicit offline comparison reported 50 unchanged. Hashing the TSV verbatim would give different results. Validate ownership within each inventory before comparing file identities across inventories. This probe exercised the reader only.
- **Different selected versions.** [TOOL-145](TOOL-145-selective-maven-release.md) verified mixed staging and uniform candidate preservation. That work predates Maven coverage in the digest. Using assigned deployment versions to seed the next comparison could make an unchanged build appear changed. TOOL-171 now requires the round trip with the exact assets selected for release.

## Alternatives from the independent brief

- Receipt — the existing preview already gives advance, retain and remove reasons. The missing piece appears earlier, when preview never runs. One combined verdict would mislead users who only need input diagnostics or compare someone else’s saved files.
- Rehearsal — changing a checkout and rerunning preview approximates it. Interactive subtraction needs reproducible alternate builds, dependency propagation and customer installation data. Removing a row by hand would misrepresent the graph.
- Invisible delivery — [npm retry](../context/GITHUB_ACTIONS_PLAYBOOK.md#retry-one-channel) can skip an existing matching tarball. Extending that experience to Maven transfers work to immutable artifact storage, complete destination history and reconciliation of partial deployments and pending reviews. Until then, assuming success hurts consumers missing a retained dependency.

## Platform and test walkthrough

Gradle/JVM is the supported adapter, including its task types, extension, options and provider helper. JS artifacts are inputs. Leave discovery, producer scheduling, filesystem reads, hashing and TestKit on JVM. Project grouping, header checks, coordinate/role validation, ordered differences and report rendering could share common Kotlin scenarios for a second reader. Keep them internal today. No demonstrated second runtime or evidence that repeated fixtures originated from an LLM. The selection cost has independent graph evidence above.

From the saved-file caller, [PublicationComparisonFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/PublicationComparisonFunctionalTest.kt) “omitted baseline remains unavailable with a saved candidate” uses a valid header-only candidate, omits baseline and requires exact console and unavailable TSV. Treating absence as empty would print No publications and fail both expectations. The offlineReader helper hides the generation trap. A clearer fixture name would say generation fails if scheduled. The neighboring “baseline alone tracks a resource edit and its reversal with configuration cache reuse” makes the opposite path visible. It cleans after saving, edits a resource, compares, restores and compares again. Exact jar/module differences then unchanged rows catch stale evidence on reuse. Neither test establishes the release decision. The three-task probe above covers that handoff locally through the comparison outputs, with workflow consequences inferred from wiring.

[ProjectFingerprintFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/ProjectFingerprintFunctionalTest.kt) “producer change reaches consumer classpath while test edits leave unrelated project unchanged” edits a producer resource and unrelated test after saving a baseline. Exact owner statuses plus producer.jar and the resource path catch lost propagation or test leakage. “relocated composite keeps duplicate project paths and build inputs distinct” compares whole manifests and checks both owners. Its fixture cannot expose absolute paths embedded by CLI compilation. The saved-manifest test “saved manifests explain POM and classifier differences independently of owner and row order” renames the marker owner while changing another publication. Exact console and TSV results require an unchanged marker. The new aggregate needs its own isolated owner-only control because that test exercises only the reader.

## Execution log

- 2026-12-20 — Independent brief, before investigation. Assume the shipper wants confidence in what customers receive and can investigate surprises.
  - Simplest — select a destination for a receipt. “Rebuild the app. Redistribute the existing installer. Leave the docs alone.” Expand each reason since the last successful delivery there.
  - Most exciting — rehearse by dragging a change out, see the rebuild list shrink, put it back and see which customers need an update.
  - Job disappears — publish normally. Reuse verified outputs and send only what each destination lacks. Interrupt only for uncertainty. “Rebuild now or investigate the missing build record?”

- 2026-12-20 — The tag lacked project evidence. Substituted a later baseline, then isolated the descriptor change in one checkout. Reviewed the assessment and follow-up against [TOOL-155](TOOL-155-plan-january-major-release-assessments.md), existing Tagger cards and release wiring. Kept the warning repository-local. No production or test changes, policy approval or removal.
- 2026-12-20 — Reopened at RoB’s request to reassess the three representations after correcting the aggregate requirement and to strengthen TOOL-171.
- 2026-12-20 — Superseded the original warning advice after [RoB’s correction](../failure-log.md#tool-160). Reviewed both cards against the three counterexamples, release asset wiring and existing tests. Kept the two producer outcomes independent. No runtime changes or removal approval.
