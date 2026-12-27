@file:Suppress("UnstableApiUsage")

import org.gradle.api.attributes.java.TargetJvmEnvironment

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
val testedPlugin = configurations.create("testedPlugin") {
    isCanBeConsumed = false
    attributes {
        attribute(Category.CATEGORY_ATTRIBUTE, objects.named(Category.LIBRARY))
        attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
        attribute(TargetJvmEnvironment.TARGET_JVM_ENVIRONMENT_ATTRIBUTE, objects.named(TargetJvmEnvironment.STANDARD_JVM))
    }
}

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
