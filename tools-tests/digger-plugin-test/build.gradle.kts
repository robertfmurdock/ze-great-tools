@file:Suppress("UnstableApiUsage")

plugins {
    id("com.zegreatrob.tools.plugins.lint")
    id("com.zegreatrob.tools.plugins.test-suite")
    `java-gradle-plugin`
    id("org.jetbrains.kotlin.jvm")
}

kotlin {
    compilerOptions { optIn.add("com.zegreatrob.tools.InternalToolsApi") }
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
    testImplementation("com.zegreatrob.tools:digger-gradle")
    testImplementation("org.junit.jupiter:junit-jupiter-api")
    testImplementation("org.junit.jupiter:junit-jupiter-engine")
    testImplementation("com.zegreatrob.tools:digger-plugin")
    add("testedPlugin", "com.zegreatrob.tools:digger-plugin")

    "functionalTestImplementation"(gradleTestKit())
    "functionalTestImplementation"("com.zegreatrob.tools:digger-test")
}

tasks {
    pluginUnderTestMetadata {
        pluginClasspath.from(testedPlugin)
    }
    "functionalTest" {
        dependsOn(gradle.includedBuild("tools").task(":digger-plugin:assemble"))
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
