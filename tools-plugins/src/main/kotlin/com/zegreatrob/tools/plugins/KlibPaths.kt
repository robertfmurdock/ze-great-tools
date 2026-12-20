package com.zegreatrob.tools.plugins

import org.gradle.api.Project
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.tasks.Kotlin2JsCompile

fun Project.configureRelativeKlibPaths() {
    val base = layout.projectDirectory.asFile
    tasks.withType<Kotlin2JsCompile>().configureEach {
        compilerOptions.freeCompilerArgs.add("-Xklib-relative-path-base=$base")
    }
}
