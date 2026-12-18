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
    jvm()
    js { nodejs() }
}

dependencies {
    commonMainApi(platform(project(":plugin-dependency-bom")))
    "jvmTestImplementation"(kotlin("test-junit5", embeddedKotlinVersion))
}

tasks {
    named<Test>("jvmTest") {
        useJUnitPlatform()
    }
}

publishing.publications.withType<MavenPublication>().configureEach {
    pom.description.set("Defines Contribution for Digger Gradle results and the supported digger-json contribution format.")
}
