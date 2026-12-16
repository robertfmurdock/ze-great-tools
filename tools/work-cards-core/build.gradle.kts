plugins {
    id("com.zegreatrob.tools.plugins.lint")
    id("com.zegreatrob.tools.plugins.library")
}

kotlin {
    jvm()
    js { nodejs() }
    compilerOptions { freeCompilerArgs.add("-Xexpect-actual-classes") }
}

publishing.publications.withType<MavenPublication>().configureEach {
    pom.description.set("Read, list and cross-reference Markdown work cards in a workspace.")
}

dependencies {
    commonMainImplementation(project(":git-adapter"))
}
