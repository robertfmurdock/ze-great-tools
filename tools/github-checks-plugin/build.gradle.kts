plugins {
    id("com.zegreatrob.tools.plugins.lint")
    id("com.zegreatrob.tools.plugins.jvm")
    `java-gradle-plugin`
    alias(libs.plugins.com.gradle.plugin.publish)
    id("com.zegreatrob.tools.plugins.publish")
}

dependencies {
    implementation(platform(libs.org.jetbrains.kotlinx.kotlinx.serialization.bom))
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json")
    testImplementation(kotlin("test-junit5", embeddedKotlinVersion))
    testImplementation(libs.testmints.minassert)
    testImplementation(libs.testmints.standard)
}

tasks.test { useJUnitPlatform() }

gradlePlugin {
    website.set("https://github.com/robertfmurdock/ze-great-tools")
    vcsUrl.set("https://github.com/robertfmurdock/ze-great-tools")
    plugins {
        create("githubChecks") {
            id = "com.zegreatrob.tools.github-checks"
            implementationClass = "com.zegreatrob.tools.checks.GitHubChecksPlugin"
            displayName = "GitHub Checks for Gradle"
            description = "Reports running Gradle tasks, elapsed time and the final build outcome in a GitHub check."
            tags.addAll("github", "checks", "continuous-integration")
        }
    }
}
