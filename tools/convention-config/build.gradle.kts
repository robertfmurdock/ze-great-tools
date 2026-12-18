@file:Suppress("UnstableApiUsage")

plugins {
    id("com.zegreatrob.tools.plugins.lint")
    id("com.zegreatrob.tools.plugins.library")
}

group = "com.zegreatrob.tools"

kotlin {
    if (providers.gradleProperty("nativeCli").isPresent) {
        macosArm64()
    }
    compilerOptions { optIn.add("com.zegreatrob.tools.InternalToolsApi") }
    jvm()
    js { nodejs() }
}

dependencies {
    commonMainApi(project(":tools-annotations"))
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

publishing.publications.withType<MavenPublication>().configureEach {
    pom.description.set("Reads shared commit conventions for Tagger and Digger. Configure their plugins or CLIs directly. Standalone use is unsupported.")
}
