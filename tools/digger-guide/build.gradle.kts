import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi

plugins {
    id("com.zegreatrob.tools.plugins.lint")
    id("com.zegreatrob.tools.plugins.library")
}

kotlin {
    if (providers.gradleProperty("nativeCli").isPresent) {
        macosArm64()
        sourceSets.named("macosArm64Main") { dependencies { implementation(project(":cli-tools")) } }
    }
    jvm {
        @OptIn(ExperimentalKotlinGradlePluginApi::class)
        compilerOptions {
            allWarningsAsErrors = true
        }
    }
    js {
        nodejs()
        @OptIn(ExperimentalKotlinGradlePluginApi::class)
        compilerOptions {
            allWarningsAsErrors = true
        }
    }
}

dependencies {
    commonMainApi(project(":tools-annotations"))
}

publishing.publications.withType<MavenPublication>().configureEach {
    pom.description.set("Provides bundled help for the Digger CLI. Use the CLI to read the guide. Standalone use is unsupported.")
}
