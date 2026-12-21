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

val declaration = tasks.register<WriteProperties>("dashboardDeclaration") {
    group = "publishing"
    description = "Capture the Dashboard Portal listing for release comparison"
    destinationFile.set(layout.buildDirectory.file("dashboard/declaration.properties"))
    val plugin = gradlePlugin.plugins.single()
    property("id", plugin.id)
    property("implementation", plugin.implementationClass)
    property("name", plugin.displayName)
    property("description", plugin.description)
    property("tags", plugin.tags.map { it.joinToString(",") })
    property("website", gradlePlugin.website)
    property("vcs", gradlePlugin.vcsUrl)
}
tasks.register<Sync>("dashboardPublicationInputs") {
    group = "publishing"
    description = "Collect the Dashboard binary, declaration and publication metadata"
    into(layout.buildDirectory.dir("dashboard-publication"))
    from(declaration, tasks.jar, tasks.named("generatePomFileForPluginMavenPublication"), tasks.named("generateMetadataFileForPluginMavenPublication"))
    from(tasks.named("generatePomFileForDashboardTestSummaryPluginMarkerMavenPublication")) { rename { "marker.xml" } }
}

val dashboardJarName = "dashboard-test-summary-$version.jar"
val releasedJar = rootDir.parentFile.resolve("build/distribution/$version/Dashboard/$dashboardJarName")
val selection = rootProject.tasks.named("verifyDashboard").map { it.outputs.files.singleFile }
val candidate = version.toString()
val pluginJar = tasks.jar.flatMap { it.archiveFile }
tasks.named("publishPlugins") {
    inputs.file(selection).withPathSensitivity(PathSensitivity.NONE)
    onlyIf("Dashboard selected for this release") { selection.get().readText() == candidate }
    inputs.file(pluginJar).withPathSensitivity(PathSensitivity.NONE)
    doFirst {
        require(Files.mismatch(releasedJar.toPath(), pluginJar.get().asFile.toPath()) == -1L) {
            "Dashboard binary differs from staged GitHub release"
        }
    }
}
