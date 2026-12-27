# Compare npm packages in Gradle

Use `com.zegreatrob.tools.npm-package` to compare two local npm tarballs or generate a stable input for a release fingerprint. The task reads the archives directly. It never runs package scripts, fetches a baseline or uploads a package.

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

Run `./gradlew compareNpmPackages`. A successful comparison can report differences. Read `build/npm/changes.json` for a sorted array of added, removed and modified paths relative to the package root. An empty array means the packages match. Omitting the baseline writes JSON `null` for changes.

For a Gradle archive producer, set `candidate` from its output provider so Gradle schedules the producer. Each gzip-compressed tarball must contain a regular `package/package.json` with a JSON object. Use regular files and directories. Links, duplicate files and conflicting paths fail the comparison.

## Choose what counts

The manifest records each file's path, executable status and SHA-256 digest. Archive order, timestamps and ownership have no effect. The root package.json is hashed as structured JSON with sorted object keys. Array order and nested versions count. The task always ignores the top-level version. To also ignore development dependencies, add the following setting.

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

The default output is `build/npm/manifest.json`. Include only the manifest for this package if version-only changes should leave its fingerprint unchanged. Including the raw tarball as well will count changes to the archive bytes.

A matching manifest says nothing about delivery. Keep the exact verified archive for publication and check the registry's integrity value separately on retry.
