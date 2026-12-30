# Tagger

![GitHub tag (latest by date)](https://img.shields.io/github/v/tag/robertfmurdock/ze-great-tools?label=Release)

An opinionated plugin for automatic semantic versioning via git tags and information in commits.

This plugin is available on the Gradle Plugin Portal and on Maven Central.

## Setup

Apply Tagger in your root `build.gradle.kts` and set the branch you release from.

```kotlin
plugins {
    id("com.zegreatrob.tools.tagger") version "5.11.0"
}

tagger {
    releaseBranch = "main"
}
```

## Give agents the Tagger skill

Run `./gradlew showTaggerSkill -q --console=plain` to preview instructions for explaining
the next version and snapshot reasons. Use the
[project skill installer](../../README.md#install-project-skills-with-gradle) to share them.
Ask for the next version in a fresh session. The answer should come from `calculateVersion`
without running a release task.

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

In GitHub Actions, `-PexportToGithub=true` makes `TAGGER_VERSION` available to later steps in the same job.

```yaml
- name: Calculate version
  run: ./gradlew calculateVersion -PexportToGithub=true
- name: Check and release
  run: ./gradlew release check -Pversion="$TAGGER_VERSION"
```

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

On a 5.x plugin supporting all three settings, choose the release policies explicitly before enabling strict mode.
Omitting provenance warns during calculation and tagging. Omitting push scope or conflict checking warns during
tagging. Set `provenance` and `failOnTagConflict` before any build logic reads or finalizes them.
A later override leaves the warning in place. Prefer the plugin's existing task bindings. If you wire
one task directly to the extension while the other inherits the same default, Tagger may only report
the inherited read. Strict mode turns each warning into a build failure.
This example opts into the v6 defaults.

```kotlin
tagger {
    provenance.set("required")
    pushScope.set("requested")
    failOnTagConflict.set(true)
    warningsAsErrors.set(true)
}
```

This is useful in CI/CD pipelines where you want to enforce clean configuration and catch issues early. When enabled,
the `calculateVersion` task will fail if any warnings are detected, and the `tag` task fails on any configuration
warning before creating or pushing a tag. Each warning explains how to resolve it.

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
The setup example uses 5.11.0, which lacks `pushScope`. On versions that support it, use
`tagger { pushScope.set("requested") }` to push only the new tag. The extension inherits `pushScope`
from `.tagger` when unset. Use `all` to override a narrower setting. Git’s push configuration selects the
destination, which can differ from the tracking remote. A matching local tag skips the push, so confirm
delivery on the receiver.

On a plugin version supporting conflict checks, use `tagger { failOnTagConflict.set(true) }` to fail
`tag` if HEAD has another tag and lacks the requested release tag. The failure names both tags, even
when warnings are allowed or the branch is wrong. A wrong branch alone still follows `warningsAsErrors`.
Snapshot builds still skip the task. Use `false` to override `"failOnTagConflict": true` in `.tagger`
or a shared settings file. The default is off.

With required provenance, keep the calculation record with the build. Restore it on the tagging runner at
`tagger.provenanceFile` and use the tested commit. For independently supplied versions set
`tagger.provenance.set("disabled")` explicitly.

Migrate eager `tag` and `release` task `version` assignments before v6. Set
`tagger { releaseVersion.set(providers.gradleProperty("candidate")) }` for both tasks or set
`versionProperty` on an individual task. The values must agree when Gradle builds the release graph.
Publication coordinates still follow your build configuration.

Pass the calculated stable version to the build. When scheduled together, `tag` runs after `check`.
`release` depends on both `assemble` and `tag`. That alone does not order assembly before tagging.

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

### Verify and resume a GitHub draft

Use this opt-in with a Tagger build containing `verifyGithubRelease`. Keep the original version,
approved commit SHA, exact files and attempt file in protected storage. Give one job at a time
write access. Check approval and pause policy before **each** run. Tagger checks file identity.
Your release process still owns approval and signature verification.

For an already pushed tag, use a separate Gradle build with an empty `settings.gradle.kts` and only
the Tagger plugin. Set `GH_REPO=OWNER/REPO` for GitHub.com and authenticate `gh` as in
[Release permissions](#release-permissions). Use a CLI with `gh api --paginate --slurp` and
`gh release view --json databaseId`. Restore the four files under `assets/` and configure the
build as follows after the plugins block.

```kotlin
tagger {
    githubReleaseEnabled.set(true)
    githubReleaseDraft.set(true)
    githubReleaseAssets.from(
        "assets/aggregate-fingerprint.txt", "assets/aggregate-fingerprint-manifest.log",
        "assets/release.record", "assets/delivery.tsv"
    )
    verifyGithubRelease(
        expectedSha = providers.environmentVariable("APPROVED_COMMIT").get(),
        attempt = file("attempt.json"),
        resume = providers.environmentVariable("RESUME_DRAFT").get().toBooleanStrict()
    )
}
```

Set `APPROVED_COMMIT` to the full lowercase commit SHA from the approved attempt. Use the
original version in place of `1.0.1`. Keep the working files unchanged during the run.
Arrange durable storage for `attempt.json` even if the first command fails.

```bash
RESUME_DRAFT=false ./gradlew githubReleasePublish -Pversion=1.0.1 -x tag
```

This creates or finds the draft and saves the repository, release ID, tag, commit and SHA-256
hashes before the first transfer. On a fresh runner restore the same build, files, environment
and `attempt.json`. To skip tag and draft creation and retry only missing transfers, run

```bash
RESUME_DRAFT=true ./gradlew githubReleasePublish -Pversion=1.0.1
```

Use distinct, nonempty files with names containing only letters, digits, dots, underscores
and hyphens. Supply the complete asset set. Tagger checks all pages, uploaded state and
downloaded bytes before promotion and again after the edit, even if the reply was lost.
It leaves conflicting assets untouched. On a mismatch, missing attempt or incomplete published
release, stop and investigate. Never regenerate the attempt to bypass a conflict. Only pass
the release to readers after verified publication succeeds.

For release consumers that rely on GitHub's asset digests, add `requireGithubAssetDigests.set(true)`
in the same `tagger` block. Each uploaded asset must also have a matching `sha256:` digest
in the listing. The default checks downloaded bytes alone.

To supply notes with verified promotion, set `verifiedGithubReleaseNotes` to a string or a
Gradle provider of the Markdown text. Tagger saves its digest with the attempt and sends
the body in the same request that publishes the draft. Keep the exact text and digest policy
on retries. A changed note fails the attempt check. Tagger checks the published body even
if the promotion response was lost. Omit the setting to keep the draft's existing notes.

### Supply Chain Security

Draft mode lets Tagger upload files before publication. It does not enable repository immutability settings.

For more information,
see [GitHub's Immutable Releases documentation](https://docs.github.com/en/code-security/concepts/supply-chain-security/immutable-releases).

### Release permissions

Tagger uses Git’s configured name and email for annotated tags. If your release job has no Git identity,
set one in the checkout before tagging.

```bash
git config user.name "bot"
git config user.email "bot@your-company.io"
```

The Git credentials must allow tag pushes to the destination repository. For GitHub releases, authenticate
the GitHub CLI with an account or token that can create releases and upload assets. In GitHub Actions,
pass the job token to the release step through `GH_TOKEN`.

```yaml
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
