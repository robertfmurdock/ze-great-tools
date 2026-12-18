plugins {
    id("com.zegreatrob.tools.plugins.lint")
    id("com.zegreatrob.tools.plugins.jvm")
    id("com.zegreatrob.tools.plugins.publish")
    `java-library`
}

java {
    withSourcesJar()
}

dependencies {
    api(project(":digger-core"))
    api(project(":digger-json"))
}

tasks {
    val javadocJar = register<Jar>("javadocJar") {
        archiveClassifier.set("javadoc")
        from("${rootDir.absolutePath}/javadocs")
    }

    publishing.publications {
        create<MavenPublication>("mavenJava") {
            from(components["java"])
            artifact(javadocJar)
        }
    }
}

publishing.publications.withType<MavenPublication>().configureEach {
    pom.description.set("Bundles dependencies for the Digger Gradle plugin. Apply the plugin in your build. Standalone use is unsupported.")
}
