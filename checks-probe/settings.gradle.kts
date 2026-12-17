pluginManagement {
    includeBuild("../tools")
    repositories {
        mavenCentral()
        gradlePluginPortal()
    }
}
rootProject.name = "checks-probe"
include("api", "web")
