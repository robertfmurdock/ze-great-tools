---
load_when: adding or modifying GitHub Actions workflows
cost: ~1800 tokens
brief: thin YAML (GitHub-specific only), logic in Gradle tasks, local equivalence required
---

# GitHub Actions Playbook

## Purpose
Use GitHub Actions to provide the execution environment and report results. Follow [Let Gradle schedule the work](GRADLE_PLAYBOOK.md#let-gradle-schedule-the-work) when choosing workflow steps and Gradle entry points.

## When To Use
- Adding or modifying GitHub Actions workflows
- Moving CI logic between YAML and Gradle

## Critical Facts
- Workflow YAML is thin and declarative
- Business logic lives in `./gradlew` tasks, not workflow YAML
- GitHub Actions is the only supported publisher. Keep verification runnable locally to the extent the host supports it.
- Failures must terminate with non-zero exit codes

## Constraints
- Use `run: ./gradlew <task>` instead of multi-line shell scripts
- YAML contains only GitHub-specific concerns:
  - Triggers, permissions, checkout/setup/auth
  - Artifact and PR plumbing
- Business rules and gating logic belong in Gradle tasks
- No non-trivial parsing/branching in workflow shell blocks
- Configuration values defined once (in Gradle, not duplicated in YAML)
- Required preconditions must fail explicitly (no silent skips)
- `GITHUB_STEP_SUMMARY` for diagnostics only, not as failure substitute

## Key Files
- `.github/workflows/*.yml` — workflow orchestration only
- Gradle task definitions — actual automation logic

## Decisions
- Actions owns runner selection, permissions and GitHub integration. Gradle owns build orchestration.
- Repository policy independent of GitHub event payload shape where possible

## Common Mistakes
- Duplicating configuration values in YAML and Gradle
- Embedding business logic in workflow shell blocks
- Silent failures when preconditions missing
- Using `GITHUB_STEP_SUMMARY` instead of failing the run

## Validation
- Test workflow syntax with `workflow_dispatch`
- Test automation logic locally via Gradle first
- Verify the same Gradle entry points produce equivalent results locally

## Change Reporting
Report for each workflow change:
- What moved out of YAML and destination
- Which Gradle tasks now own decision logic
- Which Gradle invocations were added or removed and why any new boundary is necessary
- Local command for dry-run verification

## Release checks

Put every ordinary release prerequisite in the Build step's Gradle `check` graph. This is the invocation monitored by GitHub Checks and included in test reporting. Verify that `check` selects the work even without dashboard reporting tasks. Keep publication side effects in the release and distribution steps.

## Diagnosing Build cache reuse

A restored Gradle home leaves substantial work. In the Dec 21, 2026 sample, fewer task hits coincided with slower checks in both stable pairs. The logs identify recurring work but cannot rank misses by seconds saved.

Use `gh run view RUN_ID --json jobs` for job and step timestamps and `gh api repos/robertfmurdock/ze-great-tools/actions/jobs/JOB_ID/logs` for the matching job log. Use the post-action summary's **Restored Key** (the request can name the current revision). Sum reported sizes once per restored or saved Gradle entry, including the home index and its separate archives. Setup and post step seconds include overhead and concurrent transfers. Job seconds include cleanup and exclude queueing.

The [original five runs](../work_completed/TOOL-200-cli-release-reuse.md#hosted-comparison) plus the next two completed runs through #1598 used Ubuntu 26.04 x64 image 20261214.36.1, Zulu 21.0.13+1.2, Gradle 9.9.4 and setup-node v24.24.0. Links open job logs. Keys abbreviate the source SHA of the fallback `gradle-home-v2|Linux-X64|build-job[27df40b80d25f4e0c5be504ed712742e]` and the hash of `gradle-build-cache-v2`. Transfer columns show decimal MB rounded from bytes and step seconds. A dash means no Gradle save.

| Run and path | Revision / version | Home / build cache | Restore MB / s | Save MB / post s | Check s | Job s | Check E/F/U | Release E/F/U |
|---|---|---|---|---|---:|---:|---|---|
| [1589 update snapshot](https://github.com/robertfmurdock/ze-great-tools/actions/runs/50740488476/job/156574286938) | df4c2c97 / 5.16.1-SNAPSHOT | db42286d / 50f2ff64 | 1859 / 15 | — / 1 | 462 | 846 | 442/197/88 | 473/4/579 |
| [1595 main snapshot](https://github.com/robertfmurdock/ze-great-tools/actions/runs/50862123350/job/156986456321) | 7af02272 / 5.18.1-SNAPSHOT | 0ee507a2 / b87a111d | 2042 / 23 | 1021 / 47 | 1052 | 1692 | 590/43/88 | 474/0/582 |
| [1593 main stable](https://github.com/robertfmurdock/ze-great-tools/actions/runs/50839390691/job/156907212980) | 124f228f / 5.18.0 | 33cd16f2 / 71d5c95f | 1935 / 19 | 908 / 14 | 476 | 869 | 885/131/121 | 372/20/643 |
| [1594 main stable](https://github.com/robertfmurdock/ze-great-tools/actions/runs/50854396174/job/156959430336) | 0ee507a2 / 5.18.1 | 124f228f / c0875e38 | 1989 / 15 | 961 / 31 | 697 | 1175 | 931/85/121 | 278/7/700 |
| [1596 main stable](https://github.com/robertfmurdock/ze-great-tools/actions/runs/50870042660/job/157014199218) | faeadfcd / 5.18.2 | 7af02272 / cba083fc | 2103 / 30 | 1045 / 23 | 342 | 636 | 358/188/182 | 232/6/743 |
| [1598 main stable](https://github.com/robertfmurdock/ze-great-tools/actions/runs/50883329050/job/157060368897) | efcae5cb / 5.18.3 | faeadfcd / 99864c63 | 2127 / 17 | 1109 / 30 | 633 | 1035 | 502/44/182 | 233/0/740 |

Read E/F/U from each Gradle actionable summary (executed, FROM-CACHE, UP-TO-DATE). Earlier quiet comparisons obscure their own outcomes. Version already reported 17 executed and 80 up-to-date in all six jobs. Stable preparation moved from after check (#1593–94, 1,137 actionable check tasks each) to before it (#1596 and #1598, 728 each). Snapshot skips preparation and has only one observation per branch type. Release inherits checkout outputs. For example, after the CLI target and planning changes all six CLI JVM and Node tests were up-to-date in release on #1595, #1596 and #1598. Executions include work such as [:dashboardTestSummary](../../tools-plugins/dashboard-test-summary/src/main/kotlin/com/zegreatrob/tools/dashboard/DashboardTestSummaryTasks.kt) whose current-context report disables caching by default.

**Closest stable comparison.** From #1596 to #1598 (Tagger asset listing to CLI verification wiring changes), the job grew 399s. Check accounts for 291s, staging the previous digest for 62s (25→87), and combined Gradle setup and post **fell** 6s. Within check, 147 distinct FROM-CACHE paths appeared without an outcome suffix next time, including 73 lintKotlin tasks and 16 compileKotlinLinuxX64 tasks. Search for `:tools:git-adapter:compileKotlinLinuxX64` and `:tools:convention-config:linkDebugTestLinuxX64`. This is a count of changed log labels. The net drop was 144 hits. Changed inputs, missing entries and eligibility cannot be distinguished from these logs.

**Recurring work.** All six checks logged compileKotlinLinuxX64, linkReleaseExecutableLinuxX64, linkDebugTestLinuxX64 and linuxX64Test without reuse labels under each of `:command-line-tools:{digger,tagger,work-cards}-cli`. All downloaded GCC/sysroot, LLDB, LLVM and libffi under ~/.konan. First download to final extraction start spanned 6.4–24.7s (6.4→18.5s in the closest pair). This interval excludes final extraction and overlaps other tasks. Other dependency fetch costs are unknown.

**Control.** The [three #1597 probe jobs](../work_completed/TOOL-203-native-dependency-cache.md) ran check alone on cad8b014 at 0.0.203-SNAPSHOT with the same Gradle keys as #1598, read-only. Seed, cold and warm restored 2127 MB each in 21/31/27s with post steps under one second at timestamp resolution. Checks took 344/364/405s and jobs 395/413/458s. Seed reported 493/227/1. Cold and warm had matching task path and outcome sets (472/248/1), yet removing all four downloads coincided with a 41s longer check. A single pair cannot estimate typical noise or a cache penalty.

All nine check scans required activation. Parallel log timestamps give no critical path. To validate a future change, compare repeated matched runs with the same source, version, toolchain, release path and initial cache. Confirm the targeted paths switch to FROM-CACHE or downloads disappear, then compare check and whole-job spread including transfers. Preserve main-only Gradle writes and native, archive, version and release verification.

## Planned Tools publication

The [comparison](../../tools/fingerprint-plugin/README.md#compare-a-release) stages `publication-versions.tsv` with `--stage-asset` alongside the digest and reports for a changed release. Fingerprint preserves the previous-version checkout inventory and descriptors under the root build directory during `compareRelease`. Keep those outputs through planning. Use a fresh `PREVIOUS_ASSETS` directory for each comparison. Leave `release.json` and origin archive downloads to the GitHub reader.

[.tagger](../../.tagger) sets the release branch, requires calculation evidence and pushes only the requested tag. Run `calculateVersion` in the same clean checkout as the release. Preserve the stable calculation record in Git metadata throughout the job. Start a new build in a fresh checkout if the version or commit changes. Use `tagger tag --version X.Y.Z --dry-run=true` to verify the handoff without writing a tag.

Every stable release requires a plan. A failed download, moved tag, unknown origin or inconsistent record blocks release. Restore the original evidence and repeat comparison before replanning. Use `previewPublication` for legacy diagnostics including the old all-unknown record. A diagnostic preview cannot authorize a stable release. Snapshot builds and ordinary checks run without deployment inputs.

For local verification, use the [workflow](../../.github/workflows/main.yml) checkout and staged inputs. Set `TAGGER_VERSION` to the fresh candidate, `PREVIOUS_VERSION` to the previous tag, `PREVIOUS_COMMIT` to its trusted peeled commit and `PREVIOUS_ASSETS` to the absolute directory of comparison downloads. `planPublication` reads the release and origin history with `gh`. Keep the directory and pinned values through approval so verification can repeat those reads. Use `./gradlew stageDistributionHistory` only for diagnostics. Only a confirmed first release uses `PUBLICATION_ABSENCE=first-release` with all three previous variables unset. From the repository root run:

```sh
./gradlew :command-line-tools:cliReleaseInputs -PnativeCli=linuxX64 -Pversion="$TAGGER_VERSION" --no-configuration-cache
./gradlew planPublication -Pversion="$TAGGER_VERSION" --no-configuration-cache
./gradlew checkRelease --continue -PnativeCli=linuxX64 -Pversion="$TAGGER_VERSION" --no-configuration-cache
./gradlew releaseAndDistribute -I gradle/release.init.gradle.kts --parallel --continue --dry-run -Pversion="$TAGGER_VERSION" --no-configuration-cache
```

Keep the same checkout and inputs throughout. Collect CLI inputs with Linux enabled before preview. Save the uniform candidate fingerprints with native targets disabled to match the published inventory. The plan writes the consumer record. Release verifies the plan, evidence and generated metadata before tagging. The monitored checkRelease runs check and dashboardTestSummary with those assignments, including native verification. Snapshot checkRelease needs no plan. Keep signing and Maven archive generation in release. The final dry run selects publication tasks without uploading. Retry uncertain retrieval from a clean staging directory. Never substitute an absence override or fall back to full publication on retrieval failure.

### Cost of stable preparation

At 1c9f65b6 no pair of the former four preparation commands shared a compatible configuration. Combining task names alone cannot remove a build. No saving through monitored verification was established.

- [CLI input collection](../../command-line-tools/build.gradle.kts) resolves JVM, JS and Linux classpaths at the uniform candidate. Without Linux the task is absent. With Linux the [Tools inventory](../../tools/build.gradle.kts) records `linuxX64` and the [publication reader](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PublicationPayload.kt) requires `default`. Running CLI collection with `:tools:generatePublicationFingerprints` produced 284 file rows including Linux publications, against 228 in the saved candidate.
- [Candidate capture](../../build.gradle.kts) saves aggregate, project, publication and Dashboard evidence before comparison overwrites working files. Both the saved files and CLI hashes can be read at task execution. [Preview](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PreviewPublication.kt) needs a fresh inventory configured at the previous version to distinguish payload changes from version changes. History and comparison can run alongside one another in this graph.
- [Assignment](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PlannedPublication.kt) reads the plan and comparison inventory during configuration. Tools sets individual project versions before generating metadata. Receipt and metadata verification feed record generation in that graph. Using the uniform candidate here would lose retained dependency versions in launchers.
- `checkRelease` validates that record and the assigned default metadata before tasks can replace them. It also configures Linux for verification. Moving generation into check would lose this preflight and move work into the monitored interval. Included builds already contribute to each profile. Wrapping the calls in nested Gradle runs would retain those configurations.

**Local profile, 2026-12-21.** Ran the four commands with `--profile` in a fresh macOS arm64 clone using Gradle 9.9.4, Corretto 22+36-FR, candidate 9.9.9 and the 5.18.3 listing and publication TSVs. Each cycle ended with a profiled `checkRelease --dry-run`. The first used an existing Gradle home. Three warm repeats started from the preceding cycle's outputs with the same cache enabled. Entries accumulated and daemon load varied. The first repeat overlapped another Gradle request during generation.

| Gradle profile, seconds | First total | Warm total | Warm startup | Warm configuring projects | Warm task execution |
|---|---:|---:|---:|---:|---:|
| CLI inputs | 13.60 | 2.14–2.97 | 0.55–0.96 | 1.00–1.20 | 0.38–0.86 |
| Candidate | 42.90 | 2.56–4.43 | 0.50–1.06 | 0.51–0.93 | 6.80–7.95 |
| Preview | 19.39 | 16.20–18.30 | 0.81–1.53 | 1.94–2.54 | 17.02–18.83 |
| Versions | 7.67 | 4.37–11.99 | 0.84–4.67 | 1.93–4.78 | 5.64–12.49 |
| Check dry run only | 3.99 | 3.02–4.99 | 0.59–0.85 | 0.72–1.69 | 0.29–0.32 |

Sum only the four sequential build totals. Preparation took 83.56s first, then 33.38, 25.31 and 30.39s. Phase counters overlap and task time sums parallel work. Warm `stageDistributionHistory` took 9.23–9.87s including five origin archives and status reads alongside inventory generation. The preview task took another 2.77–3.30s including CLI and Dashboard lookups. Neither isolates network latency. All commands advanced, so retained CLI integrity reads were outside this sample.

[Hosted Linux #1596](../work_completed/TOOL-200-cli-release-reuse.md#hosted-comparison) took 52s preparing and 342s checking. [#1598](#diagnosing-build-cache-reuse) took 57s and 633s. Different revisions and caches prevent attribution. Linux tests cannot run on this Mac. Any redesign would need matched Linux timings through check, including work shifted into package assembly and verification.

## Stable distribution

GitHub Actions owns release builds and publication. The [Build job](../../.github/workflows/main.yml) serializes runs by workflow and ref. Stable releases use `main`, so one job owns planning through tagging and distribution. Other refs can run concurrently. Approval checks the delivery history staged during planning. A separate writer could invalidate it before tagging.

The release owner checks **Actions → Build** for queued and active runs, including reruns. Catch-up, retries and delivery status corrections must share the stable job’s concurrency group. An empty queue alone cannot prevent another push. If work overlaps, stop recovery and inspect the affected runs, tags and origin statuses. If interrupted before tagging, start with fresh planning once the conflict is resolved.

**Recovery commands below are reference only.** Local diagnosis can use read-only previews and dry runs. Build has no recovery dispatch. If a retry or status correction is needed, bring the run and origin evidence to RoB for a serialized Actions recovery path. Never publish locally, write statuses alongside Build or rerun a release to repair delivery.

Stable release commands require the approved 40-character lowercase `GITHUB_SHA` before tagging. [Tagger](../../tools/tagger-plugin/README.md#verify-and-resume-a-github-draft) records the attempt under `build/github-release-<version>.json`, verifies GitHub digests and downloaded bytes and promotes the draft with the CLI and Dashboard notes. Preserve the attempt, exact assets and notes for recovery. CI has no automatic cross-run draft restore. On interruption inspect GitHub and the original attempt before acting. Do not recreate missing evidence or rerun the release to retry distribution.

The root `release` publishes one GitHub release. Tagger checks the uploaded asset set and SHA-256 values before publishing its draft. The release includes the version record, fingerprints, CLI download links and versions, selected CLI archives and npm tarballs, Dashboard JAR and, when Central has additions, `central.zip` from the same signed Gradle publications. Keep signing credentials and `GITHUB_SHA` available during preparation. Snapshots retain their earlier workflow.

The [commit workflow](../../.github/workflows/main.yml) asks Gradle for one stable release and distribution graph. Keep the earlier monitored Linux check and the Tagger smoke test. For a fresh stable candidate in that workspace, inspect the graph without uploading:

```sh
./gradlew releaseAndDistribute -I gradle/release.init.gradle.kts --parallel --continue --dry-run \
  -Pversion="$TAGGER_VERSION" --no-configuration-cache
```

Only the workflow runs the combined command without `--dry-run` and supplies publishing credentials. The [release init script](../../gradle/release.init.gradle.kts) strips registry and signing variables from Gradle fork tasks across the composite. The Gradle process itself still receives them.

The tag waits for verification and assembly. Each destination stages after GitHub publication. With `--continue`, an upload failure leaves other branches eligible. Actions records npm and Dashboard outcomes. Gradle records Central and Tools Portal history at each origin. The standalone `release` command publishes to GitHub. Replaying all channels with `distributeRelease` requires `stagePortal` first at the same tagged version.

### Verify published CLI downloads

Use a published stable tag after distribution. To check reuse, look for a `retained` row in `cli-versions.tsv`. Prefer a tag with both selected and retained commands. No release or retry is needed.

1. Read the notes and asset list with `gh api "repos/robertfmurdock/ze-great-tools/releases/tags/$TAG" --jq '.body, (.assets[] | [.name, .digest])'`. Compare the notes with the attached `cli-downloads.md` and each command's version and origin in the TSV. Repeat the lookup at each origin. Its TSV must select that command with the same version, origin and fingerprint. Check that only selected commands have ZIPs, sidecars and npm tarballs on the sampled tag.
2. Follow the actual notes links with `curl -fsSLO "$URL"` in an empty directory. For each JVM and Linux x64 ZIP, compare the first field of `shasum -a 256 "$ZIP"` with the bare hex in `$ZIP.sha256` and the origin asset digest after removing `sha256:`. Check the tarball against its GitHub digest too. Compare `sha512-$(openssl dgst -sha512 -binary "$TGZ" | openssl base64 -A)` with `dist.integrity` from `curl -fsSL "https://registry.npmjs.org/@continuous-excellence%2f$COMMAND/$VERSION" | jq -r .dist.integrity`. Stop before executing mismatched files.
3. Use a clean environment without release credentials, with a temporary HOME, npm prefix and cache. Install the exact npm pins from the notes. Unzip each archive separately. Run each JVM distribution's `bin/$COMMAND` with Java 21, each Linux binary on Linux amd64 and each npm launcher from the temporary prefix. Use explicit paths to avoid an existing installation.
4. Check each `--version` against its command row. Run `tagger generate-settings-file` and `digger generate-settings-file` without file flags and check the JSON defaults and versioned schema URLs. From a scratch workspace containing a known card in `agents.d/work/`, run `work-cards explain ID --section Goal` with its real ID and compare the returned text. Record the tag, origins, platforms and any gaps. Separate unavailable evidence (network, permissions, missing runtime) from a confirmed missing file, digest mismatch or failing command.

### Dashboard version policy assessment

Dashboard currently advances with every stable tag. Retaining verified unchanged versions could reduce downstream catalog updates and save up to eight Portal submissions in the nine releases examined. It would require origin verification.

**Consumer lookup.** The [release guide](../../README.md#finding-release-versions) points to `publication-versions.txt` for the plugin request and `publication-versions.tsv` for its origin. The BOM cannot set plugin versions. At [5.18.2](https://github.com/robertfmurdock/ze-great-tools/releases/tag/5.18.2) the TSV selects Dashboard 5.18.2 and retains Digger 5.18.0. The [Dashboard guide](../../tools-plugins/dashboard-test-summary/README.md#install) allows a published pin.

Local root catalogs inspected on 2026-12-21 pin Dashboard and Digger separately in Coupling (5.13.0 and 5.11.0), Testmints and jsmints (both 5.11.1 and 5.11.0). All three root builds apply the Dashboard catalog alias and schedule `versionCatalogUpdate` daily (Coupling’s `dependency-update.yml` and the other two projects’ `gradle-update.yml`). Publishing an unchanged plugin gives those jobs another version to propose. The number of resulting edits or pull requests was not measured. None of these paths derives Dashboard from a release tag. A script that did so would request a missing marker on a skip, but no such consumer was identified.

**Evidence on 2026-12-21.** From [5.13.0](https://github.com/robertfmurdock/ze-great-tools/releases/tag/5.13.0) through 5.18.2, all nine GitHub Dashboard asset digests matched the downloaded Portal implementation JARs (`f350a4aae22b829a7ce794758492ca6842eaef6f3c9ae897a019f0c6fb9730a5`). GitHub recorded successful Dashboard delivery for each. Separately, each [Portal marker](https://plugins.gradle.org/m2/com/zegreatrob/tools/dashboard-test-summary/com.zegreatrob.tools.dashboard-test-summary.gradle.plugin/5.18.2/com.zegreatrob.tools.dashboard-test-summary.gradle.plugin-5.18.2.pom) pointed to `com.zegreatrob.tools:dashboard-test-summary` at the requested version. After normalizing that version in coordinates and filenames, the marker and implementation POMs and [Gradle API and runtime variants](https://plugins.gradle.org/m2/com/zegreatrob/tools/dashboard-test-summary/5.18.2/dashboard-test-summary-5.18.2.module) matched across the sample. They target JVM 21 and declare Kotlin stdlib 2.4.21 and runtime serialization JSON 1.9.0. This comparison excludes documentation variants, publisher details and Portal listing text.

A standalone Gradle 9.9.4 build applied the plugin by ID from the default Portal at 5.11.1, 5.13.0 and 5.18.2. With a single passing JUnit XML case registered via `reports.from`, `dashboardTestSummary` reported one pass for each. This checks those pins on one Gradle setup. It cannot establish compatibility with every consumer classpath or availability at the original release time.

**Policy comparison.** Assume A is verified and B, C and D are successive tags. Each new version below becomes usable only after public resolution. Retry a failed upload from the tag that selected it, following [channel retry](#retry-one-channel).

| Event | Advance every time | Retain verified unchanged versions |
| --- | --- | --- |
| B changes unrelated code | Request B, retry from B | Request A, keep A as origin. B has no upload to retry. |
| C is unchanged again | Request C, retry from C | Request A again. Verify A directly, even if B has no JAR. |
| D changes implementation or publication metadata | Request D, retry from D | Select D with fresh archive and retry evidence at D, even for a dependency-only change. |
| A delivery failed or is uncertain before B | A remains unconfirmed. B can publish independently. Repair A from A. | Block reuse of A. Inspect public files and pending reviews at A. Reconcile or repair A before retention, or select B independently with its own evidence. |

**If retention is adopted.** The existing record can express `retained` with version and origin A. Compare the candidate against A's verified archive, marker mapping, implementation metadata, dependencies, variant attributes and intended plugin declaration (including listing changes). Equal JARs alone can hide a new runtime requirement or a different marker target. Preserve or capture missing comparison inputs before allowing a skip. Require coherent origin records, matching digests, confirmed delivery and public resolution. Treat missing or conflicting evidence as a blocker to reuse. The eight avoided submissions are an upper bound because historical comparison inputs and contemporaneous availability were not all verified.

Change version assignment, GitHub asset selection, staging, publisher selection and workflow reporting together. A retained tag could omit the JAR and report reuse without claiming a new upload. Today staging expects a candidate-named JAR, the publisher compares it with the tagged build, and Actions treats missing Dashboard output as failure. Changing the TSV alone would still schedule publication. Keep the origin JAR and exact-tag retry path for selected versions. Tools catch-up excludes Dashboard. Update the plugin release guidance and consumer lookup examples if the policy changes.

### Deferred Tools delivery

For rehearsals, exclude live credentials and block registry writes independently of Gradle. [TOOL-186](../failure-log.md#tool-186) published real plugins under `--offline`.

Before 2027-01-01 UTC, new Central and Tools Portal payloads get a pending GitHub status described as `Deferred by Tools quota pause`. The GitHub record identifies the chosen versions and original files. Consult the registries before using them. An ordinary pending status indicates a possible attempt. Missing, failed and interrupted attempts require investigation.

The first eligible stable `releaseAndDistribute` follows the published record across origin tags. A snapshot leaves delivery deferred. To inspect outstanding items from the existing release tag, use authenticated GitHub access.

```sh
VERSION=X.Y.Z
./gradlew :tools:previewCatchUp --release="$VERSION"
```

For [Actions recovery only](#stable-distribution), use the existing release tag and its version with Build’s signing, Sonatype and Portal credentials. Stop if staging fails.

```sh
./gradlew stagePortal -Pversion="$VERSION" --no-configuration-cache
./gradlew catchUpTools -I gradle/release.init.gradle.kts --parallel --continue --no-configuration-cache \
  -Pversion="$VERSION" -Pgradle.publish.key="$GRADLE_PUBLISH_KEY" -Pgradle.publish.secret="$GRADLE_PUBLISH_SECRET"
```

`catchUpTools` leaves npm and Dashboard alone. Gradle rechecks the staged Portal inputs against GitHub and uses a detached worktree and a separate Gradle invocation per outstanding older plugin origin. This lets the tagged build configure its own recorded project versions. Central uses the archived signatures and bytes. A subset gets individual statuses under `distribution/X.Y.Z/Central/group:artifact` or `distribution/X.Y.Z/Portal/plugin.id`. Never confirm an entire origin from partial delivery.

### Retry one channel

Inspect the failed step and registry first. Never create another tag to repair delivery. For [Actions recovery only](#stable-distribution), use authenticated `gh` and the exact tag except for a standalone npm retry, which stages the specified version from GitHub. Add `-Pversion=X.Y.Z --no-configuration-cache` to each command. For Tools Portal and Dashboard, run the stage command first and stop on failure. Central and npm automatically stage fresh inputs.

| Destination | Stage | Deliver | Retry considerations |
| --- | --- | --- | --- |
| Central | Automatic (`stageCentral`) | `:tools:distributeCentral` | Requires Sonatype credentials and GitHub status write access. See below. |
| Tools Portal | `stagePortal` | `:tools:distributePortal` | Use signing and Portal credentials. Verify published markers and pending reviews. Confirmed plugins are skipped. Inspect each uncertain plugin before updating its status. |
| Dashboard | `stageDashboard` | `:tools-plugins:release` | Use Portal credentials. Check pending review before retrying. |
| npm | Automatic (`stageNpm`) | `distributeNpm` | Use the authorized provenance environment. Only selected commands are staged from `cli-versions.tsv`. Legacy releases stage all three. Recovery checks exact tarball integrity without uploading. For each missing target independently confirmed safe to retry, append `--clear-npm-retry=@continuous-excellence/digger@X.Y.Z` with its actual package and version. Missing clearance, uncertain state, a conflict or a newer latest blocks the batch. |

Portal publishing runs the Gradle publisher on the tagged checkout and checks the implementation JAR against the archived binary. Central and npm use the downloaded bytes directly. Verify the workflow step and [commit statuses](https://docs.github.com/en/rest/commits/statuses) under `distribution/X.Y.Z/<destination>`. Success reports delivery within that status context. Confirm public availability separately. For an interrupted Portal attempt, inspect the exact version and pending reviews before any status change. With authorization, record a confirmed publication on the origin SHA and rerun the channel.

```sh
gh api "repos/robertfmurdock/ze-great-tools/statuses/$ORIGIN_SHA" -f context="distribution/$ORIGIN/Portal/$PLUGIN_ID" -f state=success --silent
```

If the version is confirmed absent, no review or upload is pending and retry is authorized, clear only the affected plugin and rerun the Portal channel. The next attempt replaces this clearance with pending before uploading.

```sh
gh api "repos/robertfmurdock/ze-great-tools/statuses/$ORIGIN_SHA" -f context="distribution/$ORIGIN/Portal/$PLUGIN_ID" -f state=pending -f description="Tools Portal retry cleared" --silent
```

## Maven incident recovery

Follow [stable distribution](#stable-distribution) for all writes. If Central succeeded and Portal rejected a plugin, leave Central success intact. [Fingerprint](../../tools/fingerprint-plugin/README.md#retry-delivery-from-a-published-release) skips successful origins and plugins on ordinary replay. After the clearance above, stage Portal and rerun its channel. Only cleared or deferred plugins are eligible. An unresolved attempt blocks replay for that selection.

A fresh Central delivery records pending before opening Nexus staging, then success after close and release. An interrupted run stays pending. A successful replay skips uploads. An all-retained release can deliver earlier deferred versions. GitHub archival and previews do not publish files to Central. An actual retry can consume [Central publishing quota](https://central.sonatype.org/publish/maven-central-publishing-limits/).

1. Select the actual published Tools BOM version from the record. Run `./gradlew :tools:previewMavenRecovery --bom=X.Y.Z`. It follows POM and Gradle references to the original release for each version. Check missing assets, access and release history. Never substitute a rebuild.
2. PRESENT means matching payloads and signatures. MISSING requires absence of expected files and the version directory. CONFLICT means differing bytes. UNCERTAIN includes partial results and retrieval errors. Resolve blockers first. Check [OSSRH staging repositories](https://central.sonatype.org/publish/publish-portal-ossrh-staging-api/) and [Portal deployment state](https://central.sonatype.org/publish/publish-portal-api/). Wait for propagation and exclude concurrent publishers. Public 404s cannot rule out pending work.
3. Only after incident authorization and staging clearance, with `SONATYPE_USERNAME` and `SONATYPE_PASSWORD`, choose the affected scope. For just a published BOM graph run `./gradlew :tools:previewMavenRecovery --bom=X.Y.Z --staging-clear :tools:retryMaven --no-configuration-cache`. This does not certify other coordinates. To reconcile a whole deployment including an absent BOM, check out that tag and run `./gradlew :tools:prepareCentralDistribution --staging-clear :tools:distributeCentral -Pversion=X.Y.Z --no-configuration-cache`. This checks all required coordinates across origins and records success after reconciliation. Do not exclude tasks. Append `--dry-run` to inspect either graph without sending files.
4. On interruption inspect staging before another attempt. After propagation repeat preview and resolve affected dependencies from a fresh consumer using the original BOM. Escalate persistent discrepancies to Sonatype.
