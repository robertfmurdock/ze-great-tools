plugins { base; id("com.zegreatrob.tools.fingerprint") }

val store = file(property("store")!!)
subprojects {
    group = "sample"
    pluginManager.withPlugin("maven-publish") {
        val publishing = extensions.getByType<PublishingExtension>()
        listOf("stage", "public", "central", "portal").forEach { destination ->
            publishing.repositories.maven {
                name = destination
                url = store.resolve(destination).toURI()
            }
        }
        apply(plugin = "signing")
        extensions.configure<SigningExtension> {
            useInMemoryPgpKeys(store.resolve("keys/release.asc").readText(), "")
            sign(publishing.publications)
        }
    }
}

listOf("assemble", "check").forEach { lifecycle ->
    tasks.named(lifecycle) { dependsOn(subprojects.map { it.path + ":" + lifecycle }) }
}
