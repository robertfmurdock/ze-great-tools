pluginManagement {
    // Dashboard is part of the plugin build and configures before the root project.
    val requested = gradle.startParameter.taskNames.singleOrNull()?.removePrefix(":")
    if (requested == "releaseAndDistribute" || requested == "distributeRelease") {
        gradle.extensions.add("publishBeforeDistribution", requested == "releaseAndDistribute")
    }

    includeBuild("tools-plugins")
    includeBuild("tools-verification")
    repositories {
        gradlePluginPortal {
            content {
                includeGroupAndSubgroups("org.jetbrains.kotlin")
                includeGroupAndSubgroups("org.jmailen.gradle")
                includeGroupAndSubgroups("nl.littlerobots")
                includeGroupAndSubgroups("io.sdkman")
                includeGroupAndSubgroups("org.gradle.crypto")
                includeGroup("gradle.plugin.org.gradle.crypto")
                includeGroup("org.gradle.plugin")
                includeGroupAndSubgroups("io.github.gradle")
                includeGroup("io.github.gradle-nexus")
                includeGroup("io.github.gradle-nexus.publish-plugin")
                includeGroupAndSubgroups("com.gradle")
                includeGroup("com.gradle.plugin-publish")
            }
        }
        mavenCentral()
    }
}

plugins {
    id("com.gradle.develocity") version "3.17.6"
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}

rootProject.name = "ze-great-tools"

includeBuild("tools-plugins")
includeBuild("tools")
includeBuild("tools-tests")
includeBuild("command-line-tools")

develocity {
    buildScan {
        publishing.onlyIf { System.getenv("CI").isNullOrBlank().not() }
        termsOfUseUrl = "https://gradle.com/help/legal-terms-of-use"
        termsOfUseAgree = "yes"
        tag("CI")
    }
}

buildCache {
    local {
        isEnabled = true
    }
}
