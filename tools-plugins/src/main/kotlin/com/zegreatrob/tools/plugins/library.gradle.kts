package com.zegreatrob.tools.plugins

plugins {
    id("com.zegreatrob.tools.plugins.mp")
    id("com.zegreatrob.tools.plugins.publish")
}

tasks {
    val javadocJar = register<Jar>("javadocJar") {
        archiveClassifier.set("javadoc")
        includeEmptyDirs = false
        from(projectDir) {
            include("src/**/*.kt", "src/**/*.md")
        }
    }
    publishing.publications.withType<MavenPublication>().configureEach { artifact(javadocJar) }
}

tasks.withType<PublishToMavenRepository>().configureEach {
    mustRunAfter(tasks.withType<Sign>())
}

// The root multiplatform metadata also advertises every enabled target.
if (providers.gradleProperty("nativeCli").isPresent) {
    tasks.withType<AbstractPublishToMaven>().configureEach {
        error("Publish libraries without -PnativeCli so CLI-only variants stay private.")
    }
}
