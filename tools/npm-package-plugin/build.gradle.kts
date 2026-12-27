plugins {
    id("com.zegreatrob.tools.plugins.lint")
    id("com.zegreatrob.tools.plugins.jvm")
    `java-gradle-plugin`
    alias(libs.plugins.com.gradle.plugin.publish)
    id("com.zegreatrob.tools.plugins.publish")
}

dependencies {
    implementation(libs.commons.compress)
    implementation(libs.jackson.databind)
    testImplementation(kotlin("test-junit5", embeddedKotlinVersion))
    testImplementation(libs.testmints.minassert)
    testImplementation(libs.testmints.standard)
}

tasks.test { useJUnitPlatform() }

gradlePlugin {
    website.set("https://github.com/robertfmurdock/ze-great-tools")
    vcsUrl.set("https://github.com/robertfmurdock/ze-great-tools")
    plugins {
        create("npmPackage") {
            id = "com.zegreatrob.tools.npm-package"
            implementationClass = "com.zegreatrob.tools.npm.NpmPackagePlugin"
            displayName = "npm Package Comparison"
            description = "Compare local npm tarballs and generate a deterministic package manifest for release decisions."
            tags.addAll("npm", "fingerprint", "comparison")
        }
    }
}
