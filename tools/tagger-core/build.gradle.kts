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
    sourceSets.jsMain.dependencies {
        // kotlinx-datetime 0.8.0 pins 3.2.0. Revisit when its wider range ships.
        implementation(npm("@js-joda/core", "6.3.2"))
    }
    sourceSets.all { languageSettings.optIn("kotlin.time.ExperimentalTime") }
}

dependencies {
    commonMainApi(project(":git-adapter"))
    commonMainImplementation(project(":digger-core"))
    commonMainImplementation(libs.org.jetbrains.kotlinx.kotlinx.datetime)
    commonTestImplementation(kotlin("test", embeddedKotlinVersion))
    "jvmTestImplementation"(kotlin("test-junit", embeddedKotlinVersion))
}

publishing.publications.withType<MavenPublication>().configureEach {
    pom.description.set("Calculates versions and tags commits for the Tagger Gradle plugin and CLI. Use the plugin or CLI directly. Gradle version results are supported, standalone calculations are unsupported.")
}
