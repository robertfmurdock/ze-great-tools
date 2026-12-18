plugins {
    id("com.zegreatrob.tools.plugins.lint")
    id("com.zegreatrob.tools.plugins.library")
}

kotlin {
    if (providers.gradleProperty("nativeCli").isPresent) {
        macosArm64()
    }
    jvm()
    js { nodejs() }
}

publishing.publications.withType<MavenPublication>().configureEach {
    pom.description.set("Provides the Kotlin InternalToolsApi opt-in marker for unsupported ze-great-tools implementation APIs.")
}
