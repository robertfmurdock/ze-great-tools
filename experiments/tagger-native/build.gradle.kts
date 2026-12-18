import org.apache.tools.ant.filters.ReplaceTokens

plugins {
    alias(libs.plugins.org.jetbrains.kotlin.multiplatform)
    kotlin("plugin.serialization") version libs.versions.kotlin.get()
}

val cli = "../../command-line-tools/tagger-cli/src/commonMain"
val versions = tasks.register<Copy>("versions") {
    inputs.property("version", project.version)
    from("$cli/templates")
    filter<ReplaceTokens>("tokens" to mapOf("TAGGER_VERSION" to project.version.toString()))
    into(layout.buildDirectory.dir("generated/versions"))
}

kotlin {
    macosArm64 {
        binaries.executable {
            baseName = "tagger"
            entryPoint = "prototype.main"
        }
    }
    compilerOptions {
        optIn.add("com.zegreatrob.tools.InternalToolsApi")
        optIn.add("kotlinx.cinterop.ExperimentalForeignApi")
        optIn.add("kotlinx.cinterop.BetaInteropApi")
    }
    sourceSets {
        commonMain {
            kotlin.srcDir(versions)
            kotlin.srcDir("$cli/kotlin")
            listOf(
                "tools-annotations", "git-adapter", "digger-model", "digger-core", "cli-tools",
                "convention-config", "tagger-core", "tagger-json", "tagger-guide",
            ).forEach { kotlin.srcDir("../../tools/$it/src/commonMain/kotlin") }
            dependencies {
                implementation(libs.com.github.ajalt.clikt.clikt)
                implementation(libs.com.github.ajalt.clikt.clikt.markdown)
                implementation(toolsLibs.org.jetbrains.kotlinx.kotlinx.datetime)
                implementation(libs.org.jetbrains.kotlinx.kotlinx.serialization.bom.map {
                    "org.jetbrains.kotlinx:kotlinx-serialization-json:${it.version}"
                })
            }
        }
        commonTest {
            kotlin.srcDir("../../tools/tagger-core/src/commonTest/kotlin")
            dependencies { implementation(kotlin("test")) }
        }
    }
}

tasks.register<Sync>("installTagger") {
    group = "distribution"
    description = "Install the local macOS ARM64 executable and its help files"
    from(tasks.named("linkReleaseExecutableMacosArm64")) { include("tagger.kexe") }
    from("$cli/resources")
    from("../../tools/tagger-guide/src/commonMain/resources")
    into(layout.buildDirectory.dir("install/tagger"))
}
