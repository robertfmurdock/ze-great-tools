plugins {
    id("com.zegreatrob.tools.plugins.lint")
    id("com.zegreatrob.tools.plugins.mp")
}

kotlin {
    compilerOptions { optIn.add("com.zegreatrob.tools.InternalToolsApi") }
    if (providers.gradleProperty("nativeCli").isPresent) macosArm64()
    jvm()
    js { nodejs() }
}

dependencies {
    commonMainImplementation(platform(project(":dependency-bom")))
    commonMainImplementation(project(":git-adapter"))
    commonMainImplementation(kotlin("test"))
    commonMainImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-core")
    commonMainApi("org.jetbrains.kotlinx:kotlinx-coroutines-test")
}
