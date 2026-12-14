@file:OptIn(org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi::class)

import org.gradle.crypto.checksum.Checksum
import org.jetbrains.kotlin.gradle.targets.js.npm.npmProject

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("org.jetbrains.kotlin.plugin.serialization") version embeddedKotlinVersion
    id("com.zegreatrob.tools.plugins.lint")
    alias(libs.plugins.org.gradle.crypto.checksum)
}

kotlin {
    jvmToolchain(21)
    jvm {
        binaries {
            executable {
                mainClass.set("com.zegreatrob.tools.workcards.cli.MainKt")
            }
        }
    }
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
}

dependencies {
    commonMainImplementation("com.zegreatrob.tools:work-cards-core")
    commonMainImplementation("com.zegreatrob.tools:cli-tools")
    commonMainImplementation(libs.com.github.ajalt.clikt.clikt)
    commonMainImplementation(platform(libs.org.jetbrains.kotlinx.kotlinx.serialization.bom))
    commonMainImplementation("org.jetbrains.kotlinx:kotlinx-serialization-json")

    commonTestImplementation("com.zegreatrob.tools:work-cards-test")
    commonTestImplementation(libs.org.jetbrains.kotlin.kotlin.test)
    commonTestImplementation(libs.testmints.minassert)
    commonTestImplementation(libs.testmints.standard)
    "jvmTestImplementation"(libs.org.jetbrains.kotlin.kotlin.test.junit5)
    "jvmTestImplementation"("org.junit.jupiter:junit-jupiter-engine")
}

tasks.withType<CreateStartScripts>().configureEach { applicationName = "work-cards" }

extensions.getByType<DistributionContainer>().named("jvm") {
    distributionBaseName.set("work-cards")
    distributionClassifier.set(providers.provider { null })
}

tasks.register<Checksum>("distZipChecksum") {
    group = "distribution"
    description = "Generates the SHA-256 checksum for the Work Cards release ZIP"
    inputFiles.from(tasks.named("jvmDistZip"))
    outputDirectory.set(layout.buildDirectory.dir("checksums"))
    checksumAlgorithm.set(Checksum.Algorithm.SHA256)
    appendFileNameToChecksum.set(false)
}

tasks.named<Test>("jvmTest") {
    useJUnitPlatform()
    val install = tasks.named<Sync>("installJvmDist")
    inputs.files(install)
    val launcher = install.map { it.destinationDir.resolve("bin/work-cards").absolutePath }
    doFirst { systemProperty("workCardsLauncher", launcher.get()) }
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
        from("README.md", "../../LICENSE")
    }
}

val nodeConsumer = layout.buildDirectory.dir("node-consumer")
val installNodeCli = tasks.register<Exec>("installNodeCli") {
    group = "verification"
    description = "Installs the local Work Cards tarball in a consumer directory"
    val tarball = jsCliTar.flatMap { it.archiveFile }
    inputs.file(tarball)
    outputs.dir(nodeConsumer)
    workingDir(nodeConsumer)
    doFirst {
        commandLine(
            "npm", "install", "--prefix", ".", "--offline", "--cache", "../npm-cache",
            "--no-save", "--no-audit", "--no-fund", "--ignore-scripts", tarball.get().asFile,
        )
    }
}

kotlin.js().nodejs {
    testTask {
        inputs.files(installNodeCli)
        environment("WORK_CARDS_LAUNCHER", nodeConsumer.get().file("node_modules/.bin/work-cards").asFile.absolutePath)
    }
}
