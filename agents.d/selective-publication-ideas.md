# Selective publication ideas

Keep one Tagger version per release. For selective publication, consumers import the [Tools BOM](../tools/tools-bom/build.gradle.kts) and omit versions on covered dependencies. Each constraint points to the version actually published for that module. Consumers should not assume every module exists at the repository version.

The [consumer trial](work_completed/TOOL-138-selective-release-consumers.md) resolved the updated Certifier implementation and the retained Fingerprint implementation together using only the BOM for their versions. Gradle’s plugins block still needs a published version for each plugin ID because project BOM constraints do not select plugin markers.

Before rollout, check that the BOM covers the dependencies consumers should declare directly and decide how users find the applicable BOM when its constraints stay unchanged. [Local upload estimates](work_completed/TOOL-137-central-publication-savings.md) and [registry history](work_completed/TOOL-139-confirmed-publication-history.md) address separate questions. Full publication remains the default.

## Comparison baseline

Use the previous tag and its published GitHub release as the baseline. Selective planning requires a complete, compatible publication fingerprint manifest and version record for that tag. Registry delivery follows GitHub publication. The record describes intent. [Distribution history](context/GITHUB_ACTIONS_PLAYBOOK.md#stable-distribution) supplies separate evidence of channel completion.

- With a valid baseline, plan selectively. Block deployment if any retained origin lacks successful delivery evidence on its channel. Never expand the upload to compensate for uncertain delivery.
- On the first release, or when the previous release is confirmed absent, unpublished or missing required assets, plan a full Tools publication at the next eligible fresh stable version. Do the same for malformed, incomplete or incompatible baseline data, including unknown versions. Record the reason. The resulting complete release becomes the next baseline.
- If access, an outage or an interrupted transfer leaves the baseline uncertain, retry or stop. A failed download or ambiguous 404 alone cannot justify a full upload.

Following the original [TOOL-152](work_completed/TOOL-152-previous-release-assets.md), keep retrieval in the [release workflow](../.github/workflows/main.yml). Ask Tagger for the previous version once. Use a fresh directory per attempt and expose each file only after its download succeeds. Each consumer interprets its own files. [TOOL-143](work_completed/TOOL-143-release-publication-versions.md) consolidates retrieval alongside the version record.

## Fingerprint plugin

- [TOOL-142](work_completed/TOOL-142-publication-fingerprints.md) generates a portable manifest of Maven publication files.
- [TOOL-147](work_completed/TOOL-147-compare-publication-fingerprints.md) compares two saved manifests and explains file differences without rebuilding.

## This repository’s release process

- [TOOL-146](work_completed/TOOL-146-release-fingerprint-assets.md) packages the manifest, retrieves the previous GitHub release asset and shows the comparison in CI.
- [TOOL-143](work_completed/TOOL-143-release-publication-versions.md) records the applicable module, BOM and plugin versions in GitHub Releases.
- [TOOL-144](work_completed/TOOL-144-preview-selective-publication.md) owns all selection decisions. It emits one plan and renders the preview from it.
- [TOOL-148](work_completed/TOOL-148-rehearse-selective-publication.md) applies the plan locally, generates metadata and verifies consumers.
- [TOOL-145](work_completed/TOOL-145-selective-maven-release.md) wires the same plan into stable deployment and verifies rollback.
- [TOOL-141](work_completed/TOOL-141-retry-maven-publication.md) covers retaining original publication files and retrying missing deployments during an incident.

## Could another Gradle build use this planner?

The pitch is a Gradle plugin that lets a monorepo publish only the modules needed to deliver a change to consumers. In the [Work Cards trial](work_completed/TOOL-148-rehearse-selective-publication.md), a core change needed a new plugin publication and marker even though the implementation JAR was identical. A planner could explain that chain and assign versions consistently across plugin markers, BOM constraints and multiplatform variants.

One option is a standalone planner with optional integrations. The main coupling risk is requiring consumers to adopt our entire release process to use it.

- Accept a candidate version from Tagger or the build’s own versioning system.
- Accept publication comparisons through a documented format that Fingerprint or another producer can supply. Decide which format to support before exposing it as a public API.
- Combine those comparisons with the dependency graph and previous version record. Produce one plan showing which coordinates advance or retain their versions and why. Check generated metadata against that plan.
- Leave previous-release retrieval, CI orchestration and registry uploads to the consuming build.

Revisit extraction after observing real selective releases here and finding a second interested repository. Can that repository reproduce the Work Cards scenario with its own versioning, CI and artifact storage, without applying Tagger or Fingerprint? Use that trial to decide whether a standalone plugin, a Fingerprint feature or continued internal use makes sense. The choice remains open.

## Should release fingerprinting become a shared plugin?

**Advice, 2026-12-21.** Keep the orchestration local for now. The reusable part is a safe download for one tag and a deferred explanation of a digest difference. Both builds already have a way to calculate a version and attach files. Only Tools currently consumes both inventories. A combined plugin could save one Gradle invocation on a difference, at the cost of bringing authenticated downloads into Gradle. Reconsider a separate integration if both consumers adopt the same reports, retry policy and result semantics and need that operation outside Actions. Adoption and distribution remain maintainer decisions.

### What runs today

Count from the first previous-version lookup through version calculation, inclusive. Count executed Actions steps and wrapper launches on the ordinary match and mismatch paths. Exclude setup, build, planning and release. Count dedicated upload steps separately. These counts come from source inspection. Runtime was unmeasured.

| Consumer | Match steps / launches | Mismatch steps / launches | Dedicated upload steps |
| --- | --- | --- | --- |
| [Tools workflow](../.github/workflows/main.yml) at `7648b2cc` | 3 / 3 | 7 / 4 | 0 |
| Jsmints `.github/workflows/main.yml` at `afb9729d`, lines 58–107 | 2 / 3 | 3 / 4 | 1 |

- **Tools.** Stage the digest, compare, calculate. On non-match add two TSV downloads, one joint comparison and a log diff. The [root build](../build.gradle.kts) exports true only after aggregate equality. A missing digest leaves the job default false. Of the diagnostic files only the Maven TSV gets two download attempts. The log downloads directly into the fresh directory and the diff follows success.
- **Jsmints.** Check Fingerprint resolves, downloads and compares. Diff Fingerprint Manifest resolves again and downloads the log. Both downloads ignore failures and reuse fixed paths. A prior digest can survive a failed transfer. Generate Version consumes the shell's boolean. The root build pins Fingerprint 5.11.1 and Tagger 5.11.0 via the catalog. No TSV comparison runs. The [coverage rehearsal](fingerprint-dogfooding.md#jsmints-maven-coverage) found three released-file edits that left that aggregate unchanged. Safe transport alone cannot fix missing inputs.

### Worked consumer flow

Suppose the previous tag is `1.2.3`. Both builds use full history and default targets. The following is a proposed arrangement of existing commands, assuming Jsmints upgrades for the four-file case. Each numbered block is one Actions step. Keep the checkout and refs fixed through calculation. Resolving the baseline once does not pin Tagger's own Git queries.

1. **Check.** Set the job default for `FINGERPRINT_MATCHES_PREVIOUS` to false. Capture a successful `./gradlew -q previousVersion` once. Accept a numeric three-part version as in Tools, check null against a successful empty tag listing, and reject anything else. For a valid version set `PREVIOUS_VERSION` and a fresh absolute `PREVIOUS_ASSETS` directory in the current shell and append both to `GITHUB_ENV` for later steps. Stage only `aggregate-fingerprint.txt` from that tag. Run the first command below at the previous version. Tools already exports true in the task's success action. Jsmints would export true on successful comparison. Keep the step tolerant of unavailable inputs.
2. **Explain.** With a resolved baseline and no match, stage `project-fingerprints.tsv`, `publication-fingerprints.tsv` and `aggregate-fingerprint-manifest.log` independently. Run the second command even if one TSV is missing. Compare project rows to locate changes and Maven coordinates, extensions and classifiers to identify affected files. A changed POM can explain a mismatch with unchanged project rows. Diff the two logs with `diff -u` only for a successful download and a current log from this run. Isolate errors so a failed Gradle report cannot skip the log. Preserve the previous Maven file for Tools planning.
3. **Calculate.** Run the third command in a required step. True forces a snapshot. False leaves branch and commit policy to Tagger. Use its exported `TAGGER_VERSION` for subsequent builds. Never upload the comparison run's outputs as the next baseline.

```sh
# Commands within the three steps, with the staged directory bound to d in each reader
./gradlew -q -Pversion="$PREVIOUS_VERSION" -PfingerprintCompareToFile="$d/aggregate-fingerprint.txt" compareAggregateFingerprints
./gradlew -q --continue -Pversion="$PREVIOUS_VERSION" \
  compareProjectFingerprints --baseline="$d/project-fingerprints.tsv" \
  comparePublicationFingerprints --baseline="$d/publication-fingerprints.tsv"
./gradlew calculateVersion -PexportToGithub=true -PtaggerForceSnapshot="$FINGERPRINT_MATCHES_PREVIOUS"
```

**Download rule for both examples.** Actions supplies repository and credentials (Tools uses the job token, Jsmints a PAT). Use read access for retrieval. For each allowlisted name run `gh release download "$PREVIOUS_VERSION" -p "$name" -O "$part"` with a unique part path per attempt. Promote by rename only on success. Retry just the failed name within a bounded budget, never consume part files, and start a new directory on job rerun. Report only tag, asset name and sanitized outcome. Keep tokens out of arguments, Gradle inputs, caches and reports. The [local transfer probes](work_completed/TOOL-152-previous-release-assets.md#evidence-walkthrough) found that a batch could succeed with an omitted file and a failed transfer could leave bytes. Exit status alone cannot distinguish absence from denied access.

| Condition | Tools and proposed four-file Jsmints | Jsmints with only digest and log, using the same safe staging |
| --- | --- | --- |
| Equal complete digest | True, skip all three report downloads | True, skip log |
| Different digest | False, explain with both TSVs and log | False, diff log only |
| First release confirmed | False, skip comparison and reports. Tools records first-release for planning | False, no downloads |
| Optional report missing | Mark that diagnostic unavailable, keep siblings and digest decision | Missing log leaves the decision unchanged |
| Digest download fails | Unavailable, false. Try reports at the known tag, regenerate current inputs as needed | Unavailable, false. Only diff if both logs are current |
| Retry interrupted | Discard partial bytes, keep completed siblings. An unfinished digest cannot match | Same rule even if an older digest would match |

Unknown history or invalid version means unavailable without a fallback to latest. The [aggregate comparator](../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/CompareAggregateFingerprintsTask.kt) compares trimmed strings. A reported mismatch differs from a missing input or failed build. For the proposed flow require a complete SHA-256 digest from the intended release and matching target configuration before accepting equality. The digest alone cannot prove provenance, completeness of producer coverage or target identity. Reject untrusted saved inputs. Locally substitute a known tag's saved files and matching target flags for staging. The [offline Maven comparison](../tools/fingerprint-plugin/README.md#compare-saved-maven-publications) also accepts two saved TSVs. Tools still applies its separate listing, version-record and delivery checks before deploying.

### From candidate to release

If Tagger returns stable `1.2.4`, regenerate at `-Pversion=1.2.4` with the same fingerprint targets.

- **Tools** keeps `main`, draft releases, aggregate builds command-line-tools, tools and tools-plugins, and `includedPublicationManifest("tools")` as the Maven producer. The root binds it to aggregate and comparison. `saveCandidateFingerprints` copies the aggregate outputs and Tools inventory to `build/candidate` before planning. The separate Linux CLI preparation and check use `-PnativeCli=linuxX64`. The uniform save and previous comparison omit that flag. `releaseAndDistribute` supplies the saved files via `tagger.githubReleaseAssets` for planned releases, protecting them from later mixed-version builds. Tagger validates and uploads before draft publication. Snapshots take the separate release path.
- **Jsmints** keeps `master`, detached-head policy, libraries and plugins, and its Maven pause. Today `assemble check` regenerates the aggregate, then `release` runs at the calculated version. A best-effort `gh release upload --clobber` targets that version with the digest and log. For four files, upgrade Fingerprint across the composite, include wrapper-processor and both BOM projects in the libraries publication selection, apply Fingerprint to dependency-bom and select only `bom` there. The [later audit](fingerprint-dogfooding.md#jsmints-coverage-audit) verified 140 files in 31 publications in a rehearsal. Expect a digest transition when adding Maven inputs. Use the following root wiring with compatible current plugins, replacing the upload step if Tagger should own upload failure. To retain best-effort semantics instead, keep the step and add both candidate TSVs.

```kotlin
fingerprintConfig { includedBuilds = listOf("libraries", "plugins") }
val inventory = tasks.generatePublicationFingerprints.flatMap { it.manifest }
tasks.aggregateFingerprints { publicationManifest.set(inventory) }
tagger {
    releaseBranch = "master"
    githubReleaseEnabled.set(true)
    githubReleaseAssets.from(tasks.aggregateFingerprints, inventory)
}
```

### Equivalent four-file options

Hold the three step boundaries above fixed for both consumers. Count repeated configuration as four explicit incoming asset names per repository, one version lookup, one snapshot mapping and one outgoing file collection. The [existing providers](work_completed/TOOL-151-fingerprint-assets.md) already carry producer dependencies. All options retain each repository's selection, branch, credentials, candidate handling and upload policy. Counts below are design estimates per repository. No proposed task exists today.

| Owner and proposed consumer change | Steps match / mismatch | Gradle launches match / mismatch | Repetition and support cost |
| --- | --- | --- | --- |
| Local steps above | 2 / 3 | 3 / 4 | Eight incoming name bindings across two builds, two staging implementations. No new API |
| Tagger retrieval only | 2 / 3 | 3 / 4 | Replace each staging block with a Tagger download task in the same graph as its comparison, with explicit ordering and paths. Still eight bindings. Share retry handling but add GitHub transport, per-file results, CLI flags, .tagger precedence and JVM/Node specs |
| Fingerprint comparison with deferred retrieval | 2 / 3 | 3 / 3 | Configure a GitHub source and Maven provider. One shared set of four names. Fetch reports inside the comparison invocation only after non-match. Explain step reads saved diagnostics. Adds authenticated I/O and retry semantics to a file-based Gradle plugin |
| Separate Gradle integration | 2 / 3 | 3 / 3 | Apply one additional plugin per root, pass the same source and provider. Same name savings. Isolate GitHub and optional Tagger wiring but publish, document and test compatibility with both plugins |

For either combined design, Check would run `previousVersion` then a proposed `compareRelease -Pversion=1.2.3` with repository and fresh directory inputs. Return match, mismatch or unavailable plus per-file outcomes and paths. Keep remote reads uncached, allow saved inputs without GitHub, and preserve successful files for other consumers. Explain would render the result without another Gradle launch. Calculate stays separate because repository policy consumes the result. A retrieval-only Tagger task would instead take an explicit tag and names, leaving interpretation with the caller. Packing steps together alone saves no launches. None of these estimates establishes runtime savings or live GitHub behavior.
