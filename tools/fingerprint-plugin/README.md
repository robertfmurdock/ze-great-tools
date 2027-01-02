# Compare production inputs by Gradle project

Apply `com.zegreatrob.tools.fingerprint` at the build root and in each participating included build.
With Isolated Projects, apply it in each selected subproject too. Give builds stable names in settings.

Run the first command on the release revision. Save `build/project-fingerprints.tsv` outside the checkout
as `/tmp/release.tsv` before running the second command on the revision you want to compare.
Use the same release version and target selection for both runs.

```sh
./gradlew aggregateFingerprints -Pversion=5.11.1
./gradlew -q compareProjectFingerprints --baseline=/tmp/release.tsv -Pversion=5.11.1
```

In this repository, use the release asset `project-fingerprints.tsv` and omit `-PnativeCli` to match
publication. If you switch targets, use the same label for the aggregate and the Maven inventory.
Both tasks use `default` unless you set a label.

```kotlin
tasks.aggregateFingerprints { targetSelection.set("jvm") }
tasks.generatePublicationFingerprints { targetSelection.set("jvm") }
```

Each line names a build and a full Gradle project path. Included builds use their Gradle build path.
The root project is `:`. Inputs added directly to the fingerprint task appear under `@build`.
Added and removed projects reflect participation in the fingerprint. For retained projects,
`directly-changed` identifies changed production sources, resources or outgoing artifacts.
`dependency-affected` identifies changed non-test compile inputs. Both can apply. A classpath
filename alone cannot identify the project that produced it. An unchanged result covers only
the tracked inputs. A published POM, runtime dependency or plugin marker can still change.

The UTF-8 manifest starts with a tab-separated format identifier, project version and target label.
Sorted rows contain build, path and kind. A `project` row records participation even without files.
Other rows append the relative source path or binary filename and its SHA-256 digest. Fields escape
percent, tab, carriage return and newline as `%25`, `%09`, `%0D` and `%0A`.

Missing or incompatible baselines leave comparison unavailable. An older included build without
project data produces an `incomplete` manifest. The separate `compareAggregateFingerprints` task
continues to determine the repository-wide Tagger decision.

## Compare a release

Resolve the previous version before configuring Gradle. For a confirmed first publication, use a
separately authorized first-release path. Stop if history is missing or uncertain.

### Gate a release in GitHub Actions

Use a trusted previous release tag as the build version. Keep the same targets and producer set.
Run this step with authenticated `gh` in the checkout. A nonzero exit stops the step even if Gradle
already wrote an output. Start each comparison with a fresh file.

```yaml
- name: Compare release and calculate version
  run: |
    result=$(mktemp)
    GITHUB_OUTPUT="$result" ./gradlew -q -Pversion="${PREVIOUS_VERSION:?}" -PfingerprintReleaseDecision=true \
      :compareRelease --github --reports=all
    decision=$(awk '!/^[A-Za-z_][A-Za-z0-9_-]*=/ { exit 1 } /^decision=/ { print }' "$result")
    case "$decision" in
      decision=unchanged) snapshot=true ;;
      decision=changed) snapshot=false ;;
      *) exit 1 ;;
    esac
    ./gradlew calculateVersion -PexportToGithub=true -PtaggerForceSnapshot="$snapshot"
```

Gradle integrations can append other outputs such as `build-scan-url`. The example accepts
single-line key-value outputs and requires exactly one decision. Keep the step's default
exit-on-error behavior so a failed comparison or malformed output stops version selection.

The build property enables replay in every participating build. Upgrade them together.
Fingerprint verifies the aggregate digest, aggregate log, project and publication manifests
against the published release’s asset digests. A requested extra asset must also verify on a
change. Keep all four files with each release. Use a fresh staging directory for each attempt.

With matching producer labels, Fingerprint compares the complete aggregate. For builds that
used automatic plugin versions throughout, it can also replay the same inputs under a uniform
`6.0.0`, `6.1.0` or `6.1.1` baseline. The original source bytes and Maven contribution count.
Legacy manifests cannot identify manual overrides. Keep custom labels unchanged across all
producers and set them before reading `pluginVersion`. An unknown transition, missing evidence
or a failed producer stops comparison. Restore the original evidence, targets and producer
versions before retrying. Never infer a change from a missing result.

### Diagnose a comparison

Use the same version, plugin and targets that produced the baseline. Run one of these commands
from the checkout.

```sh
./gradlew -q -Pversion=1.2.3 compareRelease --directory=/absolute/saved --reports=log
./gradlew -q --continue -Pversion=1.2.3 compareRelease --github --reports=all --export-match
```

For local use, save `aggregate-fingerprint.txt` and `aggregate-fingerprint-manifest.log` from a successful
`aggregateFingerprints` run in a trusted directory outside build outputs. For all reports, include
`project-fingerprints.tsv` and the selected producer's `publication-fingerprints.tsv`. The reader leaves
saved files alone. Keep producers enabled and never exclude their tasks.

GitHub mode uses authenticated `gh` on PATH in the checkout. The project version is the exact release tag.
Use a tag beginning with a letter or digit and containing only ASCII letters, digits, dots, underscores,
plus signs or hyphens. Each requested file gets up to two attempts. Only successful downloads move into
place. Pass `--directory` with an existing empty directory to retain completed files for later steps
such as publication planning. Use a fresh directory on every run. Otherwise the task creates a unique
directory in system temporary storage.

