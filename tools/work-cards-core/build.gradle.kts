plugins {
    id("com.zegreatrob.tools.plugins.lint")
    id("com.zegreatrob.tools.plugins.jvm")
    id("com.zegreatrob.tools.plugins.publish")
}

java {
    withSourcesJar()
    withJavadocJar()
}

publishing.publications {
    create<MavenPublication>("mavenJava") {
        from(components["java"])
        pom.description.set("Read, list and cross-reference Markdown work cards in a workspace.")
    }
}

kotlin.sourceSets.main { kotlin.srcDir("src/jvmMain/kotlin") }
