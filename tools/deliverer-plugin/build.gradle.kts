plugins {
    id("com.zegreatrob.tools.plugins.lint")
    id("com.zegreatrob.tools.plugins.jvm")
    `java-gradle-plugin`
    alias(libs.plugins.com.gradle.plugin.publish)
    id("com.zegreatrob.tools.plugins.publish")
}

val companions = listOf("tagger", "fingerprint").associateWith { name ->
    configurations.create("${name}Plugin") {
        isCanBeConsumed = false
        attributes.attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
        dependencies.add(project.dependencies.project(mapOf("path" to ":${name}-plugin")))
    }
}

tasks.test {
    companions.forEach { (name, configuration) ->
        val plugins = files(configuration)
        inputs.files(plugins).withNormalizer(ClasspathNormalizer::class.java)
        jvmArgumentProviders.add(CommandLineArgumentProvider { listOf("-D$name.plugins=${plugins.asPath}") })
    }
    useJUnitPlatform()
    environment("GIT_CONFIG_GLOBAL", "/dev/null")
    environment("GIT_CONFIG_SYSTEM", "/dev/null")
    environment("GIT_CONFIG_COUNT", "0")
    environment("GIT_CONFIG_PARAMETERS", "")
    val plugin = files(tasks.jar, configurations.runtimeClasspath)
    inputs.files(plugin).withNormalizer(ClasspathNormalizer::class.java)
    jvmArgumentProviders.add(CommandLineArgumentProvider { listOf("-Ddeliverer.plugins=${plugin.asPath}") })
}

dependencies {
    api(project(":deliverer-core"))
    // A pre-split Fingerprint JAR would shadow the relocated classes. Only align it when requested.
    constraints { api(project(":fingerprint-plugin")) }
    testImplementation(kotlin("test-junit5", embeddedKotlinVersion))
    testImplementation(libs.testmints.minassert)
    testImplementation(libs.testmints.standard)
}

gradlePlugin {
    website.set("https://github.com/robertfmurdock/ze-great-tools")
    vcsUrl.set("https://github.com/robertfmurdock/ze-great-tools")
    plugins.register("deliverer") {
        id = "com.zegreatrob.tools.deliverer"
        implementationClass = "com.zegreatrob.tools.deliverer.DelivererPlugin"
        displayName = "Deliverer"
        description = "Plan selective Maven publication and recover approved deliveries."
        tags.addAll("publishing", "maven", "release")
    }
}

val legacyCaller = sourceSets.create("legacyCaller")
configurations.named(legacyCaller.compileClasspathConfigurationName) {
    resolutionStrategy.useGlobalDependencySubstitutionRules.set(false)
}
dependencies {
    // Historical ABI fixture. Keep this version fixed when updating the dependency catalog.
    add(legacyCaller.compileOnlyConfigurationName, "com.zegreatrob.tools:fingerprint-plugin:6.2.0")
    testImplementation(legacyCaller.output)
}

tasks.test {
    val original = files(legacyCaller.compileClasspath)
    inputs.files(original).withNormalizer(ClasspathNormalizer::class.java)
    jvmArgumentProviders.add(CommandLineArgumentProvider { listOf("-Dlegacy.plugins=${original.asPath}") })

    val descriptors = files(
        tasks.named("generatePomFileForDelivererPluginMarkerMavenPublication"),
        tasks.named("generatePomFileForPluginMavenPublication"),
        tasks.named("generateMetadataFileForPluginMavenPublication"),
    )
    inputs.files(descriptors).withPathSensitivity(PathSensitivity.RELATIVE)
    systemProperty("delivery.version", project.version.toString())
    jvmArgumentProviders.add(CommandLineArgumentProvider { listOf("-Ddelivery.descriptors=${descriptors.asPath}") })
}
