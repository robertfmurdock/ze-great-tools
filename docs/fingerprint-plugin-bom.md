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
