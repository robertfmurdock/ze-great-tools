plugins {
    id("com.zegreatrob.tools.plugins.lint")
    id("com.zegreatrob.tools.plugins.test-suite")
    id("org.jetbrains.kotlin.multiplatform")
}

group = "com.zegreatrob.tools"

kotlin {
    compilerOptions { optIn.add("com.zegreatrob.tools.InternalToolsApi") }
    jvm()
    js { nodejs() }
    sourceSets.all { languageSettings.optIn("kotlin.uuid.ExperimentalUuidApi") }
}

dependencies {
    commonTestImplementation("com.zegreatrob.tools:digger-json")
    commonTestImplementation(platform(libs.org.jetbrains.kotlinx.kotlinx.serialization.bom))
    commonTestImplementation("org.jetbrains.kotlinx:kotlinx-serialization-json")
    commonTestImplementation(libs.testmints.minassert)
    commonTestImplementation(libs.testmints.standard)
    commonTestImplementation(libs.org.jetbrains.kotlin.kotlin.test)
    "jvmTestImplementation"(libs.org.jetbrains.kotlin.kotlin.test.junit5)
}

tasks {
    withType<Test> {
        useJUnitPlatform()
    }
}
