package com.zegreatrob.tools.plugins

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
