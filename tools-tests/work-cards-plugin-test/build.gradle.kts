@file:Suppress("UnstableApiUsage")

import org.gradle.api.attributes.java.TargetJvmEnvironment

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

val testedPlugin = configurations.create("testedPlugin") {
    isCanBeConsumed = false
    attributes {
        attribute(Category.CATEGORY_ATTRIBUTE, objects.named(Category.LIBRARY))
        attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
        attribute(TargetJvmEnvironment.TARGET_JVM_ENVIRONMENT_ATTRIBUTE, objects.named(TargetJvmEnvironment.STANDARD_JVM))
    }
}

gradlePlugin {
    testSourceSets(sourceSets["functionalTest"])
}

dependencies {
    "functionalTestImplementation"(gradleTestKit())
    "functionalTestImplementation"("com.zegreatrob.tools:work-cards-test")
    "functionalTestImplementation"(libs.testmints.minassert)
    "functionalTestImplementation"(libs.testmints.standard)
    "functionalTestImplementation"("org.junit.jupiter:junit-jupiter-engine")
    add("testedPlugin", "com.zegreatrob.tools:work-cards-plugin")
}

tasks {
    pluginUnderTestMetadata {
        pluginClasspath.from(testedPlugin)
    }
    check {
        dependsOn(testing.suites.named("functionalTest"))
    }
    withType<Test>().configureEach {
        useJUnitPlatform()
    }
}
