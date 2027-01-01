# Prepare for Tools 6

This guide covers the Tools 6.0 candidate. Use the settings below on a compatible 5.x release to try them one at a time.
If you already set a value explicitly, check that it still matches your intent before removing it.

| When you omit a setting             | Tools 5                                                     | Tools 6 candidate                                 |
|-------------------------------------|-------------------------------------------------------------|---------------------------------------------------|
| Tagger push scope                   | Push all local tags                                         | Push only the requested tag                       |
| Digger release tag verification     | Read local tags                                             | Check them against the publisher                  |
| Fingerprint aggregate inputs        | Production files                                            | Production files and the selected Maven inventory |
| Fingerprint Maven project selection | Follow the production project list                          | Select all subprojects in each selected build     |
| Tagger release provenance           | Accept independent versions                                 | Require a matching calculation record             |
| Tagger conflicting tag on HEAD      | Warn and skip                                               | Fail the tagging operation                        |
| Fingerprint selective publication   | Check the standard inputs                                   | Check additional declared inputs too              |
| Certifier installation              | Accept keytool's import result and English alias collisions | Verify one certificate and its installed entry    |

## Check your installed versions first

The CLI examples target `@continuous-excellence/tagger@5.30.0` and `@continuous-excellence/digger@5.30.0`.
If you use the Tagger Action, check both the wrapper's supported inputs and the npm version selected by
`tagger-version`. Pin the package if your workflow must stay on 5.x.

Gradle plugin versions can differ from the GitHub release and from each other. The Plugin Portal's 5.11.1
release predates these migration settings. Wait for compatible 5.x plugins before adding them to a build
that resolves plugins from the Portal. With `warningsAsErrors` enabled, a new migration warning can stop a
5.x build. Set each choice explicitly to migrate one setting at a time.

### Set Gradle properties before the first read

On 5.x, if your build reads a changing default, the affected task can warn even after you set an explicit value.
The override still applies, but earlier build logic may have relied on the old value. With
`warningsAsErrors`, even a read for logging can stop the task. Check your build scripts and convention
plugins for early reads of Tagger’s `provenance` or `failOnTagConflict`,
Digger’s `requireFreshTags`, Fingerprint’s `publicationManifest` or `publicationProjects`, or Certifier’s
`verifyInstallation`.

`finalizeValue()` reads the property immediately. With `finalizeValueOnRead()`, the first read freezes
the value. If your build already finalizes Digger’s setting and you want to keep using local tags,
make the choice before any read.

```kotlin
digger {
    requireFreshTags.set(false)
    requireFreshTags.finalizeValue()
}
```

## Tagger — carry the release decision across jobs

Merge the relevant fields into your existing `.tagger` on a supporting 5.x version.

```json
{
  "provenance": "required",
  "failOnTagConflict": true,
  "pushScope": "requested"
}
```

Calculate the stable version with `tagger calculate-version` or the Gradle `calculateVersion` task.
Build that version. Keep the calculation record with the build artifacts and check out the same commit
before tagging. A different version, a moved checkout or a missing record must stop tagging. Recalculating
in the second job loses that protection. The Gradle extension query `tagger.calculateVersion()` stays read-only.

For separate runners, transfer the file named by the Action's `provenance-file` output and supply its restored
path as the tagging step's `provenance-file` input. CLI users can set `--provenance-file` in both jobs.
For independently assigned versions, set `"provenance": "disabled"` or use `--provenance=disabled`.

If HEAD carries only `1.0.3` and a job requests `1.0.9`, conflict checking stops the job before it can
publish under a tag it never created. To keep the warning and skip, set `"failOnTagConflict": false` or
`--fail-on-tag-conflict=false` and allow warnings. Provenance must still match or be explicitly disabled.
A wrong branch can still skip successfully. Check the tagging outcome before
publishing and confirm the remote tag after a push failure.

## Tagger — choose which tags leave your checkout

