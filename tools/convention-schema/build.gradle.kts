plugins {
    id("com.zegreatrob.tools.plugins.lint")
    id("com.zegreatrob.tools.plugins.jvm")
    id("org.jetbrains.kotlin.plugin.serialization") version embeddedKotlinVersion
}

kotlin {
    compilerOptions { optIn.add("com.zegreatrob.tools.InternalToolsApi") }
}

dependencies {
    implementation(platform(project(":plugin-dependency-bom")))
    implementation(project(":tagger-json"))
    implementation(project(":digger-json"))
    testImplementation(project(":digger-core"))
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json")
    testImplementation(kotlin("test-junit5", embeddedKotlinVersion))
    testImplementation(libs.testmints.minassert)
    testImplementation(libs.testmints.standard)
    testImplementation(libs.com.networknt.json.schema.validator)
}

tasks {
    withType<Test>().configureEach {
        useJUnitPlatform()
    }
}

tasks.register<JavaExec>("generateConventionSchemas") {
    group = "build"
    description = "Generates JSON schemas for the Tagger, Digger, and shared convention files"
    val outputDirectory = layout.buildDirectory.dir("schemas")
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass = "com.zegreatrob.tools.conventions.schema.WriteConventionSchemasKt"
    argumentProviders.add(CommandLineArgumentProvider { listOf(outputDirectory.get().asFile.absolutePath) })
    outputs.dir(outputDirectory)
}
