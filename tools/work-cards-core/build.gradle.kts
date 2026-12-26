@file:Suppress("UnstableApiUsage")

import com.zegreatrob.tools.plugins.nativeCliTarget

plugins {
    id("com.zegreatrob.tools.plugins.lint")
    id("com.zegreatrob.tools.plugins.library")
}

kotlin {
    project.nativeCliTarget()?.let { target ->
        target.compilations.getByName("main").defaultSourceSet.dependencies {
            implementation(libs.okio)
        }
    }
    jvm()
    js { nodejs() }
    compilerOptions {
        optIn.add("com.zegreatrob.tools.InternalToolsApi")
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }
}

dependencies {
    commonMainApi(project(":tools-annotations"))
    commonMainImplementation(project(":git-adapter"))
    commonMainImplementation(platform(project(":plugin-dependency-bom")))
    commonMainImplementation("org.jetbrains.kotlinx:kotlinx-serialization-json")
}

publishing.publications.withType<MavenPublication>().configureEach {
    pom.description.set("Reads and cross-references Markdown work cards. Use the Work Cards Gradle plugin or CLI. WorkCardListStatus supports typed task configuration. Standalone use is unsupported.")
}
