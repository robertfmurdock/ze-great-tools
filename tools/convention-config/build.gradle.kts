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
    commonMainApi("org.jetbrains.kotlinx:kotlinx-serialization-json")
    commonTestImplementation(kotlin("test", embeddedKotlinVersion))
    commonTestImplementation(libs.testmints.minassert)
    commonTestImplementation(libs.testmints.standard)
    "jvmTestImplementation"(kotlin("test-junit5", embeddedKotlinVersion))
}

tasks {
    named<Test>("jvmTest") {
        useJUnitPlatform()
    }
}
