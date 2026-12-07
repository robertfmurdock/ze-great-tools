import org.jmailen.gradle.kotlinter.tasks.FormatTask
import org.jmailen.gradle.kotlinter.tasks.LintTask

plugins {
    `kotlin-dsl`
    alias(libs.plugins.kotlinter)
}

dependencies {
    implementation(libs.kotlinter.gradle)
}

// The convention cannot apply itself while it is being built.
tasks.withType<FormatTask>().configureEach {
    exclude { spec -> spec.file.absolutePath.contains("generated-sources") }
}
tasks.withType<LintTask>().configureEach {
    exclude { spec -> spec.file.absolutePath.contains("generated-sources") }
}
