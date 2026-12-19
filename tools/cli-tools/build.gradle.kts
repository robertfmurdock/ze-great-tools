@file:Suppress("UnstableApiUsage")

import com.zegreatrob.tools.plugins.nativeCliTarget

plugins {
    id("com.zegreatrob.tools.plugins.lint")
    id("com.zegreatrob.tools.plugins.mp")
}

group = "com.zegreatrob.tools"

kotlin {
    project.nativeCliTarget()?.let { target ->
        target.compilations.getByName("main").defaultSourceSet.dependencies {
            if (target.name == "linuxX64") implementation(libs.okio)
            implementation(libs.com.github.ajalt.clikt.clikt)
            implementation(project(":git-adapter"))
        }
    }
    jvm()
    js { nodejs() }
}

dependencies {
    commonMainApi(platform(project(":dependency-bom")))
    commonTestImplementation(kotlin("test", embeddedKotlinVersion))
    "jvmTestImplementation"(kotlin("test-junit5", embeddedKotlinVersion))
}

tasks {
    named<Test>("jvmTest") {
        useJUnitPlatform()
    }
}
