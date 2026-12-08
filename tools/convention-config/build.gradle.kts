@file:Suppress("UnstableApiUsage")

plugins {
    id("com.zegreatrob.tools.plugins.lint")
    id("com.zegreatrob.tools.plugins.library")
}

group = "com.zegreatrob.tools"

kotlin {
    jvm()
    js { nodejs() }
}

dependencies {
    commonMainApi(platform(project(":plugin-dependency-bom")))
    commonMainApi("org.jetbrains.kotlinx:kotlinx-serialization-core")
}
