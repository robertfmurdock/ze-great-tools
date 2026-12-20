package com.zegreatrob.tools.plugins

import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.tasks.Kotlin2JsCompile

plugins {
    base
    id("com.zegreatrob.tools.plugins.reports")
    id("com.zegreatrob.tools.plugins.versioning")
    id("com.zegreatrob.tools.plugins.testmints")
    id("org.jetbrains.kotlin.multiplatform")
}

kotlin {
    jvmToolchain(21)

    @OptIn(ExperimentalKotlinGradlePluginApi::class)
    compilerOptions {
        allWarningsAsErrors = true
    }
}

tasks.withType<Kotlin2JsCompile>().configureEach {
    compilerOptions.freeCompilerArgs.add("-Xklib-relative-path-base=${layout.projectDirectory.asFile}")
}
