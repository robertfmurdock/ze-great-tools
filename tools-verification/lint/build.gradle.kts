import org.jmailen.gradle.kotlinter.tasks.ConfigurableKtLintTask

plugins {
    `kotlin-dsl`
    alias(libs.plugins.kotlinter)
}

dependencies {
    implementation(libs.kotlinter.gradle)
}

tasks.withType<ConfigurableKtLintTask>().configureEach {
    val generatedSources = project.layout.buildDirectory.dir("generated-sources")
    exclude { it.file.startsWith(generatedSources.get().asFile) }
}
