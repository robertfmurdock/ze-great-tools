# Deliverer

Use `previewDelivery` to review Maven versions and reasons without writing to a repository.
Use `stageDelivery` to prepare a local Maven repository. Your release process controls
signing, approval, tagging and registry access.

## Start with one version

Apply the plugin to the project that coordinates publication. Declare the Maven publications first.

```kotlin
plugins {
    `java-library`
    `maven-publish`
    id("com.zegreatrob.tools.deliverer") version "<version>"
}

group = "example"
publishing.publications.create<MavenPublication>("library") {
    artifactId = "api"
    from(components["java"])
}
deliverer {
    candidateVersion.set(providers.gradleProperty("releaseVersion"))
    repository.set(layout.buildDirectory.dir("trial"))
    mavenPublications()
}
```

Run `./gradlew previewDelivery -PreleaseVersion=2`. Each row of `build/deliverer/plan.tsv`
gives the coordinate, version, action and reason separated by tabs.
Run `./gradlew stageDelivery -PreleaseVersion=2` with the same inputs to stage the files.
For preview alone, replace `mavenPublications()` with `publication("example:api")` and omit the repository.
A custom uploader can read the plan.

## Retain unchanged versions

Add these lines before `mavenPublications()` for a build with an API and a BOM.
Pass the configured producer projects to `mavenPublications(project(":api"), project(":bom"))`.
The second argument to `publication` names a managed reference. Declare only references that
follow the assignment. Leave intentional pins out.

```kotlin
publication("example:api")
publication("example:bom", "example:api")
selective("base", "head", "jvm", file("previous.tsv"), file("comparison.tsv"))
```

Supply trusted baseline and revision identities in place of `base` and `head`. Use the same
scope for both measurements. Save the following files as UTF-8 with literal tabs.
The previous record gives the original version of each coordinate.

```text
release-v1	base
example:api	1
example:bom	1
```

The comparison accounts for each coordinate exactly once. A changed row needs a reason.

```text
comparison-v1	base	head	jvm
example:api	changed	files jar
example:bom	unchanged
```

After `mavenPublications()`, use the assigned versions for managed constraints.
For example, in a build with the Java Platform plugin and the publications above,
import `com.zegreatrob.tools.publicationDependency` and declare
`dependencies.constraints.add("api", project.publicationDependency("example:api"))`
in the BOM project. Declare this before Gradle generates the POM and module metadata.

Both advance because the BOM must request the new API. The file workflow requires a stable
inventory and the original retained files in the repository. A failed comparison stops planning.
Choose uniform publication explicitly for a confirmed first release.

## Replace either input

- With [Tagger](../tagger-plugin/README.md), use `candidateVersion.set(fromTagger())` in a step
  that receives `TAGGER_VERSION` from an earlier `calculateVersion -PexportToGithub=true` step.
- With [Fingerprint](../fingerprint-plugin/README.md), replace `file("comparison.tsv")` with
  `fromFingerprint(file("before.tsv"), file("after.tsv"))`. Save the outputs of
  `generatePublicationFingerprints` at the same comparison version and target selection.
  The caller binds those files to the trusted revisions. The manifests contain no commit identity.
- Combine both substitutions to use both tools. Applying a companion alone selects no policy.

## Migrate a release

Existing Fingerprint builds can keep their imports, task names and saved files on 6.x.
Add Deliverer at the same version to opt into the new DSL. Keep Fingerprint on projects that
produce manifests. The [composite release guide](../../docs/fingerprint-plugin-bom.md)
shows the signed release, recovery and delivery tasks. Keep the original records and signed
files when resuming an attempt. A retained version may still need its first delivery.

For an existing GitHub archive integration, continue using `archivePublication`,
`applyVerifiedArchivePublication` and `PublishedDelivery` from the Deliverer classpath.
Check delivery history separately for Central and the Plugin Portal. Reconcile a pending
attempt with the destination before authorizing a retry. Local staging establishes no
registry acceptance.

For a protected attempt approved before the split, use the original checkout, runtime,
keyring and approved files. Supply `-PrecoveryFingerprintJar=/absolute/path/to/original.jar`
to both `restoreSelectiveAttempt` and the approved release or resume command. Use the exact
Fingerprint code source loaded by Gradle for that approval, which may be an instrumented
JAR. Deliverer hashes the file without loading it. A mismatch stops recovery.
Keep the original build available if you cannot supply that file.

The [Tools build](../../build.gradle.kts) calls `deliverer.githubArchive` with its repository,
publication policy, sources and accompanying files. Set `PREVIOUS_VERSION`, `PREVIOUS_COMMIT`
and `PREVIOUS_ASSETS` from the verified comparison. For a confirmed first release set only
`PUBLICATION_ABSENCE=first-release`. Keep the independent plugin decision in the callback.
This convention registers the same `planPublication` and verification tasks as
`archivePublication`. Choose one registration.
