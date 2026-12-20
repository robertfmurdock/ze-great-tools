import java.nio.file.Files

plugins {
    kotlin("jvm")
    `java-gradle-plugin`
    alias(libs.plugins.com.gradle.plugin.publish)
}

dependencies {
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
    implementation(gradleApi())
    testImplementation(gradleTestKit())
    testImplementation(kotlin("test-junit5", embeddedKotlinVersion))
    testImplementation("com.zegreatrob.testmints:minassert:12.7.0")
    testImplementation("com.zegreatrob.testmints:standard:12.7.0")
    testRuntimeOnly("org.junit.jupiter:junit-jupiter-engine:5.13.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.13.4")
}

gradlePlugin {
    website.set("https://github.com/robertfmurdock/ze-great-tools")
    vcsUrl.set("https://github.com/robertfmurdock/ze-great-tools")
    plugins {
        create("dashboardTestSummary") {
            id = "com.zegreatrob.tools.dashboard-test-summary"
            implementationClass = "com.zegreatrob.tools.dashboard.DashboardTestSummaryPlugin"
            displayName = "Dashboard Test Summary"
            description = "Aggregates JUnit XML into a Ze Great Dashboard test summary."
            tags.addAll("junit", "testing", "reporting", "composite-build")
        }
    }
}

tasks.test {
    useJUnitPlatform()
}

val dashboardJarName = "dashboard-test-summary-$version.jar"
val releasedJar = if ("stageDashboard" in rootProject.tasks.names) {
    rootProject.tasks.named("stageDashboard").map { it.outputs.files.singleFile.resolve(dashboardJarName) }
} else {
    val staged = rootDir.parentFile.resolve("build/distribution/$version/Dashboard")
    providers.provider { staged.resolve(dashboardJarName) }
}
val pluginJar = tasks.jar.flatMap { it.archiveFile }
tasks.named("publishPlugins") {
    inputs.file(releasedJar).withPathSensitivity(PathSensitivity.NONE)
    inputs.file(pluginJar).withPathSensitivity(PathSensitivity.NONE)
    doFirst {
        require(Files.mismatch(releasedJar.get().toPath(), pluginJar.get().asFile.toPath()) == -1L) {
            "Dashboard binary differs from staged GitHub release"
        }
    }
}
