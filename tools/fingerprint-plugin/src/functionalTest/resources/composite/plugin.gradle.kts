import com.zegreatrob.tools.publicationDependency

plugins { id("com.gradle.plugin-publish") version "2.2.1" }

gradlePlugin {
    website.set("https://example.org")
    vcsUrl.set("https://example.org/repo")
    plugins.create("example") {
        id = "sample." + project.name
        implementationClass = "sample.Example"
        displayName = "Example"
        description = "Example plugin"
        tags.add("example")
    }
}
publishing.publications.withType<MavenPublication>().configureEach {
    if (name.endsWith("PluginMarkerMaven")) pom.name.set("Producer")
}
if (name == "action") {
    val processor = publicationDependency("sample:processor")
    dependencies { constraints { runtimeOnly(processor) } }
    tasks.processResources {
        inputs.property("processor", processor)
        filesMatching("request.txt") { expand("processor" to processor) }
    }
}
