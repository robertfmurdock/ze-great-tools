plugins {
    id("com.zegreatrob.tools.plugins.lint")
    id("com.zegreatrob.tools.plugins.jvm")
    id("com.zegreatrob.tools.plugins.publish")
}

java {
    withSourcesJar()
    withJavadocJar()
}

dependencies {
    compileOnly(gradleApi())
    implementation(project(":work-cards-core"))
}

publishing.publications {
    create<MavenPublication>("mavenJava") {
        from(components["java"])
        pom.description.set("Shared agent skill installation for the Tools Gradle plugins. Apply a participating plugin to use it.")
    }
}
