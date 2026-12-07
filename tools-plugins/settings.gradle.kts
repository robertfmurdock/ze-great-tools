pluginManagement {
    includeBuild("../tools-verification")
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}

rootProject.name = "tools-plugins"
include("dashboard-test-summary")
