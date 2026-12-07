package com.zegreatrob.tools.plugins

import org.jmailen.gradle.kotlinter.tasks.ConfigurableKtLintTask

plugins {
    id("org.jmailen.kotlinter")
}

tasks.withType<ConfigurableKtLintTask>().configureEach {
    val generatedSources = project.layout.buildDirectory.dir("generated-sources")
    exclude { it.file.startsWith(generatedSources.get().asFile) }
}
