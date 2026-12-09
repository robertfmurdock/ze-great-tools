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

val testedPlugin = configurations.create("testedPlugin") { isCanBeConsumed = false }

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
    withType<Test> {
        useJUnitPlatform()
    }
}