To stage an additional release record for planning, add `--stage-asset=publication-versions.tsv`
to a GitHub comparison with `--directory`. Supply a single filename beginning with a letter or
digit and containing only ASCII letters, digits, dots, underscores or hyphens. A match skips
the extra request. On a difference or unavailable comparison, the task tries each requested
file at most twice, even if a report also uses it. A missing download leaves the comparison
outcome intact. Verify the record against the release listing before relying on it.

The task prints `Release fingerprint match`, `difference` or `unavailable`. All three are successful
comparison outcomes. Only equal, complete lowercase SHA-256 digests match. A missing or malformed digest
is unavailable. On either non-match, the default `log` report prints removed and added entries, ignoring
order. With `all`, project and Maven summaries follow independently. Missing or incompatible reports
leave the digest decision intact. Reports do not change digest inputs. Equality covers only selected
inputs. [Include Maven files](#include-maven-files-in-the-aggregate-digest) to detect POM changes and
[audit coverage](#audit-maven-publication-coverage) separately.

Use `--continue` to collect diagnostics after a producer fails. Gradle still fails and the comparison
ignores stale current files. Configuration or graph errors can prevent any retrieval. Invalid options,
invalid staging and export errors can also fail the build.

For compatibility, `--export-match` still appends `FINGERPRINT_MATCHES_PREVIOUS=true` to
`GITHUB_ENV` only on a raw digest match. A missing match can mean a changed input, an upgrade
or a failed comparison. Use the decision above for release automation. No Tagger or Maven
plugin is required for log comparison.

### Work through a Java release

Start with a Gradle wrapper, `rootProject.name = "sample"` in `settings.gradle.kts` and a file
`src/main/resources/value` containing `one` and a newline. In `build.gradle.kts`, use your
Fingerprint plugin version in place of the placeholder. Keep the default targets throughout.

```kotlin
plugins {
    java
    `maven-publish`
    id("com.zegreatrob.tools.fingerprint") version "<your-version>"
}
group = "example"
publishing {
    publications.create<MavenPublication>("main") {
        from(components["java"])
        pom.description.set("one")
    }
    repositories.maven {
        name = "trial"
        url = uri(layout.buildDirectory.dir("repo"))
    }
}

tasks.aggregateFingerprints {
    publicationManifest.set(tasks.generatePublicationFingerprints.flatMap { it.manifest })
}
```

#### Verify what you will publish

The provider above includes the POM in the digest. Check the inventory against the intended
publication tasks before relying on equality. Run these commands locally in order, stopping
on failure. The second command only inspects the graph.

```sh
./gradlew preparePublicationAudit -Pversion=1.2.3
./gradlew publish -Pversion=1.2.3 --dry-run --no-configuration-cache \
    -I build/publication-audit.gradle -PfingerprintRepository=trial
```

Expect `Verified` for one publication and three files (JAR, POM and module metadata).
Repeat the [coverage audit](#audit-maven-publication-coverage) when selection, targets,
publications or publishing routes change. If both runs omit a new publication, equality can
hide its changes. When you add Maven inputs or change the fingerprint scope, establish a
new baseline from a stable release with that scope before using the override.

#### Save the first stable candidate

Resolve the previous tag from trusted release history. For example, run Tagger's
`./gradlew -q previousVersion` with full history and verify the repository and tag.
If it returns no version, confirm first release with a successful empty tag listing.
For either a first release or uncertain history, skip comparison and pass
`-PtaggerForceSnapshot=false` to normal version calculation.

Suppose that calculation selects `1.2.3`. Run the following in one local shell.
This temporary directory stands in for the four files you would retain through publication.
Stop if generation or copying fails.

```sh
save_candidate() {
    ./gradlew -q -Pversion="$1" aggregateFingerprints &&
        saved=$(mktemp -d) &&
        cp build/aggregate-fingerprint.txt build/aggregate-fingerprint-manifest.log \
            build/project-fingerprints.tsv build/publication-fingerprints.tsv "$saved/"
}
save_candidate 1.2.3
```

#### Decide whether to force a snapshot

Assume you released that candidate unchanged. Compare the current checkout at the **previous**
version, `1.2.3`. Use this helper only for a trusted stable baseline with matching scope,
plugin version and verified coverage. It prints the input to Tagger without running it.
Each call starts with a fresh export file so a previous match cannot carry over.

```sh
compare_saved() {
    force=false
    result=$(mktemp) || return 1
    if GITHUB_ENV="$result" ./gradlew -q --continue -Pversion="$1" compareRelease \
        --directory="$2" --reports=all --export-match &&
        grep -Fxq 'FINGERPRINT_MATCHES_PREVIOUS=true' "$result"
    then
        force=true
    fi
    echo "-PtaggerForceSnapshot=$force"
}
compare_saved 1.2.3 "$saved"
```

Expect `match` and `-PtaggerForceSnapshot=true`. A forced snapshot leaves the stable baseline
at `1.2.3`. Now change only `pom.description.set("one")` to `pom.description.set("two")`.
Compare again, then try a copy missing its digest.

```sh
compare_saved 1.2.3 "$saved"
partial=$(mktemp -d)
cp "$saved"/*.tsv "$saved"/*.log "$partial/"
compare_saved 1.2.3 "$partial"
```

The first call reports `difference` and `changed pom` with unchanged log and project.
The second reports `unavailable` and can still identify the POM. Both Gradle runs succeed
and both print `-PtaggerForceSnapshot=false`. False lets normal policy choose stable or snapshot.

This local diagnostic example cannot safely authorize a release. For CI use the GitHub Actions
gate above, then use Tagger’s `TAGGER_VERSION` for candidate generation.

#### Carry the candidate into the next release

Suppose the POM change yields stable `1.2.4`. Regenerate at that version. Keep the saved
directory intact even if later builds overwrite `build/`. Locally, simulate successful
delivery by reading those exact bytes back as the next baseline. Expect a match.

```sh
save_candidate 1.2.4 && compare_saved 1.2.4 "$saved"
```

Your release workflow owns delivery. With required draft attachments, validate the four
names and bytes and finish uploading them before publishing the draft. A failed check or
upload blocks publication. With a separate best-effort upload after publication, the release
stands even if the upload fails. Pass all four paths explicitly so a wildcard cannot silently
omit a missing file.

Retry with the preserved files for the candidate actually released. After a partial replacement,
skip the override until you can verify the digest against that candidate. An earlier attempt's
digest can match the wrong checkout even alongside three fresh reports because a match skips
reports. Conversely, the correct digest can detect a POM change while a stale inventory makes
the POM look unchanged. Verify the reports' origin before using them to explain a difference.

### Verify a composite Java release

Try the [Tools 6 Maven default](#include-maven-files-in-the-aggregate-digest) on 5.x.
Only the included build publishes. Run everything from the composite root in a disposable checkout.

#### Configure the two builds

Start fresh with the [Java example](#work-through-a-java-release). Move its `src` directory
and `build.gradle.kts` into `lib/`. Keep the plugin in `lib`, but move the
`tasks.aggregateFingerprints` block to the root as shown below. Set
`rootProject.name = "lib"` in `lib/settings.gradle.kts` and add `includeBuild("lib")`
to the existing root settings. Use this entire root `build.gradle.kts`.

```kotlin
plugins { id("com.zegreatrob.tools.fingerprint") version "5.20.0" }
fingerprintConfig { includedBuilds.set(setOf("lib")) }
tasks.aggregateFingerprints {
    publicationManifest.set(tasks.generatePublicationFingerprints.flatMap { it.manifest })
}
```

Pin the same plugin version in `lib/build.gradle.kts`. Each build resolves plugins separately.
For a local replay with the release JAR, put the following temporary block first in **both**
settings files. Point it at a directory containing `fingerprint-plugin-5.20.0.jar`.
Skip this block when your plugin repository resolves the requested version.

```kotlin
pluginManagement {
    repositories { flatDir { dirs("/absolute/path/to/jars") } }
    resolutionStrategy.eachPlugin {
        if (requested.id.id == "com.zegreatrob.tools.fingerprint") {
            useModule("com.zegreatrob.tools:fingerprint-plugin:5.20.0")
        }
    }
}
```

Gradle makes `lib` available through settings. Fingerprint selects it for production and Maven
through `includedBuilds`. Within each build, keep the production selection if the same
subprojects publish. Otherwise [override publicationProjects](#inventory-maven-publication-files)
in that build and filter `publicationNames` in the publishing project. Keep the default targets
here. For different targets, configure the actual builds first, then set matching
`targetSelection` labels on the aggregate and inventory tasks across builds.

#### Check the digest and the publish graph

Define [save_candidate](#save-the-first-stable-candidate) in this shell. Save a simulated
release and compare at its version without exporting a snapshot decision. Stop on any
failed save so you never compare against an earlier directory.

```sh
save_candidate 1.2.3
./gradlew -q -Pversion=1.2.3 compareRelease --directory="$saved" --reports=all
```

Expect a match. Change only the `main` POM description in `lib` from `one` to `two`.
Repeat just the comparison. Expect a difference with `example:lib:1.2.3 changed | changed pom`.
The log and both projects (`sample` and `:lib`) stay unchanged. The root provider brings
the generated Maven files into the digest even though the root has no Maven publication.

Independently check the entry point you intend to release. Run the dry run only after
preparation succeeds. Expect one publication and three files.

```sh
./gradlew :preparePublicationAudit -Pversion=1.2.3
./gradlew :lib:publish -Pversion=1.2.3 --dry-run --no-configuration-cache \
    -I build/publication-audit.gradle -PfingerprintRepository=trial
```

To see what equality can miss, append this to `lib/build.gradle.kts`. It enables a second
publication while keeping only `main` in the inventory.

```kotlin
publishing.publications.create<MavenPublication>("extra") {
    artifactId = "lib-extra"
    pom.description.set("first")
}
fingerprintConfig { publicationNames.set(setOf("main")) }
```

Run `save_candidate 1.2.3` again to create a deliberately incomplete baseline. Change
`first` to `second` and repeat only the comparison. It matches because both inventories
omit `extra`. Repeat both audit commands. The dry run should fail with
`Missing :lib : extra example:lib-extra:1.2.3 pom`.

Remove just the `publicationNames` filter and repeat both audit commands. Expect two
publications and four files. [Re-audit](#audit-maven-publication-coverage) whenever selection
or the intended graph changes. Preparation reads the standard root inventory directly.
With a custom provider, verify that the aggregate consumes those same freshly audited bytes
before relying on the result.

Discard the incomplete baseline. Keep the snapshot override off until a trusted stable
release covers the corrected scope. If normal calculation selects `1.2.4`, regenerate
and check the [candidate files](#carry-the-candidate-into-the-next-release).

```sh
save_candidate 1.2.4 && head -n 1 "$saved/project-fingerprints.tsv" "$saved/publication-fingerprints.tsv"
```

Both headers should show `1.2.4` and `default`. The publication header also ends in `complete`.

## Investigate a KLIB checkout path warning

During project or Maven fingerprint generation, a warning names the build, project, archive and
IR member when a Kotlin source path includes the current Gradle build root. Moving the checkout
can change the archive bytes and its digest. Investigate `-Xklib-relative-path-base` on the
producing compilation. If you adopt it, check that source maps still resolve to the intended files.

Fingerprint checks each selected producer `.klib` once per build. It looks for absolute,
slash-separated `.kt` or `.kts` paths in compact `default/ir/strings.knt` tables up to 1 MiB
in archives up to 64 MiB. It skips dependencies, unreadable or unfamiliar layouts and offline
reports. Gradle skips the inspection when the generating task is up to date or restored from cache.
Silence cannot establish reproducibility. The warning leaves reports and comparison results unchanged.

### When a cached match disappears on a fresh runner

If `planSelectivePublication` advances many versions after a checkout moves, start with the reason
column in `build/selective/plan.tsv`. Separate publications with changed files from dependents that
advance because they reference those publications. A saved digest alone cannot identify the files,
their producer or the checkout where they were compiled.

1. Check the task outcomes for both compilation and fingerprint generation. A compiler task marked
   `FROM-CACHE` can restore a KLIB containing a different checkout's path. Even a fresh inspection
   may miss that path because it searches for the current build root. A cached or up-to-date
   generation task skips the inspection altogether.
2. In two fresh checkout directories, use the same revision, uniform comparison version, toolchain,
   targets and other inputs. Run `./gradlew generatePublicationFingerprints --no-build-cache -Pversion=1.2.3`
   in each publishing build, substituting your comparison version. Start without previous project
   outputs and confirm the producer tasks ran. Save both inventories and the corresponding archives.
3. [Compare the saved inventories](#compare-saved-maven-publications) offline. For changed KLIBs,
   compare the IR string tables for checkout paths and check the corresponding module checksums.
   Repeat at the original path if you need to rule out variation between builds in the same location.
   These checks require no staging or publication.

In a [TestMints comparison](../../agents.d/selective-publication-ideas.md#fresh-runners-and-checkout-paths),
the second checkout restored outputs from the first and retained all 107 publications without a
warning. With fresh compilation, 80 publications changed directly and 25 more advanced through
references. The [producer fix](../../agents.d/work_completed/TOOL-262-portable-klib-output.md)
used relative source paths and provided a debugger command for published dependencies. Check source
lookup on each affected target before adopting a similar change.

## Treat warnings as errors

To fail on any Fingerprint warning instead of only logging it, set this in the root `build.gradle.kts`.

```kotlin
fingerprintConfig {
    warningsAsErrors.set(true)
}
```

Any warning then fails the task that reports it, after the task logs its warnings. The setting is
off by default and leaves reports and digests unchanged. A subproject that applies the plugin
follows the root unless it sets its own value. With Isolated Projects, set it in each of those
subprojects. A task that is up to date or restored from cache doesn't repeat
its warnings. Changing the setting reruns the tasks it covers.

## Include Maven files in the aggregate digest

Fingerprint 6 includes the selected Maven inventory by default. On 5.x the aggregate covers
production inputs only unless you configure `publicationManifest`. Choose the coverage you
want in the root `build.gradle.kts`.

**Include Maven files.** Use the standard producer even if only an included build publishes.
Select builds with `fingerprintConfig.includedBuilds`. The production report includes them even
if another plugin has already realized `aggregateFingerprints`. Keep your
[publication selection](#inventory-maven-publication-files) in place. Gradle follows the provider
to generate the inventory when you request the aggregate. A selected POM change
then changes the digest even when the project report stays unchanged.

```kotlin
tasks.aggregateFingerprints {
    publicationManifest.set(tasks.generatePublicationFingerprints.flatMap { it.manifest })
}
```

Use the same build version and target label for both tasks. A label describes the targets
you configured. The digest covers Maven coordinates, file extensions, classifiers, sizes
and content hashes. Row order and owner names have no effect. Even an empty inventory
contributes its version and target, so opting in changes the production-only digest.

**Pin production-only behavior.** Remove any explicit assignment and keep this block across
upgrades. The aggregate will skip Maven generation. An independent request such as
`preparePublicationAudit` still runs the generator.

```kotlin
tasks.aggregateFingerprints {
    publicationManifest.unsetConvention()
}
```

**Keep a custom inventory.** Clearing a convention leaves an explicit value in place.
Keep your existing `set` and producer dependencies. For example, this repository tracks
three included builds for production and uses only the Tools Maven inventory. Check that
the file you audit is byte-for-byte the fresh file the aggregate consumes. A missing input
fails aggregation, but a stale copy can hide a POM change.

Follow the [Java release example](#work-through-a-java-release) to compare at the previous
version, [audit the intended publish graph](#audit-maven-publication-coverage) independently
and regenerate at the candidate version. An enabled publication missing from both inventories
can escape comparison. Keep `-PtaggerForceSnapshot=false` even on a match if coverage is
unverified or the stable baseline is untrusted or incompatible. After changing scope or
plugin version, use ordinary version calculation until you have a trusted stable baseline
with the same inputs and verified coverage.

### Cover a BOM outside the production list

Suppose the root selects the included build `libraries` through `includedBuilds` and uses
the standard Maven provider above. In `libraries/build.gradle.kts`, production tracks only
`api`. On 5.x the Maven inventory inherits that list. A change to a constraint in the
`bom` platform can then produce a match, even with Maven inclusion enabled.

[Audit the release tasks](#audit-maven-publication-coverage) from the composite root.
For example, if you ship only `api` and `bom` to the repository named `trial`, run

```shell
./gradlew :preparePublicationAudit -Pversion=1.2.3
./gradlew :libraries:api:publish :libraries:bom:publish -Pversion=1.2.3 --dry-run \
    --no-configuration-cache -I build/publication-audit.gradle -PfingerprintRepository=trial
```

If the audit reports a missing BOM POM and module, keep the production list and add
one setting in `libraries/build.gradle.kts`. When every Maven publisher ships, use

```kotlin
fingerprintConfig {
    includedProjects.set(setOf("api"))
    publicationProjects.set(emptySet())
}
```

This includes future publishers automatically. A nonpublishing project adds no files.
If another project publishes internally and stays out of this release, replace the
`publicationProjects` line with `publicationProjects.set(setOf("api", "bom"))`.

Fingerprint 6 selects all subprojects in each selected build by
default. To keep Maven selection tied to production across the upgrade, set
`publicationProjects.set(includedProjects)` now. Explicit project lists still apply.
If only some publications ship from a selected project, also
[filter publication names](#inventory-maven-publication-files) in that project.
Disabling a publish task alone leaves its files in the inventory.

Repeat both audit commands. Expect verified coverage and both `pom` and `module` rows for
`bom` in `build/publication-fingerprints.tsv`. Use the [Java example](#work-through-a-java-release)
to save a fresh local baseline and compare unchanged at the same version. Expect a match.
Change only a BOM constraint and compare again. Expect a different digest, changed module
and POM, unchanged projects and `-PtaggerForceSnapshot=false`. Keep the override off for
real releases until the new scope has a trusted stable baseline.

## Archive fingerprints

With Fingerprint applied at the root, run `./gradlew archiveFingerprints` to create
`build/distributions/fingerprints.zip`. Gradle runs the producers of the selected files.

```kotlin
val evidence = files(
    tasks.aggregateFingerprints,
    tasks.generatePublicationFingerprints.flatMap { it.manifest },
)

tasks.register<Zip>("archiveFingerprints") {
    group = "build"
    description = "Archives project and publication fingerprints"
    from(evidence)
    destinationDirectory.set(layout.buildDirectory.dir("distributions"))
    archiveFileName.set("fingerprints.zip")
}
```

Omit the publication line for an aggregate-only archive. To select individual aggregate files,
replace `tasks.aggregateFingerprints` with one or more of these providers.

```kotlin
tasks.aggregateFingerprints.flatMap { it.outputFile }         // Digest
tasks.aggregateFingerprints.flatMap { it.outputManifestFile } // Diagnostic log
tasks.aggregateFingerprints.flatMap { it.projectManifest }    // Project manifest
```

The providers follow changes to output locations. To archive only an included build's publication
inventory alongside the aggregate files, import `com.zegreatrob.tools.includedPublicationManifest`
at the top of the script and replace the publication line with `includedPublicationManifest("tools")`.
Use the name from settings. This helper runs the included build's `generatePublicationFingerprints`
task and expects its default location, `build/publication-fingerprints.tsv`.

## Inventory Maven publication files

Run `./gradlew generatePublicationFingerprints -Pversion=5.11.1` to generate publication files and
write `build/publication-fingerprints.tsv`. The task needs no baseline, destination or publishing
credentials. It runs artifact and descriptor producers without uploading files.

The root participates automatically. Fingerprint 6 selects all subprojects independently of
`fingerprintConfig.includedProjects`. Set `publicationProjects` by name to narrow Maven coverage. An empty set selects
all subprojects, even when you track fewer production inputs.

```kotlin
fingerprintConfig {
    includedProjects.set(setOf("api"))
    publicationProjects.set(emptySet())
}
```

To inventory only the `bom` publication, apply the Fingerprint plugin in the publishing project's
`build.gradle.kts` and configure it there.

```kotlin
fingerprintConfig {
    publicationNames.set(setOf("bom"))
}
```

Use Maven publication names from `publishing.publications`. An empty or omitted set includes all
Maven publications in that project. An unknown name fails indexing with the project path and name.
Other projects keep their own selections. Fingerprint schedules producers for the selected files.
It does not check repository settings, publish task enablement, credentials or upload results.

With Isolated Projects, apply the plugin in every subproject selected by `includedProjects` or `publicationProjects`.
Use `fingerprintConfig.includedBuilds` to opt in named builds. Each included build selects its own
projects, must write its manifest at the default path and must
use the same root version and target label. Set
`tasks.generatePublicationFingerprints { targetSelection.set("jvm") }` to describe a custom target
selection in each build. This label defaults to `default` and does not change which targets Gradle builds.

The first line of the UTF-8 TSV contains `publication-fingerprints-v1`, the root project version,
the target label and `complete`. A header alone means no Maven publications were selected.
Each remaining line describes one file. Rows sort by the entire encoded line. Read the fields in this order.

1. Build name (build path for included builds), project path and publication name
2. Maven group ID, artifact ID and publication version
3. Extension and classifier (empty for an unclassified file)
4. Byte count and lowercase SHA-256 of the generated bytes

Fields use the same percent escapes as the project report. The task includes Maven publication
artifacts, the generated POM (`pom`) and Gradle module metadata (`module`) when advertised by the POM.
A plugin marker may have only a POM. Signing outputs, repository checksums and indexes fall outside
this inventory. The task fails on missing expected files, duplicate file roles or incompatible
included manifests. Only use the report from a successful run. A failed build can leave an older
report on disk.

## Audit Maven publication coverage

Run the audit when you need to know whether Fingerprint covers exactly the Maven files you
intend to release. Start when you first use Maven fingerprints to make release decisions.
Run it again in these situations.

- You add or remove projects, publications, targets or artifact classifiers.
- You change which builds, projects or publications Fingerprint selects.
- You change which publish tasks are enabled, the release entry points or the destination repository.
- You suspect that a matching fingerprint hid a change to a file you publish.

For routine source or dependency changes that leave the set of published files unchanged,
use the usual fingerprint comparison.

Run both commands from the composite root at the same revision, version and target selection.
Use your release entry points and the exact Gradle Maven repository name. For example, to check
two included builds against a repository named `sonatype`, run

```shell
./gradlew :preparePublicationAudit -Pversion=1.2.3
./gradlew :libraries:publish :plugins:publish -Pversion=1.2.3 --dry-run --no-configuration-cache \
    -I build/publication-audit.gradle -PfingerprintRepository=sonatype
```

The first command generates the selected inventory and writes an init script. Only continue if
it succeeds. The script requires a dry run. It inspects the scheduled `PublishToMavenRepository`
tasks in each build, including projects outside the inventory. It reads task enablement, POM
and module producer dependencies and attached artifacts. Dry-run `SKIPPED` labels carry no
information about enablement.

Look for `Verified` with the publication and file counts in a successful build. Missing and extra
lines identify the build, project, publication, Maven coordinates, extension and optional classifier.
For a missing project, check `includedBuilds` and `publicationProjects`. If a disabled publication
shares a platform's coordinates, select just `bom` using `publicationNames` as shown above.
For a missing classifier, check its attachment and the target settings in both runs.
Repeat both commands after a correction. Differences and ambiguous owners fail the audit.

An empty destination graph can mean a paused release or the wrong entry point. Coverage is
unavailable in that case. Audit explicit entry points to inspect the intended graph separately.
The result covers the configured graph only. It cannot predict execution-time conditions such
as `onlyIf`, late mutations, signing, uploads, repository sidecars or Plugin Portal delivery.
Use the same build inputs for both commands and regenerate the inventory each time. Matching
file identities do not establish freshness or matching bytes.

## Compare saved Maven publications

If your plugin adds dependencies to another build, see
[how to expose those dependencies in publication metadata](../../docs/fingerprint-plugin-bom.md).

To compare a saved manifest with the current build, run this in the publishing build with the
baseline's version and target selection. Keep the baseline outside the generated output path.

```shell
./gradlew -q comparePublicationFingerprints --baseline=old.tsv -Pversion=5.11.1
```

Omitting the candidate now runs `generatePublicationFingerprints` by default. This can build
artifacts locally. Fingerprint does not publish artifacts or download manifests.

To compare two saved files offline, apply Fingerprint in a reader build and supply the candidate
with `--candidate` or `tasks.comparePublicationFingerprints { candidate.set(file("new.tsv")) }`.
Either setting replaces the default and skips generation. A missing explicit file produces an
`unavailable` report. The reader needs no publishing configuration or original projects.

```shell
./gradlew -q comparePublicationFingerprints --baseline=old.tsv --candidate=new.tsv --offline
```

Use the same build version and target label for both inventories. Fingerprint matches group and
artifact IDs across builds, even if the owning project or publication name changed. Each pair must
have the same publication version. A version change can affect archive contents as well as descriptors.

The console lists coordinates and the roles that differ. For example, `org.example:plugin:1 changed |
changed pom` means only the POM differed. A role consists of an extension and optional classifier,
such as `jar:sources`. A change in byte count or SHA-256 counts as a file change. The report describes
observed differences. It makes no release or dependency propagation decisions.

Read `build/publication-comparison.tsv` as UTF-8 with the same escapes as the inputs. Check the tab-separated
header before reading any results.

- `publication-comparison-v1` and `complete` indicate a successful comparison. Two complete empty
  inventories produce just this header and print `No publications`.
- `publication-comparison-v1`, `unavailable` and a reason indicate missing, malformed, incomplete or
  incompatible input. The task succeeds with no result rows. Each coordinate must have one owner,
  one version, a POM and unique file roles. The reader cannot detect omitted rows that still form a
  valid inventory.

Rows sort by group ID, artifact ID and then file role. The first four fields are group ID, artifact ID,
version and publication status (`added`, `removed`, `changed` or `unchanged`). An unchanged publication
has one four-field row. Otherwise each differing file adds three fields to its own copy of those four
fields. They are extension, classifier (empty for unclassified files) and file status (`added`,
`removed` or `changed`). Added and removed publications list every file.

## Archive an assigned Maven release

The preview approves versions and file roles. The final inventory captures bytes after version
assignment. Keep the verified generation from the producer, then package the matching signed
repository when at least one publication advances.

```kotlin
import com.zegreatrob.tools.archive.verifyMavenGeneration
import com.zegreatrob.tools.archive.writeMavenArchive

val generation = assignment.verifyMavenGeneration(finalInventory, producerDirectory)
generation.writeMavenArchive(repository, revision, output)
```

When wiring Gradle tasks, `applyVerifiedArchivePublication(assignment)` applies versions and
returns the verification task. Make packaging depend on it and consume its `generation` property.
Use the source commit SHA for `revision`. Keep the resulting `central.zip` with the tag and
publish the approved `publication-versions.tsv` even on an all-retained release. Central-v1
stores advances with their signatures and references retained modules by original version.
Keep those original archives available.

On a clean checkout, use the same `ArchivePublication` policy. Supply the approved version
record as text and fetch the authenticated archive for each requested origin.

```kotlin
import com.zegreatrob.tools.archive.recoverMavenRelease

val required = policy.recoverMavenRelease(version, approvedRecord) { origin ->
    downloadVerifiedArchive(origin)
}
```

Your downloader checks the release tag, source commit and trusted asset digest. Fingerprint
checks the complete assignment, metadata references, files and signature bytes before returning
modules for `PublishedDelivery.central`. A missing origin stops recovery. Verify signer trust and
check live delivery state separately before authorizing a retry.

### Plan with GitHub evidence

Use one plan for every Maven producer that can affect the same BOM, plugin markers or
generated requests. Choose the entry point by the assets in your existing releases.
Both need read access through `gh` to repository contents and commit statuses. Pin the
previous stable tag and its peeled commit independently. Keep the same checkout and
private working directory through approval. A moved tag, incomplete status history or
changed asset stops approval. Restore the original evidence or plan again.

For a Central-v1 release, stage `publication-versions.tsv` with
`compareRelease --github --directory="$assets" --reports=all --stage-asset=publication-versions.tsv`.
Replace the callback that downloads origins and interprets delivery statuses with
the staged directory (`$assets`) and the pin.

```kotlin
import com.zegreatrob.tools.archive.ArchivePublication
import com.zegreatrob.tools.archive.GitHubComparison
import com.zegreatrob.tools.archive.archivePublication

archivePublication(
    policy = ArchivePublication(build = "libraries", group = "example"),
    sources = releaseSources,
    github = GitHubComparison(repository, previousTag, previousCommit, stagedDirectory),
)
```

Run `planPublication` for the candidate and make approval depend on
`verifyArchivePublication`. Keep independent non-Maven decisions in the caller. Tools still checks CLI and Dashboard
assets and includes their decisions in the approval. Only use a deferral policy if you can
recover the deferred originals. A pending upload or retry clearance cannot prove delivery.

For a self-contained `publications.zip`, first [restore the baseline](#recover-a-coordinated-release)
into a fresh directory. Replace the local `previous` and `repository` arguments to
`selectivePublication` with the complete set of Maven builds and one GitHub comparison.
Builds that contribute only JavaScript can still participate in fingerprinting.

```kotlin
import com.zegreatrob.tools.archive.GitHubComparison
import com.zegreatrob.tools.selectivePublication

selectivePublication(
    producers = setOf("libraries", "plugins"),
    github = providers.provider {
        GitHubComparison(repository, previousTag, previousCommit, baselineDirectory)
    },
)
```

For retained modules predating the first ZIP, also pass `uniformManifestSha256` with the
reviewed SHA-256 of the original `publication-fingerprints.tsv`. This pins the original
owners and payloads. Independently verify delivery and signer trust. Never use the
uniform report to replace a missing comparison archive.

Run planning and staging separately at the comparison version recorded by the baseline.
For example, to compare at 1.0.0 and prepare 2.0.0, use the following commands.

```sh
./gradlew --no-configuration-cache -Pversion=1.0.0 planSelectivePublication --candidate=2.0.0
./gradlew --no-configuration-cache -Pversion=1.0.0 -PselectiveKeyring="$ring" stageSelectivePublication
```

Set `ring` to the absolute path of your trusted public keyring. Review the assignments in
`build/selective/plan.tsv` and the digest of the sealed `build/publications.zip`. This path
already writes the archive. Keep the restored repository and staging outputs until
Tagger verifies the same candidate and checkout. Run the release at the candidate version
with the configuration cache disabled. After Tagger runs, the GitHub tag must resolve to
the approved commit. If it is missing, check tag visibility before retrying. If it points
elsewhere, stop and investigate. The release owner checks the branch, latest stable
release, approved digest and registry state and authorizes publication.

To give CI a single task for the release step, add this to the coordinating build before planning.

```kotlin
tasks.register("ship") { dependsOn("release") }
```

Keep planning and staging separate. After staging, run
`./gradlew ship -Pversion=2.0.0 --no-configuration-cache` in place of the direct `release`
command. Deliverer checks the same strict producer inputs and tag approval. If an input
has changed, review the named file and repeat planning and staging before releasing the change.

### Recover a coordinated release

For multiple builds using one selective plan, keep a self-contained `publications.zip`.
Authenticate the version and SHA-256 together. Recover to a new directory under an existing
parent, then check the signatures against your trusted keyring before any delivery.

```kotlin
import com.zegreatrob.tools.archive.recoverSelectiveArchive
import com.zegreatrob.tools.archive.requiredPublications
import com.zegreatrob.tools.archive.writeSelectiveArchive

val previous = recoverSelectiveArchive(archive, tag, approvedSha256, directory)
val repository = directory.resolve("repository")
val required = previous.requiredPublications(repository)
```

Use `required` with `PublishedDelivery.central`. Verify live delivery state and resolve any
pending attempt before a retry. Keep the approved digest outside the ZIP. A matching digest
binds the inventory and signatures together. It cannot identify a trusted signer.

When preparing a newer release, plan with the restored `release.record` and stage signed
publications into that repository. After `stageSelectivePublication` succeeds, package
the completed stage and review the returned SHA-256 before approving it.

```kotlin
val digest = previous.writeSelectiveArchive(file("build/selective"), repository, output)
```

The writer checks the staging receipts of new versions and carries forward the original
retained payloads and signatures, including an all-retained release. The ZIP contains all
assigned files, so recovery needs no older downloads.

For a one-time migration from a uniform release that predates these archives, use
`com.zegreatrob.tools.archive.bootstrapSelectiveArchive(uniformRecord, approvedRecordSha256)`
as `previous` when writing the first archive. Supply an independently reviewed uniform capture
and a repository populated with its authenticated originals. Verify the original signatures.
If a later archive or origin is missing, stop and obtain it. Never bootstrap to bypass missing
evidence.

## Retry delivery from a published release

For builds that publish an immutable release before registry delivery, [Deliverer](../deliverer-plugin/README.md)
supplies
[PublishedDelivery](../deliverer-plugin/src/main/kotlin/com/zegreatrob/tools/PublishedDelivery.kt) in Kotlin build
logic.
Keep a single writer. Verify the published tag, archive digest and inventory before planning. Supply
one `PublishedOrigin` per version with all coordinates deployed there, including superseded ones.
Pass each required `PublishedModule` once with its origin and complete Maven paths, original bytes and
verified SHA-256 digests, including signatures and any archived checksums.

Supply one `DeliveryEvidence` per destination and origin. Give it the latest origin state (null
if absent) and a map of overrides by coordinate or plugin ID. For example, an origin deferred
before upload with one confirmed plugin has
`DeliveryEvidence(DeliveryState.DEFERRED, mapOf("sample.done" to DeliveryState.SUCCESS))`.
Keep `PENDING` and `FAILED` evidence. A failed history read must stop the run.

Use the same code on first delivery and replay. Here `modules` and `pluginIds` come from the
verified release. `centralHistory` reads each required origin. `portalHistory` and
`recordPlugin` refer to the plugin origin being published.

```kotlin
val central = PublishedDelivery.central(
    modules, paused, version.takeIf { firstDelivery }, stagingClear,
    ::centralHistory, ::remoteDigest, ::recordModule,
)
if (central.files.isNotEmpty()) stageAndRelease(central.files)
central.released()

val portal = PublishedDelivery.portal(pluginIds, portalHistory, firstDelivery)
for (id in portal.due) {
    portal.begin(id, ::recordPlugin)
    publishAndAwaitAcceptance(id)
    portal.accepted(id)
}
```

Run the Portal block only when eligible. Use `firstDelivery = true` only for a new origin.
During a quota pause, pass `paused = true` to Central and record Portal deferral before any
submission. On replay use `firstDelivery = false`, including for retained plugin origins.
Leave `stagingClear` false unless an operator has ruled out pending uploads and propagation
and authorized reconciliation.

* `remoteDigest(path)` returns SHA-256 for a hit, null for confirmed absence and throws on
  uncertainty. Recognize existing directories. `PublishedDelivery.availability` checks payloads
  and signatures. A surviving checksum or version directory prevents a missing verdict.
* `recordModule(archive, coordinate, state)` persists a null coordinate for an entire deployment
  or a specific coordinate for an item. Central records deferral or pending before returning.
  Call `released()` only after successful release or reconciliation.
* `recordPlugin(id, state)` persists pending on `begin` and success on `accepted`. Let failures
  interrupt the sequence. After a rejection, confirm absence and exclude pending reviews before
  an authorized operator records `CLEARED` for that ID. Reload history and rerun the Portal
  block. The plan skips successful IDs and permits one attempt for the cleared ID. Rerunning
  Central with confirmed history also skips its uploads.

The [local replay example](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/MavenRecoveryTest.kt)
shows the two runs in `deferredOriginAndNewReleaseUploadOnceThenOnlyClearedPortalPluginRetries`.
These operations cannot create tags, sign files or replace protected approval before promotion.
