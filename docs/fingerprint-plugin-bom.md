# Make dependencies added by a Gradle plugin visible to release tooling

A plugin that adds libraries or a processor to another build knows which versions work together.
If those versions appear only in plugin code, a release owner inspecting publication metadata can miss
the need to update the plugin after a processor change.

Give that set of dependencies a small Gradle platform (BOM). Publish a reference to it from the plugin
and have the plugin apply it wherever it adds dependencies. Consumers can keep selecting just the plugin
version. This works with a uniform release version today and allows individual library versions later.

[Action Mint](https://github.com/robertfmurdock/testmints/issues/706) is a proposed application.
The versions below come from a local rehearsal. Substitute your own published coordinates.

## 1. Describe the compatible set

Use a [Java platform](https://docs.gradle.org/current/userguide/java_platform_plugin.html) when several
modules can change independently. A single library with an ordinary published dependency may already
expose everything you need.

In a project named `action-mint-bom`, publish the versions that consumers should resolve together.

```kotlin
plugins {
    `java-platform`
    `maven-publish`
}

group = "com.zegreatrob.testmints"
version = "1.2.6"

dependencies {
    constraints {
        for (id in listOf("action", "action-async", "action-annotation")) {
            api("com.zegreatrob.testmints:$id:1.2.3")
        }
        api("com.zegreatrob.testmints:action-processor:1.2.4")
    }
}

publishing {
    publications.create<MavenPublication>("bom") {
        from(components["javaPlatform"])
    }
}
```

Use project constraints when the libraries belong to the same build and their project versions
already reflect release assignments. An existing umbrella BOM can later import the feature BOM
with `javaPlatform { allowDependencies() }` and `api(platform(project(":action-mint-bom")))`.
Check the umbrella's existing consumers before replacing direct constraints.

## 2. Use the same coordinate twice

In the plugin producer, derive one coordinate from the assigned platform version. In a composite
build, make the platform available to the plugin build during development and verification.
For a local rehearsal, publish the platform to a file repository first.

```kotlin
val bom = "com.zegreatrob.testmints:action-mint-bom:1.2.6"
dependencies {
    implementation(platform(bom))
}
```

Pass that same `bom` value to the plugin's source or resource generator. For example, in an existing
Gradle `Copy` task that expands a Kotlin template with Ant tokens, declare the input and filter.

```kotlin
inputs.property("actionMintBom", bom)
filter<org.apache.tools.ant.filters.ReplaceTokens>("tokens" to mapOf("ACTION_MINT_BOM" to bom))
```

A template containing `val bom = "@ACTION_MINT_BOM@"` inside `PluginVersions` now carries one coordinate.
The plugin implementation POM imports the BOM and Gradle Module Metadata records the platform dependency.
Inspect both outputs to verify that they name the same platform version.

## 3. Apply the platform in the consuming build

The plugin classpath and the consumer's dependency configurations resolve separately. Add a platform
to each independent graph that needs those constraints. This excerpt shows the requests for a JVM
target once Kotlin Multiplatform and KSP have created the configurations.

```kotlin
dependencies {
    "commonMainImplementation"(platform(PluginVersions.bom))
    "commonMainImplementation"("com.zegreatrob.testmints:action")
    "commonMainImplementation"("com.zegreatrob.testmints:action-async")
    "commonMainImplementation"("com.zegreatrob.testmints:action-annotation")

    "kspJvm"(platform(PluginVersions.bom))
    "kspJvm"("com.zegreatrob.testmints:action-processor")
}
```

For [multiplatform KSP](https://kotlinlang.org/docs/ksp-multiplatform.html), add the platform alongside
the processor as each supported configuration becomes available. Keep the plugin's existing target
selection. Reading the version from the current project's buildscript classpath failed in the rehearsal
when the root declared the plugin with `apply false` and the child applied it.

**Keep dependency selection in the plugin.** A constraint supplies version information when something
requests the module. Importing the platform alone leaves the processor off the application's runtime
classpath. If a feature is optional, put the request inside the feature's existing condition. Its
constraint can stay in the platform even when that feature is disabled.

## 4. Compare publications and rehearse delivery

1. [Audit Maven coverage](../tools/fingerprint-plugin/README.md#audit-maven-publication-coverage)
   for the platform, libraries, plugin implementation and marker. Include platform projects even if
   the source comparison excludes them.
2. [Compare publication fingerprints](../tools/fingerprint-plugin/README.md#compare-saved-maven-publications)
   at the baseline's versions and targets. Treat an unavailable report as missing evidence.
   A processor-only edit can leave the plugin and platform files unchanged at comparison time.
3. Have the release owner or planner follow the published references from marker to implementation to
   platform to processor. Work back from the changed processor to identify what needs new versions.
   Fingerprint reports file differences. Release policy determines which dependents advance.
4. Stage the assigned versions alongside retained artifacts. Keep the previous versions of the three
   libraries and advance the processor so a test can detect accidental use of one version throughout.

## 5. Verify two independent contracts

**Can a release tool discover the versions?** Give the reader only the staged repository and plugin
marker coordinate. Follow published dependencies, platform imports and constraints in POMs and Gradle
Module Metadata without applying the plugin. Assert that the result includes all four modules at their
assigned versions. Keep the expected modules in the assertions so they cannot guide discovery. If the
implementation stops publishing its reference to the platform, this check should fail even when the
generated code still requests the right versions.

**Does the plugin request the right modules?** Apply the plugin by ID in a separate build without
project substitution or a consumer BOM. Check the resolved JVM and JS libraries against the discovered
versions. Run JVM KSP and check the processor version on its processor classpath. Verify that the
processor is absent from the application's JVM runtime classpath when nothing else requests it.
Moving the processor request to the wrong configuration should fail this check even if the published
metadata stays identical. Check existing umbrella BOM users separately because conflict resolution
can select a different version.

In the local Gradle 9.9.4 trial, plugin 1.2.9 selected platform 1.2.6. JVM and JS resolved the three
libraries at 1.2.3. JVM KSP ran with processor 1.2.4. Direct application worked both alone and with
the existing TestMints BOM 1.2.5. Child application with root `apply false` also worked and reused
the configuration cache for JVM KSP. This exercised a compatible umbrella BOM and local repositories.
Conflicting constraints, a composed umbrella BOM and hosted publication remain separate checks.

## 6. Plan and stage a selective update locally

This opt-in Fingerprint workflow assumes fixed versions, stable membership and one assigned version
per project. Reserve the name `plan` for the assignment file. Use Gradle's default project layout, publication
descriptor locations and build directories.
Use the same targets and reproducible checkout paths for each comparison. Kotlin archives can embed
absolute source paths. A path change can legitimately change many fingerprints.

Apply `com.zegreatrob.tools.fingerprint` to the composite root and both included roots. In each
included root set `fingerprintConfig.publicationProjects` explicitly. For example, select
`setOf("action", "action-async", "action-annotation", "action-processor", "action-mint-bom")` in
`libraries` and `setOf("action-mint-plugin")` in `plugins`. Include the marker. Use project constraints
such as `api(project(":action-processor"))` in the platform. Add the local Maven repository to the
plugin build's dependency repositories so it can resolve the platform.

Start with a verified uniform release staged in `repo/` beside the checkout. In the composite
root add this configuration.

```kotlin
import com.zegreatrob.tools.selectivePublication

// After plugins and the existing fingerprintConfig { includedBuilds.set(...) }
selectivePublication(file("../previous.record"), file("../repo"))
```

On the verified release checkout, capture the selected builds once with the original target flags.
This runs their inventory producers and requires version 1.2.3 throughout.

```shell
./gradlew --no-configuration-cache -Pversion=1.2.3 captureUniformRelease --uniform-version=1.2.3
cp build/uniform.record ../previous.record
```

Keep ordinary version defaults in the included roots. Fingerprint assigns project versions after
each included root script and before its subprojects run. Keep subprojects from overriding them.
In a subproject, pass a managed `group:artifact` to `publicationDependency`. It returns the full
dependency notation using the included root's version for ordinary builds and planning. During staging
it uses the assignment from any participating build and fails if the coordinate is missing.
The direct `stageSelectivePublication` helper also supplies these assignments when called on the
Fingerprint root before subprojects run.

In the plugin subproject, use the same value for the dependency and the generator in step 2.

```kotlin
import com.zegreatrob.tools.publicationDependency

val bom = publicationDependency("com.zegreatrob.testmints:action-mint-bom")
dependencies { implementation(platform(bom)) }
```

An umbrella platform can constrain plugins from another build even when only one advances.

```kotlin
import com.zegreatrob.tools.publicationDependency

dependencies {
    constraints {
        api(publicationDependency("sample:lib"))
        api(publicationDependency("sample:other"))
    }
}
```

Run exactly two Gradle requests from the composite root. Planning needs the original comparison
version and a fresh candidate. Staging reads the plan during configuration and orders advancing
builds using the dependencies in their published descriptors. Use separate builds for each step
in an acyclic chain. Resolve dependencies during task execution. Keep the checkout, Gradle
properties, targets, external inputs and repository fixed through staging.

```shell
./gradlew --no-configuration-cache -Pversion=1.2.3 -PstrictSelectiveInputs=true planSelectivePublication --candidate=1.2.4
./gradlew --no-configuration-cache -Pversion=1.2.3 -PstrictSelectiveInputs=true stageSelectivePublication
```

Review `build/selective/plan.tsv`. Each row identifies the coordinate, assigned version, action,
reason and producer. The planner follows published dependencies, constraints and multiplatform links
back to dependents. It checks retained files in the local repository. Missing inventory members in
both snapshots can look like external dependencies, so check coverage first.

The local `build/selective/staging.txt` binds the plan to the selected builds, records, repository
location, comparison version, source trees and Gradle scripts. Even test edits can invalidate the plan.

Pass `-PstrictSelectiveInputs=true` on both requests to check additional files before any upload.
Keep the same setting on every request that stages the plan, including `release` and
`resumeSelectivePortal`. Restoring an attempt preserves the plan's original setting.
For each selected Maven producer, including retained projects, Fingerprint checks Java main resources (including extra
resource directories) and the source files of `Copy` tasks that the standard `jar`
task depends on directly. For example, these existing declarations need no extra paths.

```kotlin
sourceSets.main { resources.srcDir("assets") }
val generate = tasks.register<Copy>("generate") {
    from("templates")
    into(layout.buildDirectory.dir("generated"))
}
tasks.jar { from(generate) }
```

For other generators or custom publications, declare the authored inputs once in the producer
project or its convention plugin. Use a Gradle file collection.

```kotlin
extra["selectivePublicationInputs"] = files("schema.json", fileTree("specs"))
```

Strict mode compares membership, project-relative paths and file contents. Automatic discovery
skips the producer’s build directory. Keep generated outputs reproducible and freeze any remaining
inputs, including environment values and files read by custom tasks. Keep files stable during each
request. If verification fails, restore access, rerun `planSelectivePublication` and review the new plan.

Tools 5 skips the extra checks when you omit the flag. Tools 6 will enable them by default.
If you freeze custom inputs yourself, pass `-PstrictSelectiveInputs=false` on both requests.
The original receipt checks still apply. You cannot disable strict checking for an existing strict plan.

If staging stops, keep `build/selective/` and the repository together. Rerun the same
`stageSelectivePublication` command without replanning or cleaning. Use one writer at a time.
The helper checks completed versions against the original plan, current publication inputs and
staged file hashes. It skips matching uploads, finishes pending Maven index updates and retries
incomplete uploads in private directories. If a coordinate conflicts, inspect it before proceeding.
Restore the original inputs for a retry or plan a fresh candidate version. Leave existing releases intact.

The direct `planSelectivePublication` and `stageSelectivePublication` helpers remain available
for builds managing their own orchestration.

Each staging task checks that the planned files exist and that internal references use the assigned
versions. A missing dependency declaration still needs the discovery check in step 5.

### Carry a release into the next plan

After verifying delivery and the independent contracts in step 5, retain
`build/selective/release.record` as the new `../previous.record` outside the build directory.
Keep the populated Maven repository available. The record contains the candidate, assignments and
matching comparison inventories. Its checksum detects accidental changes. Only accept records from
trusted, verified deliveries. Planning alone produces a record even if staging never runs.

In a fresh checkout, read each included build’s comparison version in the root Kotlin DSL with
`file("../previous.record").selectiveComparisonVersion("libraries")` after importing
`com.zegreatrob.tools.selectiveComparisonVersion`. In this example the result is still 1.2.3 even
when some publications now use 1.2.4. Keep that comparison version for both commands.

```shell
./gradlew --no-configuration-cache -Pversion=1.2.3 -PstrictSelectiveInputs=true planSelectivePublication --candidate=1.2.5
./gradlew --no-configuration-cache -Pversion=1.2.3 -PstrictSelectiveInputs=true stageSelectivePublication
```

Unchanged inputs retain every assignment and select no uploads. To keep using a directory instead,
pass the previous selective output directory as the first argument. For an initial directory of
`libraries.tsv` and `plugins.tsv` from the verified uniform release, also pass `uniformVersion = "1.2.3"`.
Omit that argument for a record or a directory containing `plan.tsv`.

### Verify a GitHub release before planning

For a trusted GitHub release whose tag equals the candidate version, replace the root
`selectivePublication` call with the following. Supply the same previous tag from release policy
on both requests. Keep the comparison version from the previous example.

```kotlin
selectivePublication(
    githubTag = providers.gradleProperty("previousTag").get(),
    repository = file("../repo"),
    destinations = mapOf("central" to file("../central")),
)
```

Planning uses authenticated `gh` in the checkout to check that the release is published and
download `release.record` and `delivery.tsv`. To use trusted local assets instead, replace
`githubTag` with `previous = file("../verified/release.record")` and keep both files together.
Each named destination must be a file-backed Maven repository or a trusted snapshot of one.
The staging repository needs the same prior artifacts. Planning and staging verify every recorded
artifact at its assigned version, including versions retained across several tags.

The delivery owner supplies `delivery.tsv` only after all required deliveries succeed. Use UTF-8
with tab-separated fields. The unsigned header contains `delivered-v1` and the lowercase SHA-256 of
the complete record file. Each following line contains a destination name, a slash-separated
Maven path such as `sample/lib/1/lib-1.jar`, and the lowercase SHA-256 of the delivered file.
Include every inventory role for every required destination. Replicas must agree. Use the bytes
actually delivered, including versioned descriptors. Comparison fingerprints can differ.
This check relies on trusted assets and snapshots. It does not query live registries or verify
Plugin Portal delivery.

If a release is paused, missing evidence or inaccessible, restore access or complete and verify
delivery before retrying. Release policy can explicitly select the last complete tag. Planning
never searches older tags. For a first migration use the verified uniform capture above.

### Rehearse staging before a local tag

Use a disposable checkout with a local Git remote and local destinations only. The root must already
call `selectivePublication` as in step 6. With Tagger, the following opt-in makes both `tag` and
`release` depend on successful staging. **Existing publish and GitHub finalizers still run.**
Keep hosted publishing disabled and disconnect any ordinary bulk publication tasks before rehearsing.
This option does not select uploads for those tasks.

Keep the release branch and snapshot policy in Tagger. For a uniform baseline, save the output of
`./gradlew previousVersion -q` as `PREVIOUS_VERSION` and check it against the trusted local release.
Use the existing aggregate comparison at that version. In GitHub Actions, run
`./gradlew calculateVersion -PexportToGithub=true -PtaggerForceSnapshot="$FINGERPRINT_MATCHES_PREVIOUS"`.
Only pass true after a successful match. Tagger exports `TAGGER_VERSION` to later steps.
Keep snapshots on their ordinary path. For a stable candidate, run these commands from the root.

```shell
./gradlew --no-configuration-cache -Pversion="$PREVIOUS_VERSION" planSelectivePublication --candidate="$TAGGER_VERSION"
./gradlew --no-configuration-cache -Pversion="$TAGGER_VERSION" -PstageBeforeTag=true release
```

The first request records both versions. The second checks the candidate before executing tasks.
Use the original comparison version in place of `PREVIOUS_VERSION` for subsequent mixed releases.
After a plugin upgrade, regenerate the plan before staging. Without the command-line opt-in,
`release` ignores the local plan.

Counting one request each for the previous version, comparison, calculation and independent
`assemble check`, the two requests above bring the total to six. Staging starts no nested builds.
Count any additional verification, diagnostic and reporting calls separately.

### Deliver selected publications to local destinations

Use the verified baseline overload in a disposable composite. Give each Maven destination a
separate repository and reserve `@portal` for an independent Maven-layout snapshot of plugin
implementations and markers. Include those rows in the trusted baseline receipt. Omit
`@portal` for a build without markers. Keep the staging repository separate.

```kotlin
selectivePublication(
    file("previous/release.record"),
    file("repo"),
    mapOf("central" to file("central"), "@portal" to file("portal")),
)
```

Apply Fingerprint at each participating build root. Keep the root `release` finalizer
`publish` connected to the included builds' ordinary Maven tasks and each plugin project's
`publishPlugins` task. Configure the Maven repositories with the file URLs above. Keep
signing on the publications. For the rehearsal, replace hosted Portal publication with a
local task of the same name that writes its snapshot. Include every declared plugin marker
and the standard `pluginMaven` publication. One Portal request covers the whole project.

Keep GitHub in draft mode and simulate its tasks locally. If you compare aggregate fingerprints,
use the [four-file handoff](#keep-the-verified-aggregate-for-the-next-comparison) below.
Otherwise, supply both files to the draft
through the existing asset collection. With Tagger the declaration inside `tagger { }` is

```kotlin
if (providers.gradleProperty("selectiveDelivery").orNull == "approved") {
    githubReleaseAssets.from("build/selective/release.record", "build/selective/delivery.tsv")
}
```

Validate these assets after `publish`. Remove any dependency from `tag` to validation of
these two files because delivery follows tagging. Keep pre-tag checks for other assets.
Use the planning request above. Run the second request from the composite root with
the consumer's approval and pause decision supplied explicitly.

```shell
./gradlew --no-configuration-cache -Pversion="$TAGGER_VERSION" -PselectiveDelivery=approved release
```

Use `-PselectiveDelivery=paused` while paused or awaiting approval. An aggregate task's
`onlyIf` cannot prevent Gradle from running its dependencies. Omitting the property leaves
ordinary release behavior in place. Keep snapshots on their existing path.

On failure, preserve the staging state and rerun the same release request. Matching versions
skip upload. Reconcile conflicting files or incomplete plugin groups before retrying.
The root verifies every required file before writing `build/selective/delivery.tsv`.
Use the draft assets as the next baseline only after publication. The rehearsal exercises
file-backed Maven delivery and simulated services. It does not verify hosted credentials,
Sonatype close and release, Portal review or visibility, or GitHub asset transfer.

### Verify signed delivery

Use ordinary Gradle signing on every Maven publication, including plugin markers.
Install `gpgv` on PATH. Confirm the authorized fingerprints independently of staging
and the destinations. Export a dedicated binary public keyring outside those repositories
with `gpg --export CURRENT_FINGERPRINT HISTORICAL_FINGERPRINT > release.gpg`.
Include all authorized keys needed for retained versions. Every key in the file is trusted.
Keep secret signing material separate from the keyring and release assets.

With destinations configured, pass `-PselectiveDeliveryKeyring=/absolute/path/release.gpg`
to `captureUniformRelease`, `planSelectivePublication`, staging and every approved release
or retry. Start with a fully signed uniform release. Capture and save both assets even
if you already have unsigned evidence. The signed header contains `signed-v1`, the
record SHA-256 and the SHA-256 of the exact keyring bytes, separated by tabs.
Changing the keyring requires a fresh verified uniform baseline. Preserve the original
keyring with your trusted configuration.

Each payload row requires a detached `.asc` beside the file in staging and at each
required destination, including the Portal snapshot for the implementation and marker.
Verification runs again for retained and skipped files. Signing time does not affect
selection. If verification fails, stop before publishing the draft. Restore the trusted
keyring or the original signed files from a verified copy and repeat the failed command.
Never add a key just because a repository supplies it.

Check the plugin marker POM in each independently fetched snapshot before saving the pair.
For example, with staging and both destinations configured, run

```shell
./gradlew --no-configuration-cache -Pversion=1.2.3 -PselectiveDeliveryKeyring=/absolute/path/release.gpg captureUniformRelease --uniform-version=1.2.3
```

After success, save `build/uniform.record` and `build/delivery.tsv` together as
`release.record` and `delivery.tsv` in the configured baseline directory. Run
`planSelectivePublication --candidate=1.2.4` with the same comparison version and keyring.
The marker must match staging byte for byte at Central and `@portal`. Each copy needs
a trusted signature. The detached signatures themselves may differ.

If the error names `@portal`, check the plugin ID and version shown.
`Marker metadata differs` means the POM bytes changed even though the declared dependency
coordinates match. `Marker target differs` shows the observed and staged coordinates.
These comparisons help diagnose a refusal. They cannot establish how Gradle will resolve
the plugin. A Portal POM that omits publisher metadata and lacks its `.asc` also reports
`Missing signature`. Fetch the original files again from that destination. If the
difference persists, stop promotion. Never substitute the Central copy or drop the keyring.

This option also enables the staging retry checks below. Use one keyring option per run.

### Deliver a signed Maven-only composite to Central

This opt-in uses the Sonatype staging profile and the existing `SONATYPE_USERNAME`
and `SONATYPE_PASSWORD` Portal token pair. Use a single publishing account. Start
with the signed baseline above and configure one destination for the public snapshot.

```kotlin
selectivePublication(
    file("assets/release.record"),
    file("repo"),
    mapOf("central" to file("central"))
)
```

Keep the stage, public snapshot and journal separate. Mount a protected persistent
directory with file locking and atomic rename support at the journal path. Give only
the release job write access. Keep one journal per composite across all runners.
Use a stable candidate, a Maven-only inventory without plugin markers, and the
ordinary root `release` task. Leave custom publishing dependencies and Sonatype
finalizers off this path. The plugin replaces the ordinary `publish` finalizer with
`deliverSelectiveCentral` and gates Tagger's GitHub tasks on its success.

```bash
central=(
  --no-configuration-cache
  -PselectiveCentralProfile="$STAGING_PROFILE_ID"
  -PselectiveCentralJournal=/protected/central
  -PselectiveDeliveryKeyring=/protected/release.gpg
)
./gradlew "${central[@]}" -Pversion="$COMPARISON" planSelectivePublication --candidate="$CANDIDATE"
# Review build/selective/plan.tsv before approving.
./gradlew "${central[@]}" -Pversion="$CANDIDATE" -PselectiveDelivery=approved release
```

Use `paused` in place of `approved` to stage without submitting. Keep the same options
for a separate staging invocation. Each advancing build gets a dedicated repository.
Only its assigned payloads, detached signatures and payload MD5 and SHA-1 checksums
are uploaded. Central's own validation and propagation may outlast the invocation.

After interruption, use the same configuration, journal, candidate and trusted
keyring in a fresh checkout. Supply current approval. This command only reconciles
Central and restores the stage, snapshot and evidence. It does not tag or publish a
GitHub release.

```bash
./gradlew "${central[@]}" -Pversion="$CANDIDATE" -PselectiveDelivery=approved resumeSelectiveCentral
```

Inspect the candidate directory under the journal. Its manifest binds the profile,
release record, keyring and signed stage. Each group records its unique start description,
repository ID when known, upload paths and transition intents. Never delete an intent
to force a retry.

- A lost start needs a single matching repository in the profile. Check the account,
  description and repository ID if discovery fails.
- Open repositories require matching bytes for every attempted PUT on resume.
  If staging reads are unavailable or differ, stop and reconcile the paths and hashes
  with Sonatype support. A missing file does not authorize another PUT.
- After close, wait for a stable closed repository before promotion. After promotion,
  wait for released status. Check validation errors and deployment history in the
  Portal if the transition fails or the repository disappears. Escalate unresolved
  identity or state to Sonatype support before taking further action.
- Wait for public availability and resume again if a read is delayed. Investigate
  mismatched bytes or signatures before continuing. Never overwrite a published version.
  Only after fresh public reads verify every assignment, including retained versions,
  save `build/selective/release.record` and `build/selective/delivery.tsv` together
  as the next baseline.

### Rehearse a selected Plugin Portal project locally

Use a disposable composite with Plugin Publish 2.2.1 and the signed Central setup above.
Keep the previous signed snapshots and add `"@portal" to file("portal")` to the destinations.
Use only trusted loopback services and dummy credentials. The publisher follows upload
URLs supplied by its server. This rehearsal does not enable hosted rollout.

Supply both test ports during planning, release and recovery. Serve Central as above and
run a local publisher that handles the Plugin Publish handshake, upload and activation
and serves independent Maven reads under `/m2/`. The test fixture models artifacts already
held by the publisher. Use one writer and keep the journal outside the checkout.

```bash
export GRADLE_PUBLISH_KEY=test GRADLE_PUBLISH_SECRET=test
export GRADLE_PORTAL_URL="http://127.0.0.1:$PORTAL_PORT"
localDelivery=( "${central[@]}" -PselectiveCentralTestPort="$CENTRAL_PORT" -PselectivePortalTestPort="$PORTAL_PORT" )
./gradlew "${localDelivery[@]}" -Pversion="$COMPARISON" planSelectivePublication --candidate="$CANDIDATE"
./gradlew "${localDelivery[@]}" -Pversion="$CANDIDATE" -PselectiveDelivery=approved release
```

Keep the approved inputs, plan, staging and journal. After an interruption use the same
services and source. Recovery checks Central again without repeating completed uploads
or tagging. Each invocation makes one visibility check per required file after submission.

```bash
./gradlew "${localDelivery[@]}" -Pversion="$CANDIDATE" -PselectiveDelivery=approved resumeSelectivePortal
```

Inspect the candidate's `portal-*/intent` in the Central journal. Match the account,
endpoint, build, project, version, complete ID set and submission to publisher history.
A task failure alone cannot distinguish a rejected handshake from lost activation.
For pending review or unknown status, wait or ask the publisher for evidence. Only
after confirming explicit rejection and no publication for the whole group may the
owner copy that exact intent to `rejected-unpublished` beside it. This permits one
retry after an all-absent read. Never reset the journal. A successful task or any
visible group file blocks further submissions. Reconcile conflicts before proceeding.
Save the next baseline only after strict verification succeeds for both destinations.

### Retry after Gradle signs again

For signed composite staging, add `-PselectiveKeyring=/absolute/path/release.gpg` to the
first staging or approved release command and every retry. Install `gpgv` on PATH.
Export only the authorized public signing key with `gpg --export FINGERPRINT > release.gpg`
and keep that file outside the repositories. Sign all advancing Maven publications with
Gradle, including descriptors and plugin markers.

Keep the workspace, plan and local evidence under `build/selective`, staging repository,
destinations, previous release assets, keyring and signing configuration intact.
Repeat the same request after fixing the interruption. Gradle can regenerate detached
signatures. The plugin verifies the producer and staged pairs and requires the same
signer and payloads. Every staged file must still match its original hash. Stop on a
conflict or missing evidence. Never overwrite a completed version to force a retry.

`selectiveKeyring` alone covers advancing candidates. Independently verify destination
and retained signatures in that mode. Without either option, retry requires exact producer files, including any
signatures.

### Run the composite release from a clean checkout

Keep the build list and the producer declarations in step 6. Use one root call after
`fingerprintConfig`. Keep a persistent staging repository and independent destination snapshots
outside the checkout. A clean runner needs those repositories and read access to the published
release. It needs no previous Gradle outputs.

```kotlin
import com.zegreatrob.tools.selectivePublication

// After plugins and fingerprintConfig
selectivePublication(
    githubTag = providers.gradleProperty("previousTag").orElse("unspecified").get(),
    repository = file("../repo"),
    destinations = mapOf("central" to file("../central"), "@portal" to file("../portal")),
)
```

For migration, first publish a uniform version to the local destinations and populate the
staging repository with the same bytes. Run `captureUniformRelease` as in step 6 with this
declaration. It checks the recorded files at each destination and writes `build/delivery.tsv`.
Attach it and `build/uniform.record` (named `release.record` on the release) to the trusted
uniform tag. Keep the original digest and manifest assets.

In GitHub Actions, keep the previous tag and the existing aggregate comparison for Tagger's
snapshot decision. Remove the separate record download, the `calculateVersion` callback and
its `selectiveComparisonVersion` import. Keep the root declaration above unchanged.

```shell
PREVIOUS_VERSION=$(./gradlew previousVersion -q)
echo "PREVIOUS_VERSION=$PREVIOUS_VERSION" >> "$GITHUB_ENV"
# Keep the existing aggregate comparison and diagnostic steps here.
./gradlew --no-configuration-cache calculateVersion -PexportToGithub=true \
  -PtaggerForceSnapshot="$FINGERPRINT_MATCHES_PREVIOUS"
```

In the next step, verify the candidate independently. Add the export task only for stable
candidates. Give that step and the planning step authenticated `gh` access to the trusted release.

```shell
case "$TAGGER_VERSION" in
  *SNAPSHOT*) ./gradlew assemble check -Pversion="$TAGGER_VERSION" ;;
  *) ./gradlew --no-configuration-cache assemble check exportSelectiveComparison \
       -Pversion="$TAGGER_VERSION" -PpreviousTag="$PREVIOUS_VERSION" ;;
esac
```

The export writes the shared comparison version and the record's SHA-256 to `GITHUB_ENV`.
If builds have different comparison versions, the export lists them and stops. Keep explicit
planning with each build configured at its own recorded version in that case.

After successful stable verification, run these commands in a later step of the same job
with the local delivery tasks and draft assets configured above. Keep your approval gate before
the approved release. The digest passes through the environment automatically.

```shell
./gradlew --no-configuration-cache -PpreviousTag="$PREVIOUS_VERSION" \
  -Pversion="${FINGERPRINT_COMPARISON_VERSION:?}" planSelectivePublication --candidate="$TAGGER_VERSION"
./gradlew --no-configuration-cache -PpreviousTag="$PREVIOUS_VERSION" \
  -Pversion="$TAGGER_VERSION" -PselectiveDelivery=approved release
```

Planning rejects a changed record and independently verifies the published tag and delivery.
On the successful stable path, export and planning each check publication and download the
record. Planning also downloads the delivery proof. That gives three asset downloads and two
status queries, with no caller-managed comparison files. For example, after a
processor update from 1.2.3 to 1.2.4, plan a Minspy change against tag 1.2.4 using comparison
version 1.2.3 and candidate 1.2.5. The umbrella can constrain the 1.2.4 plugin while Minspy and
the umbrella advance. Repeat with a fresh candidate and unchanged sources to check for zero
uploads. In ordinary CI an aggregate match can instead send that run down the snapshot path.

### Plan an archive before registry delivery

Use this opt-in when one included build publishes Maven artifacts and plugin markers through a
versioned archive. It supports a single managed Maven group, stable three-part versions,
direct child projects in their default directories and the default Gradle build directories.
Published markers follow their implementation. A retained origin needs confirmed delivery.
Only enable `allowDeferred` if your release policy recognizes explicit postponement and can
recover the original archive later. Existing `selectivePublication` builds keep their inventory
and destination checks.

The [Tools workflow](../.github/workflows/main.yml) is a runnable client. Its
[shared convention](../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PublicationPayload.kt)
names the build, managed group, independently delivered Dashboard plugin and deferral policy.
The [root](../build.gradle.kts) calls `archivePublication` once. It adds the uniform fingerprint
assets and CLI files to the evidence, schedules history collection and supplies the Dashboard
choice. Its [evidence adapter](../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/ReleaseEvidence.kt)
checks the GitHub listing and transfers, then translates staged delivery history.
The [producer](../tools/build.gradle.kts) applies the assignment before child configuration.
[Release task selection](../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/PlannedPublication.kt)
keeps ordinary checks, snapshots and retries outside that path.

For a Maven-only client with Fingerprint applied in both roots, keep the existing producer
declarations and fingerprint configuration from step 6. Put this policy in shared build logic available
to both scripts, with Fingerprint on its compile classpath.

```kotlin
package example

import com.zegreatrob.tools.archive.ArchivePublication

val publications = ArchivePublication("libraries", "org.example")
```

In the composite root, include every checkout input that can affect your release.
This local rehearsal uses a trusted, read-only release store outside the checkout with a
directory per version. It simulates one successful delivery. **Replace the fixture before
publishing.** Read the actual delivery results from your trusted source each time the
callback runs. Fail on lookup errors.

```kotlin
import com.zegreatrob.tools.archive.*
import com.zegreatrob.tools.DeliveryState
import example.publications

// After plugins and fingerprintConfig
val sources = fileTree(rootDir) {
    exclude("**/build/**", "**/.gradle/**", "**/.kotlin/**", ".git/**", ".idea/**")
}
val previous = providers.environmentVariable("PREVIOUS_VERSION")
val store = providers.environmentVariable("RELEASE_STORE")
val first = providers.environmentVariable("FIRST_RELEASE")
archivePublication(publications, sources, evidence = {
    if (first.orNull == "true") {
        require(!previous.isPresent)
        ArchiveEvidence.firstRelease()
    } else {
        val version = previous.get()
        val release = File(store.get(), version)
        ArchiveEvidence.published(
            version,
            release.resolve("publication-fingerprints.tsv").readText(),
            release.resolve("publication-versions.tsv").readText(),
            // Local rehearsal only. Replace this fixture with current verified deliveries.
            listOf(ArchiveDelivery("1.0.0", Channel.Central, "org.example:lib", DeliveryState.SUCCESS)),
        )
    }
})
```

In `libraries/build.gradle.kts`, before configuring the publishing projects, use the same policy.

```kotlin
import com.zegreatrob.tools.archive.applyArchivePublication
import com.zegreatrob.tools.archive.archiveAssignment
import example.publications

// After plugins
archiveAssignment(publications, rootDir.parentFile, setOf("verifyArchivePublication", "release"))?.let {
    applyArchivePublication(it)
}
```

Try a first release in a clean checkout without previous release variables. Both commands are local.

```shell
export FIRST_RELEASE=true
./gradlew planPublication -Pversion=1.0.0 --no-configuration-cache
./gradlew verifyArchivePublication -Pversion=1.0.0 --no-configuration-cache
```

Use `firstRelease()` only after confirming there is no previous release. For a later
release, supply the trusted previous version and the absolute path of your existing store.
For example, with 1.0.0 already archived, try an unchanged checkout.

```shell
unset FIRST_RELEASE
export PREVIOUS_VERSION=1.0.0
./gradlew -Pversion="$PREVIOUS_VERSION" :compareRelease --directory="${RELEASE_STORE:?}/$PREVIOUS_VERSION"
./gradlew planPublication -Pversion=1.0.1 --no-configuration-cache
./gradlew verifyArchivePublication -Pversion=1.0.1 --no-configuration-cache
```

The comparison saves checkout descriptors at the previous version under the root build
directory. The aggregate report needs the archived aggregate files. Planning compares the
publication manifests directly. For an unchanged library, look for `retain org.example:lib:1.0.0`
and zero selected bytes in the plan output. Keep the same checkout, build outputs and
evidence through approval.

**Evidence contract.** Authenticate the release and verify complete transfers against the
source before passing the original uniform `publication-fingerprints.tsv` and
`publication-versions.tsv` contents to `published`. Report delivery at the selecting version
for each Maven coordinate (`Channel.Central`) and plugin ID (`Channel.Portal`). Pass exactly
one result per item and origin. Fingerprint checks the version, membership, marker pairs and
references. Retention requires `SUCCESS` or, with `allowDeferred`, `DEFERRED`.
Use `missing(version, reason)` only for confirmed nonpublication or a confirmed missing
record on a legacy release. An unavailable source cannot establish absence.

**Migrating the experimental setup.** Replace the three previous-release providers in
`archivePublication` with the evidence callback. An independent plugin callback now receives
the candidate, its previous origin or null, and a temporary directory. Return the candidate
or the verified origin. Rerun comparison and planning. Only Tools needs its staged
`release.json` and `distribution.tsv`. Treat the assignment as opaque and pass it directly
to `applyArchivePublication`. The plan, receipt, comparison cache and `archive.internal`
helpers are implementation details. Diagnostic previews cannot approve a release.

For real delivery, make the tag and any independent upload tasks depend on
`verifyArchivePublication` inside the approved `release` invocation. This gate checks the
record, sources, policy, retained history and generated descriptors. It performs no writes to
registries. Attach `build/publication-versions.tsv` and the saved uniform fingerprints to the
archive. Tools runs the following two selective requests around its independent Linux
`checkRelease` and approval gates.

```shell
./gradlew planPublication -Pversion="$TAGGER_VERSION" --no-configuration-cache
# After checks and approval, with release credentials
./gradlew releaseAndDistribute -I gradle/release.init.gradle.kts --parallel --continue \
  -Pversion="$TAGGER_VERSION" --no-configuration-cache
```

The second command publishes. Add `--dry-run` to inspect the graph without publishing.
GitHub publication
precedes [registry delivery and retries](../tools/fingerprint-plugin/README.md#retry-delivery-from-a-published-release).

### Keep the verified aggregate for the next comparison

A clean checkout compares every project at the published tag. Selective release assigns
older versions to retained projects. Even without a source edit, those assignments can
change filenames, generated plugin requests and the aggregate. Attach the **uniform**
verification digest and manifest to the draft alongside the mixed record and proof.

For the TestMints rehearsal, put this in the composite root after `selectivePublication`.
Replace both the live aggregate asset declaration and the two-file example above. Keep
Tagger's draft settings. The root has `assemble` and `check` lifecycle tasks. Use the
three separate stable requests above with the configuration cache and build cache disabled.
Keep the same isolated checkout and pass the environment from the successful verification
step to both later steps. For a local rehearsal, use a fresh `GITHUB_ENV` file and pass its
three exported values as environment variables.

```kotlin
val candidateVersion = version.toString()
val approved = "SNAPSHOT" !in candidateVersion &&
        providers.gradleProperty("selectiveDelivery").orNull == "approved"
val aggregate = tasks.named<com.zegreatrob.tools.fingerprint.AggregateFingerprintsTask>("aggregateFingerprints")
val live = listOf(aggregate.flatMap { it.outputFile }, aggregate.flatMap { it.outputManifestFile })
val saved = listOf("aggregate-fingerprint.txt", "aggregate-fingerprint-manifest.log").map {
    layout.buildDirectory.file("candidate/$it").get().asFile
}
fun receipt(tag: String) = (listOf(tag) + saved.map { asset ->
    require(asset.isFile && asset.length() > 0) { "Missing verified asset $asset" }
    java.security.MessageDigest.getInstance("SHA-256").digest(asset.readBytes()).toHexString()
}).joinToString(":")
val expected = providers.environmentVariable("VERIFIED_AGGREGATE")
fun verifyPair(tag: String) {
    require(receipt(tag) == expected.orNull) { "Unverified aggregate for $tag" }
}

tasks.named("exportSelectiveComparison") {
    dependsOn("assemble", "check")
    inputs.files(live)
    outputs.files(saved)
    outputs.upToDateWhen { false }
    val environment = providers.environmentVariable("GITHUB_ENV")
    doLast {
        require(!approved && "SNAPSHOT" !in candidateVersion)
        live.zip(saved).forEach { (source, target) -> source.get().asFile.copyTo(target, overwrite = true) }
        File(environment.get()).appendText("VERIFIED_AGGREGATE=${receipt(candidateVersion)}\n")
    }
}

tasks.named<com.zegreatrob.tools.PlanSelectivePublication>("planSelectivePublication") {
    doFirst { verifyPair(candidate.get()) }
}
if (approved) {
    verifyPair(candidateVersion)
    tasks.named("validateGithubReleaseAssets") {
        doFirst { verifyPair(candidateVersion) }
    }
}
tagger {
    if (approved) {
        githubReleaseAssets.from(saved, "build/selective/release.record", "build/selective/delivery.tsv")
    } else {
        githubReleaseAssets.from(live)
    }
}
```

Only verification writes `build/candidate`. The receipt contains the tag and a SHA-256
for each saved file in order. Planning checks the requested candidate, even when Gradle
is running at an older comparison version. Approved delivery checks again during root
configuration and before asset validation after publication. The saved files deliberately
have no task dependency back to export. Running export again would replace the evidence.
Use a fresh job for each candidate and discard failed verification outputs. The receipt
assumes a trusted job environment and unchanged sources throughout the job.

For a local draft with hosted tasks disabled, use a dedicated, disposable directory for
each simulated tag. `Sync` removes unrelated files in its destination.

```kotlin
if (approved) {
    val assets = tagger.githubReleaseAssets
    val simulateDraft = tasks.register<Sync>("simulateDraft") {
        dependsOn("validateGithubReleaseAssets")
        onlyIf { file("build/selective/delivery.tsv").isFile }
        from(assets)
        into("../releases/$candidateVersion")
    }
    tasks.named("release") { finalizedBy(simulateDraft) }
}
```

Compare both aggregate files byte for byte with
verification, even if you deliberately run `aggregateFingerprints` alongside `release`.
From fresh sources at the original path run `compareAggregateFingerprints` with
`-Pversion=<published tag>` and `-PfingerprintCompareToFile=<absolute draft digest path>`.
Expect a match and an identical manifest. If the checkout moved, inspect the manifest
for real changes such as embedded paths in KLIBs. Keep the original bytes.

### Recover an approved stage in a different checkout

Use this opt-in only in an isolated file rehearsal. Use a trusted checkout with a single
absolute local path as the push URL of `origin`, a configured Git tag identity, simulated
published releases, and file-only publishing tasks. Disable all hosted publishing and
repository initialization. Protected delivery skips Tagger's ordinary tag and GitHub
Exec tasks. It cannot disable arbitrary finalizers. Keep ordinary releases on the existing
declaration.

Mount the same persistent storage at the same absolute paths on each runner. Give only
the release owner write access and serialize attempts. Keep the authorized public keyring,
signing keys and credentials separate. Configure the composite once, including the same
stage path for producer dependency resolution.

```kotlin
val store = file("/mnt/rehearsal")
selectivePublication(
    githubTag = providers.gradleProperty("previousTag").orElse("unspecified").get(),
    repository = store.resolve("stage"),
    destinations = mapOf("central" to store.resolve("central"), "@portal" to store.resolve("portal")),
    protectedStorage = store.resolve("attempts"),
)
```

Publish the original signed uniform files directly into `stage`. Obtain the Central and
Portal snapshots independently. Never populate them from the stage. Before publishing the
uniform draft, run `captureUniformRelease --uniform-version=1 -Pversion=1` with
`-PselectiveDeliveryKeyring=/keys/trusted.gpg`. Save the original aggregate digest and
manifest, `build/uniform.record` as `release.record`, and `build/delivery.tsv` on the
simulated release. Keep the stage mounted. Each later plan reads assigned versions from
the published tag and verifies retained files in place.

For a new candidate, use the stable verification and export above with the saved aggregate
pair. Keep the export and plan hooks. Replace the example's `if (approved)` verification
block with the protected checks built into the plugin. During restore, the files do not
exist until the task runs. Attach the saved pair and selective record and proof only to
the simulated draft. Use a fresh checkout and both cache flags on every request.

```shell
./gradlew --no-configuration-cache --no-build-cache planSelectivePublication --candidate=2 \
  -PpreviousTag=1 -Pversion="${FINGERPRINT_COMPARISON_VERSION:?}" -PselectiveDeliveryKeyring=/keys/trusted.gpg
# After approval, in the same verified job with VERIFIED_AGGREGATE still set
./gradlew --no-configuration-cache --no-build-cache stageSelectivePublication \
  -PpreviousTag=1 -Pversion="${FINGERPRINT_COMPARISON_VERSION:?}" -PselectiveDeliveryKeyring=/keys/trusted.gpg \
  -PselectiveDelivery=approved
```

Successful staging saves `attempts/2` before tagging. Its `approval` starts with the decision,
candidate, source commit and previous tag. It binds the local origin, storage, public keyring,
Gradle, running JVM, plugin JAR, aggregate pair, downloaded baseline, plan, inventories,
receipts and staged candidate files. Protect this directory against replacement. The hashes
detect changes only while the approval itself is trusted.

After an interruption, select that attempt explicitly. Check out its recorded commit, restore
the same toolchain and external inputs, and obtain the current approval decision from trusted
CI. Skip version calculation, export and planning. Run the first request only in a fresh
checkout. It restores the files needed before Gradle configures the included builds.

```shell
./gradlew --no-configuration-cache --no-build-cache restoreSelectiveAttempt \
  -PpreviousTag=1 -Pversion=2 -PselectiveDeliveryKeyring=/keys/trusted.gpg -PselectiveDelivery=approved
./gradlew --no-configuration-cache --no-build-cache release \
  -PpreviousTag=1 -Pversion=2 -PselectiveDeliveryKeyring=/keys/trusted.gpg -PselectiveDelivery=approved
```

A pause or missing approval stops recovery. Release rechecks the plan and signed files,
reuses a matching remote tag, or pushes only the missing candidate ref to the local origin.
A conflicting ref stops the run. Replaying release checks completed file deliveries again.
Stop for owner reconciliation on missing or conflicting evidence. Never edit a receipt.

Budget one bootstrap capture, one additional staging request per approved plan and one
restore per replacement checkout. Export and planning still use two status queries and
three downloads in addition to aggregate reads. Restore and release read local storage
and Git without downloading release assets. Keep all four assets per published version,
all referenced Maven versions and the original keyring. After independent verification
of the completed draft and the next plan, retire closed attempts and abandoned
`.saving-*` directories under the writer lock. Keep unresolved attempts intact.

### Rehearse composite recovery with both registries

Run this from the Tools checkout with Git, GnuPG (`gpg` and `gpgv`), `shasum` and a POSIX shell.
Allow loopback connections and Gradle dependency downloads. No release credentials are needed.

```shell
./gradlew :tools:fingerprint-plugin:rehearseSelectiveRelease --rerun -q --console=plain
```

The [rehearsal](../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/CompositeRecoveryTest.kt)
runs packaged Tagger and Fingerprint against a temporary Git origin, two local services and a
local GitHub substitute that handles drafts and published releases.
The [composite](../tools/fingerprint-plugin/src/functionalTest/resources/composite/build.gradle.kts)
uses a generated signing key and a new environment file for each request. The ordinary uniform
publication writes to separate file repositories. The compatible Portal simulation exposes
Central's signed files after activation. It also exercises a changed, unsigned marker.

For this composite, combine the [local registry options](#rehearse-a-selected-plugin-portal-project-locally)
with [protected storage](#recover-an-approved-stage-in-a-different-checkout). Keep the same
absolute paths, endpoints and public keyring throughout the attempt. Use separate directories
for the protected attempt and the registry journal. The rehearsal uses
`-PstrictSelectiveInputs=true` from planning through recovery. Pass the registry options from planning
onward, including during restore. After a registry interruption, check out the approved
commit on a fresh runner. Use the previous published tag and candidate from the approval.
For the sample, set `STORE` to the absolute rehearsal directory. Its `stage`, `central`,
`portal`, `attempts` and `journal` directories persist across clones. The test harness
keeps a disposable private key under `keys` for local signing. Never place real secrets
in the attempt store. The reader uses a local `gh` substitute. The loopback Central
client supplies test credentials internally. Only the release and publisher recovery
requests need the dummy Portal credentials. Consumers need only read access.

```bash
approved=( "${localDelivery[@]}" --no-build-cache -Pstore="$STORE" -PstrictSelectiveInputs=true
  -PpreviousTag="$PREVIOUS_VERSION" -Pversion="$CANDIDATE" -PselectiveDelivery=approved )
./gradlew "${approved[@]}" restoreSelectiveAttempt
./gradlew "${approved[@]}" resumeSelectivePortal
```

Use `release` after restore if registry delivery has never started. Once the registry attempt
exists, `resumeSelectivePortal` requires the matching pushed tag and reconciles Central first,
even when the interruption occurred before any Portal request. Reserve `resumeSelectiveCentral`
for Maven-only configurations. Stop on ambiguous identity or a missing tag. Follow the
publisher reconciliation steps above before authorizing a rejected submission again.

The processor change advances Action to 1.0.1. The next release advances only the library
and umbrella to 1.0.2. Separate offline consumers apply Action 1.0.1 and Logs 1.0.0 using
only the Portal repository for plugin resolution. Action requests an annotation processor
that generates the Java class the consumer compiles. Logs registers a task that prints
`logging enabled`. A patch commit without production changes must yield a matching
aggregate and 1.0.3-SNAPSHOT.

For **each** release (1.0.0, 1.0.1 and 1.0.2), follow
[verified draft recovery](../tools/tagger-plugin/README.md#verify-and-resume-a-github-draft)
after registry verification. Protected delivery skips Tagger's ordinary GitHub tasks.
Give a separate Tagger job the approved commit, pushed version and four verified files.
Use the uniform files described above for 1.0.0. For later releases take the aggregate pair
from `build/candidate` and `release.record` and `delivery.tsv` from `build/selective`.
Keep a separate protected `attempt.json` for each version. The job needs repository write
access through `gh` and no registry credentials. Recheck approval and pause before retrying.

The rehearsal interrupts the fourth upload and starts a fresh Tagger build with the saved
attempt. Only `delivery.tsv` needs another transfer. The local service publishes the draft
but drops the reply. Tagger must verify all four published files before the next checkout
uses the release. No registry writes repeat. This cannot establish hosted marker compatibility
or rollout readiness.

### What changed in the TestMints rehearsal

| Area                       | Before                                                               | Selective setup                                                                                                                                                                                                                |
|----------------------------|----------------------------------------------------------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Root and catalogs          | Fingerprint on three roots, two included producers                   | Upgrade all three together. Keep the build list. Add the root call and attach the verified aggregate pair, record and proof.                                                                                                   |
| Libraries                  | Eleven source projects and an umbrella with two root-version strings | Keep the source list. Include those eleven and both BOMs in `publicationProjects`. Include the new platform in settings. Use `publicationDependency` for both plugin constraints in the umbrella.                              |
| Plugins                    | Two implementations with generated version strings                   | Select both projects and their markers. Make the staging repository available for dependency resolution. Publish the Action Mint platform reference and apply it to each consumer graph.                                       |
| Shared template convention | A single root version supplied both templates                        | Take a full coordinate from each producer as a task input and token. For Mint Logs, use `publicationDependency("com.zegreatrob.testmints:mint-logs")` for the published runtime dependency and the generated library requests. |
| CI                         | Calculate, check and release the same version everywhere             | Preserve the previous tag, export the comparison version during stable verification and add one planning request before the gated release.                                                                                     |

The two selective requests start no nested Gradle builds. Including previous version, aggregate
comparison, calculation, verification and report collection gives seven top-level requests.
Reusing the previous tag for diagnostics saves a repeat lookup. At TestMints revision `af213ca`
a full uncached verification also has five Mint Logs and three signing TestKit builds. Count those
separately when budgeting CI. The rehearsal used file repositories and simulated hosted steps.
It omitted signing in the disposable copy. Disabling a signing task alone can leave a missing
signature declared as an upload input. Preserve the actual signing and approval gates in CI.
