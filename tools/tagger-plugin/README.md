# Tagger

![GitHub tag (latest by date)](https://img.shields.io/github/v/tag/robertfmurdock/ze-great-tools?label=Release)

An opinionated plugin for automatic semantic versioning via git tags and information in commits.

This plugin is available on the Gradle Plugin Portal and on Maven Central.

## Setup

For the simplest use, add the tagger plugin to your Gradle root project as so:

```kotlin
plugins {
    id("com.zegreatrob.tools.tagger") version "1.0.0"
}

tagger {
    releaseBranch = "main"
}
```

## Query versions from a build script

Use `tagger.lastVersionAndTag()` to read the previous version and tag from the configured working directory.
It returns a pair or `null` when there is no previous version. Use `tagger.calculateVersion()` for the configured
calculation and handle its `VersionResult.Success` or `VersionResult.Failure`.

Replace `tagger.core.lastVersionAndTag()` with `tagger.lastVersionAndTag()` and remove the core function import.
The deprecated `core` getter exposes low-level Git operations and may be removed in the next major version.
For custom Git operations, manage your own Git client.

## Getting Help

For a comprehensive usage guide with best practices and workflow guidance:

```bash
./gradlew taggerGuide
```

This displays fit assessment, typical usage patterns, and recommendations for using the plugin effectively.

To see all available tasks:

```bash
./gradlew tasks --group versioning
./gradlew tasks --group help
```

## Tasks

Extension values can also come from `.tagger`, `.digger` (semver patterns only), or a shared
`.ze-great-tools`/`.zegreattools`/`.zgt` file in the project's `workingDirectory`; see the
[Tagger CLI configuration file docs](../../command-line-tools/tagger-cli/README.md#configuration-file) and the
[convention file schemas](../../docs/convention-file-schemas.md) for editor validation.

The tagger plugin adds a few tasks to your project.

### CalculateVersion

The `calculateVersion` task will generate a new version number based on all the commits since the last tag, and output
it.

For example:

```bash
./gradlew calculateVersion -q                                                                                                                

0.0.0
```

You can use the Gradle -q argument to suppress other output, and then consume output for use in versions.

For example, this will output the version to an environment variable:

```bash
export NEW_VERSION=$(./gradlew calculateVersion -q)
```

If you use GitHub, then there's a special argument that will automatically export it to a GitHub Actions environment
variable that will survive multiple tasks:

```bash
      - name: Generate Version 🧮
        run: ./gradlew calculateVersion -PexportToGithub=true --scan
      - name: Build 🔨
        run: ./gradlew release check -Pversion=${{ env.TAGGER_VERSION }} --scan
```

As you can see, this will export to a GitHub Actions environment variable called "TAGGER_VERSION", which can be used to
set the correct version number for subsequent builds.

By default, tagger will look for `[none]`, `[patch]`, `[minor]`, and `[major]` in commit subjects in order to determine
the correct next version.

If you'd like to change these tokens, you can configure whatever regex you like:

```kotlin
tagger {
    noneRegex.set(Regex(".*(nope).*"))
    patchRegex.set(Regex(".*(widdle).*"))
    minorRegex.set(Regex(".*(middle).*"))
    majorRegex.set(Regex(".*(big-boi).*"))
}
```

These patterns ignore case, whether they come from this block, a `.tagger` file, or a shared convention file, so
`middle` also matches `MIDDLE`. Wrap the part that must match exact case in `(?-i:...)`, for example
`Regex(".*(?-i:BIG-BOI).*")`.

By default, tagger will use a 'patch' version if it does not match any of the regexes. This behavior can be changed if
you prefer "none":

```kotlin
tagger {
    implicitPatch.set(false)
}
```

### Strict Mode (warningsAsErrors)

By default, tagger warnings (like using deprecated options or risky configurations) don't fail the build. Enable strict
mode to treat warnings as build failures:

```kotlin
tagger {
    warningsAsErrors.set(true)
}
```

This is useful in CI/CD pipelines where you want to enforce clean configuration and catch issues early. When enabled,
the `calculateVersion` task will fail if any warnings are detected.

Strict mode only controls warnings. Git operation failures while creating or pushing an annotated tag always fail the
`tag` task, regardless of the `warningsAsErrors` setting.

#### Keep in mind!

In order to correctly generate the version number, the local git repository must be able to see the last relevant tag.
This means a shallow git clone that only includes new commits will not be able to generate the correct version numbers.

With GitHub actions, this can be fixed by configuration of `checkout` action:

```yml
      - uses: actions/checkout@v3
        with:
          fetch-depth: 0
```

### Release

After a successful build, `release` creates an annotated tag and pushes **all local tags** by default.
Use `tagger { pushScope.set("requested") }` to push only the new tag. The extension inherits `pushScope`
from `.tagger` when unset. Use `all` to override a narrower setting. Git’s push configuration selects the
destination, which can differ from the tracking remote. A matching local tag skips the push, so confirm
delivery on the receiver.

Pass the calculated stable version to the build. When scheduled together, `tag` runs after `check`.
`release` depends on both `assemble` and `tag`. That alone does not order assembly before tagging.

Usage:

```bash
./gradlew release check -Pversion=${{ env.TAGGER_VERSION }} --scan
```

### Required GitHub assets

With GitHub releases enabled, Tagger checks configured paths before upload. By then it can already have pushed
the tag and created the release. The default creates a public release immediately. With `githubReleaseDraft`
enabled, `release` creates a draft, uploads the assets and runs `githubReleasePublish` automatically.

If all required files can be built before tagging, make validation a prerequisite of `tag`. For example, given
a task named `report` that produces `build/dist/report.txt`, configure the root build as follows.

```kotlin
val asset = layout.buildDirectory.file("dist/report.txt")
val report = tasks.named("report")

tagger {
    releaseBranch = "main"
    githubReleaseEnabled.set(true)
    githubReleaseDraft.set(true)
    githubReleaseAssets.from(files(asset).builtBy(report))
}

if (tagger.githubReleaseEnabled.get() && !version.toString().contains("SNAPSHOT")) {
    tasks.named("tag") { dependsOn(tasks.named("validateGithubReleaseAssets")) }
}
```

Use an explicit path for each required file. A file tree can omit a missing file. `builtBy` schedules the producer
even when you run `tag` directly. The dependency makes validation run and succeed before tagging. The guard avoids
adding producers to a standalone tag when GitHub releases are disabled or the version is a snapshot.
Validation checks existence only and runs once in the graph. Keep the files unchanged through upload, use unique
filenames and handle best-effort attachments separately.

Run `./gradlew calculateVersion` in a clean tracking checkout. For a stable result such as `1.0.1`, run
`./gradlew build -Pversion=1.0.1`, then `./gradlew release -Pversion=1.0.1` after the build succeeds.
If validation lists a missing path, Tagger has made no release writes with this setup. Fix the producer or its
inputs, calculate again and repeat the build and release with the resulting stable version.

#### When a producer needs the tag or draft

Move the dependency to the earliest step that can wait for **all** configured assets. An earlier dependency
would create a task cycle.

- If a producer requires the tag, replace `tasks.named("tag")` in the guard with `tasks.named("githubRelease")`.
  Keep the producer's dependency on `tag`. A missing file can leave a pushed tag, but no GitHub release.
- If a producer requires the draft, enable drafts and omit the guard block entirely. Have the producer depend
  on `githubRelease`. The built-in upload check can leave the tag and draft, but blocks upload and publication.

After a tag was pushed, a fresh calculation can return a snapshot. Verify the remote tag points to the intended
commit, check out that revision with its tags and inspect the release for that version. Restore the inputs and
rebuild the required files for that exact revision. For a missing release or a matching draft, resume the draft
workflow with `./gradlew githubReleasePublish -Pversion=1.0.1`, substituting the original tag. This runs the
GitHub tasks without replaying unrelated `release` finalizers. Tagger reuses the release and skips existing asset
names, so verify their contents before resuming. Stop on mismatched tags or assets. If the release is already
public, check whether uploads are allowed before using `githubReleaseUpload` with the original version.

### Supply Chain Security

Draft mode lets Tagger upload files before publication. It does not enable repository immutability settings.

For more information,
see [GitHub's Immutable Releases documentation](https://docs.github.com/en/code-security/concepts/supply-chain-security/immutable-releases).

Naturally, all the operations involving git and GitHub will require appropriate permissions to be provided.

Tagger use the repository's git settings, so be sure to configure the username and email, and that the repository has
sufficient permissions to push tags.

```bash
git config user.name "bot"
git config user.email "bot@your-company.io"

./gradlew release -Pversion=${{ env.TAGGER_VERSION }}
```

Publishing a github-release will require the GH_TOKEN environment variable to be set as well. See:

```yml
jobs:
  build:
    runs-on: ubuntu-latest
    env:
      GH_TOKEN: ${{ secrets.GITHUB_TOKEN }}
```

## FAQ

### Why two steps?

Every version of this tool I tried with a one-step process ended up
violating [Gradle's configuration cache](https://docs.gradle.org/current/userguide/configuration_cache.html) in regular
use. Since local development builds should take priority, I decided on trading slightly more complicated build-server
setup (aka, calculateVersion then release) for being able to use the configuration cache all the time.

That said, its entirely possible there's a way to do it I didn't find! Open to suggestions and pull requests.
