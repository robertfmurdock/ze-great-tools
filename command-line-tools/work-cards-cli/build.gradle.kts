@file:OptIn(org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi::class)

import com.zegreatrob.tools.plugins.cliCommand
import com.zegreatrob.tools.plugins.cliPackage
import com.zegreatrob.tools.plugins.nativeCliSelection
import com.zegreatrob.tools.plugins.nativeCliTarget
import org.apache.tools.ant.filters.ReplaceTokens
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget
import org.jetbrains.kotlin.gradle.tasks.Kotlin2JsCompile

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("org.jetbrains.kotlin.plugin.serialization") version embeddedKotlinVersion
    id("com.zegreatrob.tools.plugins.lint")
    id("com.zegreatrob.tools.plugins.npm-cli")
    alias(libs.plugins.org.gradle.crypto.checksum)
}

val copyTemplates = tasks.register<Copy>("copyTemplates") {
    group = "build"
    description = "Generate the Work Cards CLI version"
    inputs.property("version", project.version)
    filteringCharset = "UTF-8"
    from("src/commonMain/templates") {
        filter<ReplaceTokens>("tokens" to mapOf("WORK_CARDS_VERSION" to project.version.toString()))
    }
    into(layout.buildDirectory.dir("generated-sources/templates/kotlin/main"))
}

val cliMainClass = "$cliPackage.MainKt"

kotlin {
    project.nativeCliTarget()
    sourceSets.commonMain { kotlin.srcDir(copyTemplates) }
    compilerOptions { optIn.add("com.zegreatrob.tools.InternalToolsApi") }
    jvmToolchain(21)
    jvm {
        binaries {
            executable {
                mainClass.set(cliMainClass)
            }
        }
    }
    js {
        nodejs()
        useCommonJs()
        binaries.executable()
    }
}

npmCli {
    files.set(listOf("kotlin/**/*.js", "kotlin/bin/work-cards", "README.md", "LICENSE"))
    repositoryUrl.set("git+https://github.com/robertfmurdock/ze-great-tools.git")
    description.set("Read Markdown task cards in Git by ticket ID or heading. List work cards and find incoming links before moving a card.")
    keywords.set(listOf("markdown", "work-cards", "task-cards", "tickets", "backlinks", "git", "agent-skills"))
}

tasks.withType<CreateStartScripts>().configureEach { applicationName = project.cliCommand }

dependencies {
    commonMainImplementation("com.zegreatrob.tools:work-cards-core")
    commonMainImplementation("com.zegreatrob.tools:cli-tools")
    commonMainImplementation(libs.com.github.ajalt.clikt.clikt)
    commonMainImplementation(libs.com.github.ajalt.clikt.clikt.markdown)
    commonMainImplementation(platform(libs.org.jetbrains.kotlinx.kotlinx.serialization.bom))
    commonMainImplementation("org.jetbrains.kotlinx:kotlinx-serialization-json")

    "jvmTestImplementation"("com.zegreatrob.tools:native-cli-test")
    commonTestImplementation("com.zegreatrob.tools:work-cards-test")
    commonTestImplementation(libs.org.jetbrains.kotlin.kotlin.test)
    commonTestImplementation(libs.testmints.minassert)
    commonTestImplementation(libs.testmints.standard)
    "jvmTestImplementation"(libs.org.jetbrains.kotlin.kotlin.test.junit5)
    "jvmTestImplementation"("org.junit.jupiter:junit-jupiter-engine")
}

extensions.getByType<DistributionContainer>().named("jvm") {
    distributionBaseName.set("work-cards")
    distributionClassifier.set(providers.provider { null })
}

tasks.named<Test>("jvmTest") {
    useJUnitPlatform()
    maxParallelForks = 3
    val install = tasks.named<Sync>("installJvmDist")
    inputs.files(install)
    val launcher = install.map { it.destinationDir.resolve("bin/work-cards").absolutePath }
    doFirst { systemProperty("workCardsLauncher", launcher.get()) }
}

tasks.withType<Tar>().configureEach {
    if (name == "jsCliTar") {
        archiveFileName.set("work-cards-js.tgz")
    }
}

val nodeConsumer = layout.buildDirectory.dir("node-consumer")
val installNodeCli = tasks.register<Exec>("installNodeCli") {
    group = "verification"
    description = "Installs the local Work Cards tarball in a consumer directory"
    val tarball = tasks.named<Tar>("jsCliTar").flatMap { it.archiveFile }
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
        useMocha { timeout = "10s" }
        inputs.files(installNodeCli)
        val linked = tasks.named<Kotlin2JsCompile>("compileProductionExecutableKotlinJs")
            .flatMap { it.destinationDirectory }
        inputs.files(linked.map { it.asFileTree.matching { include("*.js.map") } }).withPathSensitivity(PathSensitivity.RELATIVE)
        environment("TOOLS_CHECKOUT", rootDir.parentFile.absolutePath)
        val launcher = nodeConsumer.map { it.file("node_modules/.bin/work-cards").asFile.absolutePath }
        doFirst {
            environment("LINKED_JS", linked.get().asFile.absolutePath)
            environment("WORK_CARDS_LAUNCHER", launcher.get())
        }
    }
}

if (nativeCliSelection() != null) {
    kotlin.targets.withType<KotlinNativeTarget>().configureEach {
        compilations.getByName("test").defaultSourceSet.dependencies {
            implementation("com.zegreatrob.tools:git-adapter")
        }
    }
    val installNative = tasks.named<Sync>("extractNative")
    val launcher = installNative.map { it.destinationDir.resolve("work-cards").absolutePath }
    tasks.withType<org.jetbrains.kotlin.gradle.targets.native.tasks.KotlinNativeTest>().configureEach {
        inputs.files(installNative)
        doFirst { environment("WORK_CARDS_LAUNCHER", launcher.get()) }
    }
}
