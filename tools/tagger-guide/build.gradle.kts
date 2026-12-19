import com.zegreatrob.tools.plugins.nativeCliTarget
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi

plugins {
    id("com.zegreatrob.tools.plugins.lint")
    id("com.zegreatrob.tools.plugins.library")
}

kotlin {
    project.nativeCliTarget()?.let { target ->
        target.compilations.getByName("main").defaultSourceSet.dependencies {
            implementation(project(":cli-tools"))
        }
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
    pom.description.set("Provides bundled help for the Tagger CLI. Use the CLI to read the guide. Standalone use is unsupported.")
}
