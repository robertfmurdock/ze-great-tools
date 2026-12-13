import org.gradle.crypto.checksum.Checksum

plugins {
    id("com.zegreatrob.tools.plugins.lint")
    id("com.zegreatrob.tools.plugins.jvm")
    id("org.jetbrains.kotlin.plugin.serialization") version embeddedKotlinVersion
    application
    alias(libs.plugins.org.gradle.crypto.checksum)
}

tasks.register<Checksum>("distZipChecksum") {
    group = "distribution"
    description = "Generates the SHA-256 checksum for the Work Cards release ZIP"
    inputFiles.from(tasks.distZip)
    outputDirectory.set(layout.buildDirectory.dir("checksums"))
    checksumAlgorithm.set(Checksum.Algorithm.SHA256)
    appendFileNameToChecksum.set(false)
}

application {
    applicationName = "work-cards"
    mainClass.set("com.zegreatrob.tools.workcards.cli.MainKt")
}

val nodePackage = configurations.dependencyScope("nodePackage")
val nodeTarball = configurations.resolvable("nodeTarball") {
    extendsFrom(nodePackage.get())
    attributes.attribute(Usage.USAGE_ATTRIBUTE, objects.named("work-cards-npm"))
}

dependencies {
    add(nodePackage.name, project(":work-cards-node"))
    implementation("com.zegreatrob.tools:work-cards-core")
    implementation(libs.com.github.ajalt.clikt.clikt)
    implementation(platform(libs.org.jetbrains.kotlinx.kotlinx.serialization.bom))
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json")

    testImplementation("com.zegreatrob.tools:work-cards-test")
    testImplementation(libs.testmints.minassert)
    testImplementation(libs.testmints.standard)
}

tasks.test {
    useJUnitPlatform()
    val installDist = tasks.installDist
    inputs.files(installDist)
    val launcher = installDist.map { it.destinationDir.resolve("bin/work-cards").absolutePath }
    doFirst { systemProperty("workCardsLauncher", launcher.get()) }
}

kotlin.sourceSets.main { kotlin.srcDir("src/jvmMain/kotlin") }

val installNodeCli = tasks.register<Exec>("installNodeCli") {
    group = "verification"
    description = "Installs the local Work Cards tarball in a consumer directory"
    val tarball = nodeTarball.map { it.singleFile }
    inputs.files(nodeTarball)
    val consumer = layout.buildDirectory.dir("node-consumer")
    outputs.dir(consumer)
    workingDir(consumer)
    doFirst {
        commandLine(
            "npm", "install", "--prefix", ".", "--offline", "--cache", "../npm-cache",
            "--no-save", "--no-audit", "--no-fund", "--ignore-scripts", tarball.get(),
        )
    }
}

val installedNodeTest = tasks.register<Test>("installedNodeTest") {
    group = "verification"
    description = "Runs the Work Cards specifications against the installed npm package"
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    useJUnitPlatform()
    inputs.files(installNodeCli)
    val launcher = layout.buildDirectory.file("node-consumer/node_modules/.bin/work-cards")
    doFirst { systemProperty("workCardsLauncher", launcher.get().asFile.absolutePath) }
}

tasks.check { dependsOn(installedNodeTest) }
