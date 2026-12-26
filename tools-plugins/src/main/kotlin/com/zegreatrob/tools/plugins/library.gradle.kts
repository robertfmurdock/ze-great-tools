package com.zegreatrob.tools.plugins

plugins {
    id("com.zegreatrob.tools.plugins.mp")
    id("com.zegreatrob.tools.plugins.publish")
}

tasks {
    val javadocJar = register<Jar>("javadocJar") {
        archiveClassifier.set("javadoc")
        from(layout.settingsDirectory.file("gradle/javadoc/README.md"))
    }
    publishing.publications.withType<MavenPublication>().configureEach { artifact(javadocJar) }
}

tasks.withType<PublishToMavenRepository>().configureEach {
    mustRunAfter(tasks.withType<Sign>())
}

// The root multiplatform metadata also advertises every enabled target.
if (nativeCliSelection() != null) {
    tasks.withType<AbstractPublishToMaven>().configureEach {
        error("Publish libraries separately from native CLI verification so CLI-only variants stay private.")
    }
}
