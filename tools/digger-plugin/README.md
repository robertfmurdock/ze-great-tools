# Digger

![GitHub tag (latest by date)](https://img.shields.io/github/v/tag/robertfmurdock/ze-great-tools?label=Release)
[![Gradle Plugin Portal](https://img.shields.io/gradle-plugin-portal/v/com.zegreatrob.tools.digger?label=Digger%20Plugin)](https://plugins.gradle.org/plugin/com.zegreatrob.tools.digger)

A plugin for extracting 'contribution data' from git repositories into JSON files.

## Setup

For the defaults described here, replace `<version>` with a published 6.x version of Digger.

```kotlin
plugins {
    id("com.zegreatrob.tools.digger") version "<version>"
}

```

Both reports now divide credit at matching lightweight and annotated tags by default.
Use `digger { annotatedTagsOnly.set(true) }` to count only annotated releases.
Setting the property to `false` includes lightweight tags even when the target repository's `.digger`
sets `annotatedTagsOnly` to `true`.

Contribution tasks, extension methods and `diggerRelease` verify release tags against the publisher by default.
Configure noninteractive credentials. With multiple Git remotes, select the trusted publisher with
`digger { tagRemote.set("origin") }`.
The publisher query times out after 30 seconds. A failed check stops the report before output or export.
For a local report, set `digger { requireFreshTags.set(false) }`. Set it to `true` to override a local-only file
setting.

To make any warning fail the report, set `digger { warningsAsErrors.set(true) }` or `"warningsAsErrors": true` in
`.digger`. The extension overrides the file. Each warning is still logged, then the task fails before writing or
exporting credits.

## Give agents the Digger skill

Run `./gradlew showDiggerSkill -q --console=plain` to preview instructions for identifying
contributors and story IDs at a release or since the last tag. Use the
[project skill installer](../../README.md#install-project-skills-with-gradle) to share them.
After installation, ask for credit on a specific earlier release and check that the answer
excludes later commits.

## Read and write contributions in Kotlin

The `com.zegreatrob.tools:digger-json` library supports Kotlin/JVM and Kotlin/JS consumers of contribution files.
Use the same release version as Digger. The supported API covers `ContributionParser.parseContribution`
(a nullable result), `parseContributions` (a list), the `Contribution` model from `digger-model` and the
`toJsonString()` extensions on a contribution and an iterable of contributions.

```kotlin
import com.zegreatrob.tools.digger.json.ContributionParser
import com.zegreatrob.tools.digger.json.toJsonString

fun keepTaggedContributions(fileContents: String): String =
    ContributionParser.parseContributions(fileContents)
        .filter { it.tagName != null }
        .toJsonString()
```

Pass the contents of a Gradle output file directly. For CLI output with `--format=json`, extract the
[`data` payload](../../docs/cli-json-schemas.md#digger-cli) first. Use `storyIds` for ordered IDs.
The parser also reads older files containing only `storyId`. Kotlin callers upgrading to v6 must replace
`Contribution.storyId` with `storyIds` and recompile. Use `storyIds.ifEmpty { null }?.joinToString(", ")`
to reproduce the previous display value.

The Gradle extension returns the same model from `currentContributionData()` and `allContributionData()`.
Configuration codecs, Git traversal and commit parsing are implementation details.

## Getting Help

For a comprehensive usage guide with prerequisites, best practices, and workflow guidance:

```bash
./gradlew diggerGuide
```

This displays fit assessment, prerequisites, and recommendations for using the plugin effectively.

To see all available tasks:

```bash
./gradlew tasks --group analysis
./gradlew tasks --group help
```

## Tasks

Patterns and the label can also be set in a `.digger` file or a shared `.ze-great-tools`/`.zegreattools`/`.zgt` file
in the project's `workingDirectory`; see the
[Digger Guide](../digger-guide/src/commonMain/resources/help/digger-guide.md) for precedence, and the
[convention file schemas](../../docs/convention-file-schemas.md) for editor validation.

### Read one release

```shell
./gradlew diggerRelease --tag=5.11.2 --only=authors -q --console=plain
./gradlew diggerRelease --tag=5.11.2 --only=stories -q --console=plain
./gradlew diggerRelease --include-commit-ids -q --console=plain
```

The task prints JSON directly. Replace the tag with the exact release name from your full history.
Use `--only=summary` for the whole contribution. Omit the selector to query the current contribution.
The task uses `releaseTag` and `releaseOnly` from `.digger` when the corresponding options are absent.
The authors and stories projections return just one list with its boundaries. Only the summary is a
complete `Contribution` suitable for `ContributionParser`.

For all three reports, `--include-commit-ids` adds full IDs in Git log order to summaries. Set
`digger { includeCommitIds.set(true) }` for the tasks and extension methods, or set `includeCommitIds`
in `.digger`. Task options take precedence over extension settings, then the file. The default is false.

Each summary identifies the excluded release with `previousTagName` and `previousTagCommit` when
available. Both properties are null for old files and windows without a previous release. The
first included commit can predate that release on a merged branch.

### CurrentContributionData

The `currentContributionData` task will collect the most recent contribution to the repository.

The most recent contribution is calculated by looking for the most recent, non-HEAD tag, and then including every commit
after that until the current HEAD.

#### Output

The contribution data JSON is created at `./build/digger/current.json`.

It will include all fields
listed [here](../digger-json/src/commonMain/kotlin/com/zegreatrob/tools/digger/json/ContributionDataJson.kt).

Any "Instant" in the specification is an ISO 8601 date-time. Any Duration is an ISO 8601 duration.

### AllContributionData

The `allContributionData` task will collect all the contributions in the git repository.

This is calculated by subdividing the repository by its tags, and each section becomes a contribution.

#### Output

The contribution data JSON is created at `./build/digger/all.json`, as a JSON array.

It will include all fields
listed [here](../digger-json/src/commonMain/kotlin/com/zegreatrob/tools/digger/json/ContributionDataJson.kt).

Any "Instant" in the specification is an ISO 8601 date-time. Any Duration is an ISO 8601 duration.

## Fields of Interest

### Authors

This will include all authors listed on the commit, including committer, author, and co-authors.

### Story ID

By default, this is parsed out of the commit subject (its first line) by looking for square bracketed text that does
not match semver. A replaced `storyIdRegex` reads the whole message. Every match counts: a contribution lists its story
IDs in `storyIds`, in order of first appearance starting from its oldest commit, and `storyId` joins them with `, `.

eg:
commit message: `[Cowdog-42] [patch] [Cowdog-7] I did that thing`
produces: { storyIds: ["Cowdog-42", "Cowdog-7"], storyId: "Cowdog-42, Cowdog-7" }

### Semver

This is parsed out of the commit subject (its first line) by looking for the strings "[major]", "[minor]", "[patch]", or
"[none]". Markers in the commit body do not affect semver.

eg:
commit message: `[Cowdog-42] [patch] I did that thing`
produces: { semver: "Patch" }

### Label

All contributions from one repository will share the same label. By default, this will be the Gradle project's name.

This can be overridden at plugin configuration time:

```kts
digger {
    label.set("SomethingMoreExciting")
}
```

### Ease

This is parsed out of the commit message by looking for a number between one and five, wrapped in dashes.

This field is inspired by https://www.scrumexpert.com/knowledge/measuring-joy-for-software-developers/

eg:
commit message: `-3- I did that thing`
produces: { ease: 3 }
