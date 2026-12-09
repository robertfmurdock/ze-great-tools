@file:Suppress("UnstableApiUsage")

plugins {
    id("com.zegreatrob.tools.plugins.lint")
    id("com.zegreatrob.tools.plugins.test-suite")
    `java-gradle-plugin`
    id("org.jetbrains.kotlin.jvm")
}

testing {
    suites {
        register<JvmTestSuite>("functionalTest")
    }
}

configurations["functionalTestImplementation"].extendsFrom(configurations["testImplementation"])
val testedPlugin = configurations.create("testedPlugin") { isCanBeConsumed = false }

gradlePlugin {
    testSourceSets(sourceSets["test"], sourceSets["functionalTest"])
}

dependencies {
    testImplementation(libs.testmints.minassert)
    testImplementation(libs.testmints.standard)
    testImplementation(libs.org.jetbrains.kotlin.kotlin.test.junit5)
    testImplementation("com.zegreatrob.tools:tagger-gradle")
    testImplementation("org.junit.jupiter:junit-jupiter-api")
    testImplementation("org.junit.jupiter:junit-jupiter-engine")
    testImplementation("com.zegreatrob.tools:tagger-plugin")
    add("testedPlugin", "com.zegreatrob.tools:tagger-plugin")

    "functionalTestImplementation"(gradleTestKit())
    "functionalTestImplementation"(platform(libs.org.jetbrains.kotlinx.kotlinx.serialization.bom))
    "functionalTestImplementation"("com.zegreatrob.tools:tagger-test")
}

tasks {
    pluginUnderTestMetadata {
        pluginClasspath.from(testedPlugin)
    }
    "functionalTest" {
        dependsOn(gradle.includedBuild("tools").task(":tagger-plugin:assemble"))
        // Both suites launch TestKit builds that share tools → tools-plugins outputs; parallel runs can corrupt them.
        mustRunAfter(":digger-plugin-test:functionalTest")
    }
    check {
        dependsOn(testing.suites.named("functionalTest"))
    }
    withType<Test> {
        useJUnitPlatform()
        environment("GIT_CONFIG_GLOBAL", "/dev/null")
        environment("GIT_CONFIG_SYSTEM", "/dev/null")
        environment("GIT_CONFIG_COUNT", "0")
        environment("GIT_CONFIG_PARAMETERS", "")
    }
}
