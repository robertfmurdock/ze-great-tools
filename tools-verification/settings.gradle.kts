dependencyResolutionManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal {
            content { includeGroup("org.jmailen.gradle") }
        }
    }
}

rootProject.name = "tools-verification"
include("lint")
include("markdown-links")
include("fingerprint-bootstrap")
