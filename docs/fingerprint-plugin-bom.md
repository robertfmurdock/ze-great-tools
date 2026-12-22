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
per project. Reserve the name `plan` for the assignment file. Use Gradle's default project layout, publication descriptor locations and build directories.
Use the same targets and reproducible checkout paths for each comparison. Kotlin archives can embed
absolute source paths. A path change can legitimately change many fingerprints.

Apply `com.zegreatrob.tools.fingerprint` to the composite root and both included roots. In each
included root set `fingerprintConfig.publicationProjects` explicitly. For example, select
`setOf("action", "action-async", "action-annotation", "action-processor", "action-mint-bom")` in
`libraries` and `setOf("action-mint-plugin")` in `plugins`. Include the marker. Use project constraints
such as `api(project(":action-processor"))` in the platform. Add the local Maven repository to the
plugin build's dependency repositories so it can resolve the platform.

Start with a trusted uniform release staged in `repo/` beside the checkout. Save each included build's
`build/publication-fingerprints.tsv` from that release as `previous/libraries.tsv` and
`previous/plugins.tsv` beside the checkout. In the composite root add this configuration.

```kotlin
import com.zegreatrob.tools.planSelectivePublication

// After plugins
planSelectivePublication(
    listOf("libraries", "plugins"),
    file("../previous"),
    file("../repo"),
    uniformVersion = providers.gradleProperty("uniform").orNull,
)
```

In both included roots, after setting ordinary version defaults and before configuring producers,
add the following. Keep subprojects from overriding assigned versions.

```kotlin
import com.zegreatrob.tools.stageSelectivePublication

// After plugins and version defaults
val assignments = if (providers.gradleProperty("stage").isPresent)
    stageSelectivePublication(file("../build/selective"), file("../../repo"))
else null
```

In the plugin build root, pass the assigned version to the convention that supplies the single
`bom` value in step 2. For example, set `extra["platformVersion"]` to
`assignments?.getValue("com.zegreatrob.testmints:action-mint-bom") ?: version.toString()`.
Read `rootProject.extra["platformVersion"]` in that convention. Keep the existing fallback if
ordinary builds obtain the platform version another way.

Run from the composite root with the original comparison version. Use a fresh candidate and keep
the source, settings and records fixed through staging. Start with an empty `build/selective/`.
Stop on any failure. A failed prerequisite can leave an older plan in place. If staging fails after
writing files, restore the original repository before retrying.

```shell
./gradlew --no-configuration-cache -Pversion=1.2.3 -Puniform=1.2.3 planSelectivePublication --candidate=1.2.4
```

Review `build/selective/plan.tsv`. Each row identifies the coordinate, assigned version, action,
reason and producer. The planner follows published dependencies, constraints and multiplatform links
back to dependents. It checks retained files in the local repository. Missing inventory members in
both snapshots can look like external dependencies, so check coverage first.

Run these separate builds in order. The plan must exist before version selection, and the platform
must be available before the plugin resolves it. Use only these staging tasks with `-Pstage`.

```shell
./gradlew --no-configuration-cache -Pversion=1.2.3 -Pstage :libraries:stageSelectivePublication
./gradlew --no-configuration-cache -Pversion=1.2.3 -Pstage :plugins:stageSelectivePublication
```

Each staging task checks that the planned files exist and that internal references use the assigned
versions. A missing dependency declaration still needs the discovery check in step 5.

After the independent checks in step 5, replace `previous/` with the whole `build/selective/`
directory. The inventories describe comparison bytes at 1.2.3. The plan records delivered versions.
For the next run omit `-Puniform`, keep `-Pversion=1.2.3` and offer `--candidate=1.2.5`.
Unchanged inputs retain every assignment and the same staging commands select no publications.
Keep the records and repository together across checkouts. This workflow leaves hosted publication,
signing and release approval with the owner.
