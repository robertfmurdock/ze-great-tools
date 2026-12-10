plugins {
    id("com.zegreatrob.tools.plugins.lint")
    id("com.zegreatrob.tools.plugins.jvm")
    id("org.jetbrains.kotlin.plugin.serialization") version embeddedKotlinVersion
    application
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
