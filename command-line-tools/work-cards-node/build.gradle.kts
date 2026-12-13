import org.jetbrains.kotlin.gradle.targets.js.npm.npmProject

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("org.jetbrains.kotlin.plugin.serialization") version embeddedKotlinVersion
    id("com.zegreatrob.tools.plugins.lint")
}

kotlin {
    js {
        nodejs()
        useCommonJs()
        binaries.executable()
        compilations.named("main") {
            packageJson {
                name = "@continuous-excellence/work-cards"
                customField("private", true)
                customField("license", "MIT")
                customField("bin", mapOf("work-cards" to "kotlin/bin/work-cards"))
                customField("engines", mapOf("node" to ">=23"))
            }
        }
    }
    sourceSets.jsMain {
        kotlin.srcDirs("../work-cards-cli/src/main/kotlin", "../../tools/work-cards-core/src/main/kotlin")
        dependencies {
            implementation(libs.com.github.ajalt.clikt.clikt)
            implementation(project.dependencies.platform(libs.org.jetbrains.kotlinx.kotlinx.serialization.bom))
            implementation("org.jetbrains.kotlinx:kotlinx-serialization-json")
        }
    }
}

val jsCliTar = tasks.register<Tar>("jsCliTar") {
    group = "distribution"
    description = "Builds the local Work Cards npm package"
    compression = Compression.GZIP
    archiveFileName.set("work-cards-js.tgz")
    dependsOn(tasks.named("jsPackageJson"), tasks.named("jsProductionExecutableCompileSync"))
    into("package") {
        from(kotlin.js().compilations.named("main").flatMap { it.npmProject.dir }) {
            include("package.json", "kotlin/**/*.js", "kotlin/bin/work-cards")
            filesMatching("kotlin/bin/work-cards") { permissions { unix("755") } }
        }
        from("../work-cards-cli/README.md", "../../LICENSE")
    }
}

configurations.consumable("nodePackage") {
    attributes.attribute(Usage.USAGE_ATTRIBUTE, objects.named("work-cards-npm"))
    outgoing.artifact(jsCliTar)
}
