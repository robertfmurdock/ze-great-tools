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
    sourceSets.all { languageSettings.optIn("kotlin.time.ExperimentalTime") }
}

dependencies {
    commonMainImplementation(platform(project(":plugin-dependency-bom")))
    commonMainApi(project(":digger-model"))
    commonMainApi(project(":convention-config"))
    commonMainImplementation(project(":digger-core"))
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
    pom.description.set("Parse and write Digger contributions in Kotlin with ContributionParser and toJsonString. Settings codecs are internal to the Digger plugin and CLI.")
}
