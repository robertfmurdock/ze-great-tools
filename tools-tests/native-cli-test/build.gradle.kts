plugins {
    id("com.zegreatrob.tools.plugins.lint")
    id("com.zegreatrob.tools.plugins.test-suite")
    id("org.jetbrains.kotlin.jvm")
}

group = "com.zegreatrob.tools"

kotlin { jvmToolchain(21) }

dependencies {
    implementation(platform(libs.testmints.bom))
    implementation(libs.testmints.minassert)
    implementation(libs.testmints.standard)
    implementation(libs.org.jetbrains.kotlin.kotlin.test.junit5)
}
