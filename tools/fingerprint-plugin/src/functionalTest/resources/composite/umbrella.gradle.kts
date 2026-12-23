import com.zegreatrob.tools.publicationDependency
plugins { `java-platform`; `maven-publish` }
dependencies {
    constraints {
        listOf("processor", "library", "action", "logs").forEach { api(publicationDependency("sample:$it")) }
    }
}
publishing { publications.create<MavenPublication>("main") { from(components["javaPlatform"]) } }
