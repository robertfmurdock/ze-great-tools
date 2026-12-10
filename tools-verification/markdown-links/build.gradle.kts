import org.jmailen.gradle.kotlinter.tasks.ConfigurableKtLintTask

plugins {
    `kotlin-dsl`
    alias(libs.plugins.kotlinter)
}

dependencies {
    implementation(libs.commonmark)
    testImplementation(platform(libs.testmints.bom))
    testImplementation(platform(libs.org.junit.junit.bom))
    testImplementation(libs.testmints.standard)
    testImplementation(libs.testmints.minassert)
    testImplementation(kotlin("test-junit5"))
    testImplementation(gradleTestKit())
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}

tasks.withType<ConfigurableKtLintTask>().configureEach {
    val generatedSources = project.layout.buildDirectory.dir("generated-sources")
    exclude { it.file.startsWith(generatedSources.get().asFile) }
}