Suppose your checkout has an unpublished tag for a local experiment. Preview a new release on an eligible
untagged commit with a configured Git push destination. Substitute the version you intend to release.
If you require provenance, keep the
matching [calculation record](../../tools/tagger-guide/src/commonMain/resources/help/tagger-guide.md#verify-the-commit-before-tagging)
with the checkout even for a preview.

```shell
tagger tag --version 1.2.1 --push-scope=requested --dry-run=true
```

Check that the preview says `Would push only refs/tags/1.2.1`. Check your Git push destination separately.
The dry run leaves the receiver untouched. If you depend on publishing other tags in the same push,
choose `all` explicitly. Scope leaves Git's choice of destination intact.

| Where you configure Tagger | Try the new behavior                    | Keep the old behavior             |
|----------------------------|-----------------------------------------|-----------------------------------|
| CLI                        | `--push-scope=requested`                | `--push-scope=all`                |
| Action input               | `push-scope: requested`                 | `push-scope: all`                 |
| Gradle                     | `tagger { pushScope.set("requested") }` | `tagger { pushScope.set("all") }` |
| Field in `.tagger`         | `"pushScope": "requested"`              | `"pushScope": "all"`              |

## Digger — check the release boundaries

A missing local tag can put commits in the wrong release. Choose the remote that publishes your releases
and make sure CI can read it without prompting. Replace `origin` below if necessary.

```shell
git remote -v
digger current-contribution-data . --format=json --require-fresh-tags --tag-remote=origin
digger all-contribution-data . --format=json --require-fresh-tags --tag-remote=origin
```

The compact `digger release .` command uses the same verification settings, including when you select a tag.
A mismatch or an unreachable publisher stops
the report. Resolve the discrepancy before using the result. Discard output left by earlier Gradle runs.
Matching tags alone cannot fill in missing commit history in a shallow clone.

To apply the same policy to all three commands and the Gradle tasks, merge these fields into `.digger`.

```json
{
  "requireFreshTags": true,
  "tagRemote": "origin"
}
```

For Gradle alone, use `digger { requireFreshTags.set(true); tagRemote.set("origin") }` and run
`./gradlew currentContributionData allContributionData`. The compact `diggerRelease` task uses the same policy.
For deliberately offline reports, use
`--no-require-fresh-tags`, set the file value to `false`, or use `digger { requireFreshTags.set(false) }`.
See the [Digger guide](../../tools/digger-guide/src/commonMain/resources/help/digger-guide.md) for recovery.

## Fingerprint — check what your release actually ships

The two settings answer different questions. Which projects contribute Maven files? Does the aggregate
digest use those files? Try both changes together if your production list excludes a BOM you publish.

For a composite, select the participating builds with `fingerprintConfig.includedBuilds` in the aggregating
root. In each publishing build, leave your production selection in place. This example tracks the root and
only the `api` subproject for production while including the `bom` and any other Maven publishers.

```kotlin
fingerprintConfig {
    includedProjects.set(setOf("api"))
    publicationProjects.set(emptySet())
}
```

If only some publishers ship, list them explicitly with `publicationProjects.set(setOf("api", "bom"))`.
To keep following production, use `publicationProjects.set(includedProjects)`. With Isolated Projects,
apply the plugin in every selected subproject.

In the aggregating root, connect the standard inventory producer.

```kotlin
tasks.aggregateFingerprints {
    publicationManifest.set(tasks.generatePublicationFingerprints.flatMap { it.manifest })
}
```

1. Run `./gradlew aggregateFingerprints -Pversion=1.2.3` using your comparison version and consistent target settings.
2. [Audit publication coverage](../../tools/fingerprint-plugin/README.md#audit-maven-publication-coverage).
   Confirm the BOM appears in the Maven inventory and stays outside the production list.
3. Change only a published BOM constraint and repeat at the same version. The aggregate digest should change.
   Undo the trial edit before releasing.

To keep production-only aggregation, remove any explicit manifest assignment and use
`tasks.aggregateFingerprints { publicationManifest.unsetConvention() }`. A custom manifest assignment takes
precedence over the convention. Keep its producer wiring and check that the audited file is the one consumed.

Even an empty Maven inventory changes a production-only digest. Changing plugin versions can also change the
digest. Keep `-PtaggerForceSnapshot=false` while establishing a fresh trusted stable baseline. Only let a match
force a snapshot after checking coverage and comparing like inputs. See the
[composite build example](../../tools/fingerprint-plugin/README.md#cover-a-bom-outside-the-production-list).

### If you use selective publication

Pass `-PstrictSelectiveInputs=true` to both planning and staging. Changes to covered resources and templates
after planning stop staging before upload. Replan after an edit or a mode change. Declare custom files Gradle
cannot discover with `extra["selectivePublicationInputs"] = files("schema.json")` on the producer.
If you control these inputs separately, pass `-PstrictSelectiveInputs=false` consistently.
The [selective publication guide](../fingerprint-plugin-bom.md#6-plan-and-stage-a-selective-update-locally)
describes coverage limits. Ordinary publication does not enable selective staging.

## Certifier — verify the installed certificate

Use one approved PEM or DER certificate or a supported single-certificate PKCS#7 container.
Follow the [Certifier installation instructions](../../tools/certifier-plugin/README.md) to check the
target JDK and alias before enabling `tasks.installCert { verifyInstallation.set(true) }`.
An identical repeat succeeds. A different certificate at the alias fails and leaves the existing entry
in place. Resolve the conflict with the store owner. To keep legacy import behavior, set
`verifyInstallation.set(false)` explicitly.

## Replace APIs scheduled for removal

Rebuild compiled clients against v6 after migrating their source.

### Work Cards

Replace `--completion=git` with `--sort=entered` and `--completion=field:done` with `--sort=field:done`.
In `.work-cards`, replace `"completion": "git"` with `"sort": "entered"`. Remove the old key even when
passing `--sort` on the command line. In v6 the list command will stop and explain the migration if it
finds the old key. In Gradle, replace
`completion.set("git")` with `sort.set("entered")`. In Kotlin, use `layout.sortedWorkCards(selection, "entered")`
instead of passing `completion` to either listing function.

Suppose B entered the archive on January 10, A on January 12, and B was renamed on January 13.
Legacy Git ordering shows B first. Entry ordering shows A first because B stayed in the archive throughout.
The new sorts also date active cards. For archived cards only, run `work-cards list --status=archived --sort=entered`
or `./gradlew listWorkCards --card-status=archived --sort=entered`.

### Digger

Replace the Kotlin `Contribution.storyId` getter with `storyIds` for individual IDs.
`storyIds.ifEmpty { null }?.joinToString(", ")` reproduces the old display. The JSON field `storyId`
remains available. Readers of older reports should tolerate missing `previousTagName` and `previousTagCommit`.

### Tagger

Replace eager `version` assignments on the `tag` and `release` tasks with
`tagger { releaseVersion.set(providers.gradleProperty("candidate")) }` when you supply `-Pcandidate`.
For a task-specific override, use `versionProperty.set(provider)`. Set matching publication coordinates
before Gradle builds the task graph. The project version remains available as the default.

`TaggerExtension.core` stays available for low-level operations. For version queries, prefer
`tagger.lastVersionAndTag()` over `tagger.core.lastVersionAndTag()`.
