@file:Suppress("UnstableApiUsage")

import com.zegreatrob.tools.plugins.nativeCliTarget

plugins {
    id("com.zegreatrob.tools.plugins.lint")
    id("com.zegreatrob.tools.plugins.library")
}

group = "com.zegreatrob.tools"

kotlin {
    project.nativeCliTarget()?.let { target ->
        if (target.name == "linuxX64") target.compilations.getByName("main").cinterops.create("launch")
    }
    compilerOptions { optIn.add("com.zegreatrob.tools.InternalToolsApi") }
    jvm()
    js {
        nodejs {
            testTask {
                useMocha { timeout = "10s" }
                environment("GIT_CONFIG_GLOBAL", "/dev/null")
                environment("GIT_CONFIG_SYSTEM", "/dev/null")
                environment("GIT_CONFIG_COUNT", "0")
                environment("GIT_CONFIG_PARAMETERS", "")
            }
        }
    }
    sourceSets.all { languageSettings.optIn("kotlin.time.ExperimentalTime") }
}

dependencies {
    commonMainApi(project(":tools-annotations"))
    commonMainApi(platform(project(":plugin-dependency-bom")))
    commonTestImplementation(kotlin("test", embeddedKotlinVersion))
    commonTestImplementation(project(":git-test"))
    commonTestImplementation(libs.testmints.minassert)
    commonTestImplementation(libs.testmints.standard)
    commonTestImplementation(libs.testmints.async)
    "jvmTestImplementation"(kotlin("test-junit5", embeddedKotlinVersion))
}

tasks {
    named<Test>("jvmTest") {
        useJUnitPlatform()
        environment("GIT_CONFIG_GLOBAL", "/dev/null")
        environment("GIT_CONFIG_SYSTEM", "/dev/null")
        environment("GIT_CONFIG_COUNT", "0")
        environment("GIT_CONFIG_PARAMETERS", "")
    }
}

publishing.publications.withType<MavenPublication>().configureEach {
    pom.description.set("Runs Git commands for ze-great-tools plugins and CLIs. GitStatus is part of Tagger version diagnostics. Standalone Git access is unsupported.")
}
