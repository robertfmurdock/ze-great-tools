@file:Suppress("UnstableApiUsage")

plugins {
    id("com.zegreatrob.tools.plugins.lint")
    id("com.zegreatrob.tools.plugins.library")
    id("org.jetbrains.kotlin.plugin.serialization") version embeddedKotlinVersion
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
    commonMainImplementation(platform(project(":dependency-bom")))
    commonMainApi(project(":tagger-core"))
    commonMainApi(project(":convention-config"))
    commonMainImplementation("org.jetbrains.kotlinx:kotlinx-serialization-json")
    commonTestImplementation(kotlin("test"))
    constraints {
        add("commonTestImplementation", "org.jetbrains.kotlin:kotlin-stdlib") {
            version {
                strictly(embeddedKotlinVersion)
            }
        }
    }
    "jvmTestImplementation"(kotlin("test-junit5", embeddedKotlinVersion))
}

tasks {
    named<Test>("jvmTest") {
        useJUnitPlatform()
    }
}

publishing.publications.withType<MavenPublication>().configureEach {
    pom.description.set("Decodes Tagger settings for the Gradle plugin and CLI. Configure Tagger through those tools. Standalone use is unsupported.")
}
