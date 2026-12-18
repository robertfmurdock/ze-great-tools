@file:Suppress("UnstableApiUsage")

plugins {
    id("com.zegreatrob.tools.plugins.lint")
    id("com.zegreatrob.tools.plugins.mp")
}

group = "com.zegreatrob.tools"

kotlin {
    if (providers.gradleProperty("nativeCli").isPresent) {
        macosArm64()
        sourceSets.named("macosArm64Main") {
            dependencies {
                implementation(libs.com.github.ajalt.clikt.clikt)
                implementation(project(":git-adapter"))
            }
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
