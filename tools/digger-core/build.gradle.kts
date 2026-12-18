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
    sourceSets.all { languageSettings.optIn("kotlin.time.ExperimentalTime") }
}

dependencies {
    commonMainApi(project(":digger-model"))
    commonMainApi(project(":git-adapter"))
}

publishing.publications.withType<MavenPublication>().configureEach {
    pom.description.set("Analyzes Git history and commit messages for the Digger Gradle plugin and CLI. Use those tools for analysis or digger-json for contribution data. Standalone use is unsupported.")
}
