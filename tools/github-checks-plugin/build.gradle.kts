plugins {
    id("com.zegreatrob.tools.plugins.lint")
    id("com.zegreatrob.tools.plugins.jvm")
    `java-gradle-plugin`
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
    plugins {
        create("githubChecks") {
            id = "com.zegreatrob.tools.github-checks"
            implementationClass = "com.zegreatrob.tools.checks.GitHubChecksPlugin"
        }
    }
}
