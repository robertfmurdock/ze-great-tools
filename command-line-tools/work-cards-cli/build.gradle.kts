plugins {
    id("com.zegreatrob.tools.plugins.lint")
    id("com.zegreatrob.tools.plugins.jvm")
    application
}

application {
    applicationName = "work-cards"
    mainClass.set("com.zegreatrob.tools.workcards.cli.MainKt")
}

dependencies {
    implementation("com.zegreatrob.tools:work-cards-core")
    implementation(libs.com.github.ajalt.clikt.clikt)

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
