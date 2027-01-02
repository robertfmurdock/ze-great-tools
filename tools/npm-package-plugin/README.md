# Compare npm packages in Gradle

Use `com.zegreatrob.tools.npm-package` to compare two local npm tarballs or generate a stable input for a release
fingerprint. The task reads the archives directly. It never runs package scripts, fetches a baseline or uploads a
package.

## Compare two archives

Apply the plugin from an included Tools build or specify its published version when available.

```kotlin
plugins {
    id("com.zegreatrob.tools.npm-package")
}

tasks.compareNpmPackages {
    candidate.set(layout.projectDirectory.file("current.tgz"))
    baseline.set(layout.projectDirectory.file("prior.tgz"))
}
```

Run `./gradlew compareNpmPackages`. A successful comparison can report differences. Read `build/npm/changes.json` for a
sorted array of added, removed and modified paths relative to the package root. An empty array means the packages match.
Omitting the baseline writes JSON `null` for changes.

For a Gradle archive producer, set `candidate` from its output provider so Gradle schedules the producer. Each
gzip-compressed tarball must contain a regular `package/package.json` with a JSON object. Use regular files and
directories. Links, duplicate files and conflicting paths fail the comparison.

## Choose what counts

The manifest records each file's path, execute permissions and SHA-256 digest. Changing any owner, group or other
execute bit in the tarball counts, even when the owner can still run the file. Read and write permissions, archive
order, timestamps and ownership have no effect. The root package.json is hashed as structured JSON with sorted object
keys. Array order and nested
versions count. The task always ignores the top-level version. To also ignore development dependencies, add the
following setting.

```kotlin
tasks.compareNpmPackages {
    excludedFields.add("devDependencies")
}
```

## Use the manifest with Fingerprint

With the Fingerprint plugin applied, connect the output directly.

```kotlin
tasks.generateFingerprint {
    sources.from(tasks.compareNpmPackages.flatMap { it.manifest })
}
```

The default output is `build/npm/manifest.json`. Include only the manifest for this package if version-only changes
should leave its fingerprint unchanged. Including the raw tarball as well will count changes to the archive bytes.

A matching manifest says nothing about delivery. Keep the exact verified archive for publication and check the
registry's integrity value separately on retry.

## Compare with the npm registry

Keep the local manifest in the release decision. Once you have a stable release version and a checked tarball, use this
separate read-only task to see which version would be selected.

```kotlin
version = "1.3.0"
tasks.compareNpmPackages {
    candidate.set(layout.projectDirectory.file("current.tgz"))
}
tasks.comparePublishedNpmPackage {
    packageName.set("@tools/cli")
}
```

Run `./gradlew comparePublishedNpmPackage`. The task uses the local candidate and metadata exclusions. It requires the
candidate's name and version to match the expected package name and project version. It resolves `latest` once, fetches
that exact version, verifies the tarball's SHA-512 integrity and checks its identity. Both versions must have three
numeric parts.

Read `build/npm/comparison.json` only after the task succeeds. A version-only change retains the baseline.

```json
{"packageName":"@tools/cli","baseline":"1.2.3","selected":"1.2.3","changes":[]}
```

A changed package selects the newer candidate and reports the changed paths. A missing baseline, registry error,
integrity conflict or changed package without a newer version stops comparison. The task makes no uploads. Its selection
does not prove that npm accepted a package.

The default is the public npm registry. To read from another HTTPS origin, set `registry` on
`comparePublishedNpmPackage`. The task requires same-origin tarballs, sends no credentials and follows no redirects.

## Deliver a checked package

Use the public npm registry from trusted publishing CI with provenance enabled. Your verification step must record the
SHA-256 of the exact tarball it checked. Keep that value with the approved release. Never recompute approval from an
untrusted download.

For a fresh release, use the configuration above and explicitly request publication of changes.

```sh
./gradlew deliverNpmPackage --approved-sha256="$APPROVED_SHA256" --operation=CHANGES
```

A matching exact target finishes without another submission, even when latest moved. Otherwise, identical contents at
latest retain that version. A changed package must have a newer version. Use `--operation=FIRST` only to authorize a
first publication. Both the package and the exact version must be absent before that upload.

On success, read the actual retained or accepted version from `build/npm/delivered-version.txt`. A failed upload may
have reached npm. Verify the exact target without authorizing another submission.

```sh
./gradlew deliverNpmPackage --approved-sha256="$APPROVED_SHA256"
```

If the registry still reports absence, investigate the original attempt before authorizing any further write. The task
uses the npm CLI in an isolated directory with project, user and global npm configuration excluded. It disables package
scripts and requires public access and provenance. Private packages are rejected. The only accepted publishConfig is an
explicit public access declaration with no additional keys.

### An existing release plan

If a cross-platform plan already selected the versions to publish, pass its approved targets together from your Gradle
task action. The API checks every target before it submits any files. It never substitutes latest for an approved
origin.

```kotlin
val selected = listOf(ApprovedNpmPackage("@tools/cli", version, tarball, approvedSha256))
val actual = deliverApprovedNpmPackages(selected)
```

Import these functions and `ApprovedNpmPackage` from `com.zegreatrob.tools.npm`. Use
`recoverApprovedNpmPackages(selected)` to verify an interrupted batch or retained origins. Only after confirming the
original attempt can safely be retried, pass the exact missing targets as the second argument, for example
`setOf("@tools/cli@1.3.0")`. Missing targets without clearance block the entire batch. Both operations return a map of
package names to verified versions. Use the single-package task for first publication.
