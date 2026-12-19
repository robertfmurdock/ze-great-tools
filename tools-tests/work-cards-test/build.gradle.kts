import com.zegreatrob.tools.plugins.nativeCliTarget

plugins {
    id("com.zegreatrob.tools.plugins.lint")
    id("com.zegreatrob.tools.plugins.test-suite")
    id("org.jetbrains.kotlin.multiplatform")
}

group = "com.zegreatrob.tools"

kotlin {
    compilerOptions { optIn.add("com.zegreatrob.tools.InternalToolsApi") }
    jvmToolchain(21)
    project.nativeCliTarget()?.let { target ->
        target.compilations.getByName("main").defaultSourceSet.dependencies {
            if (target.name == "linuxX64") implementation(libs.okio)
        }
    }
    jvm()
    js { nodejs() }
}

dependencies {
    commonMainApi(libs.org.jetbrains.kotlin.kotlin.test)
    commonMainImplementation(libs.testmints.minassert)
    commonMainImplementation(libs.testmints.standard)
    commonMainImplementation(platform("com.zegreatrob.tools:dependency-bom"))
    commonMainImplementation("com.zegreatrob.tools:git-test")
    commonMainImplementation("com.zegreatrob.tools:git-adapter")
    commonTestImplementation("com.zegreatrob.tools:work-cards-core")
    "jvmMainApi"(libs.org.jetbrains.kotlin.kotlin.test.junit5)
    "jvmTestImplementation"("org.junit.jupiter:junit-jupiter-engine")
}

tasks.withType<Test>().configureEach { useJUnitPlatform() }
