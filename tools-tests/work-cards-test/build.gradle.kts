plugins {
    id("com.zegreatrob.tools.plugins.lint")
    id("com.zegreatrob.tools.plugins.test-suite")
    id("org.jetbrains.kotlin.jvm")
    `java-library`
}

group = "com.zegreatrob.tools"

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation(platform(libs.testmints.bom))
    implementation(libs.testmints.minassert)
    implementation(libs.testmints.standard)
    api(libs.org.jetbrains.kotlin.kotlin.test.junit5)
    testImplementation("com.zegreatrob.tools:work-cards-core")
    testImplementation("org.junit.jupiter:junit-jupiter-engine")
}

tasks.withType<Test> {
    useJUnitPlatform()
}
