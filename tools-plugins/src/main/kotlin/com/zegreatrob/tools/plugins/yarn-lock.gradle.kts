package com.zegreatrob.tools.plugins

import org.jetbrains.kotlin.gradle.targets.js.npm.tasks.RootPackageJsonTask
import org.jetbrains.kotlin.gradle.targets.js.yarn.YarnPlugin
import org.jetbrains.kotlin.gradle.targets.js.yarn.YarnRootEnvSpec
import org.jetbrains.kotlin.gradle.targets.js.yarn.YarnRootExtension

plugins.withType<YarnPlugin> {
    // Mocha 12 breaks Kotlin's test reporter. Keep these scoped to Mocha's tree
    // until Kotlin's bundled runner resolves patched dependencies itself.
    extensions.getByType<YarnRootExtension>().apply {
        resolution("**/mocha/serialize-javascript", "^7.1.3")
        resolution("**/mocha/diff", "^8.0.3")
        resolution("**/mocha/glob", "^14.0.6")
        resolution("**/mocha/minimatch", "^11.0.8")
    }

    val resolutions = extensions.getByType<YarnRootEnvSpec>().resolutions.map { entries ->
        entries.map { "${it.path} include=${it.includedVersions} exclude=${it.excludedVersions}" }
    }
    tasks.withType<RootPackageJsonTask>().configureEach {
        inputs.property("yarnResolutions", resolutions)
    }
}

// Apply to the root project of a build that uses Kotlin/JS.
// Tasks are matched by name so this works with whichever Kotlin Gradle plugin version the build uses.

val resetYarnLock = tasks.register<Delete>("resetYarnLock") {
    group = "build setup"
    description = "Deletes kotlin-js-store/yarn.lock to force fresh transitive dependency resolution"
    delete(layout.projectDirectory.file("kotlin-js-store/yarn.lock"))
}

// kotlinRestoreYarnLock copies the stored lock into the install directory; if it ran before the reset,
// the old versions would be reinstalled and written straight back.
tasks.named { it == "kotlinRestoreYarnLock" }.configureEach {
    mustRunAfter(resetYarnLock)
}

tasks.register("refreshYarnLock") {
    group = "dependencies"
    description = "Re-resolves every npm dependency to the newest version its declared range allows"
    dependsOn(resetYarnLock, tasks.named { it == "kotlinUpgradeYarnLock" })
}
