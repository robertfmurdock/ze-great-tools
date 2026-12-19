import com.zegreatrob.tools.plugins.nativeCliTarget

plugins {
    id("com.zegreatrob.tools.plugins.lint")
    id("com.zegreatrob.tools.plugins.library")
}

kotlin {
    project.nativeCliTarget()
    jvm()
    js { nodejs() }
}

publishing.publications.withType<MavenPublication>().configureEach {
    pom.description.set("Provides the Kotlin InternalToolsApi opt-in marker for unsupported ze-great-tools implementation APIs.")
}
