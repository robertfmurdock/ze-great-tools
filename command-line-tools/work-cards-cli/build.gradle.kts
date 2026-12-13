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

dependencies {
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
