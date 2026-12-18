rootProject.name = "tagger-native"

dependencyResolutionManagement {
    repositories { mavenCentral() }
    versionCatalogs {
        create("libs") { from(files("../../command-line-tools/gradle/libs.versions.toml")) }
        create("toolsLibs") { from(files("../../tools/gradle/libs.versions.toml")) }
    }
}
