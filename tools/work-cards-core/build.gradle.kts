plugins {
    id("com.zegreatrob.tools.plugins.lint")
    id("com.zegreatrob.tools.plugins.library")
}

kotlin {
    if (providers.gradleProperty("nativeCli").isPresent) macosArm64()
    jvm()
    js { nodejs() }
    compilerOptions {
        optIn.add("com.zegreatrob.tools.InternalToolsApi")
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }
}

dependencies {
    commonMainApi(project(":tools-annotations"))
    commonMainImplementation(project(":git-adapter"))
}

publishing.publications.withType<MavenPublication>().configureEach {
    pom.description.set("Reads and cross-references Markdown work cards. Use the Work Cards Gradle plugin or CLI. WorkCardListStatus supports typed task configuration. Standalone use is unsupported.")
}
