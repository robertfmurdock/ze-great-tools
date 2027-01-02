plugins {
    `java-platform`
    id("com.zegreatrob.tools.plugins.publish")
}

dependencies {
    constraints {
        api(project(":certifier-plugin"))
        api(project(":convention-config"))
        api(project(":deliverer-plugin"))
        api(project(":digger-core"))
        api(project(":digger-json"))
        api(project(":digger-model"))
        api(project(":digger-plugin"))
        api(project(":fingerprint-plugin"))
        api(project(":github-checks-plugin"))
        api(project(":npm-package-plugin"))
        api(project(":tagger-plugin"))
        api(project(":work-cards-plugin"))
    }
}

publishing {
    publications {
        create<MavenPublication>("bom") {
            from(components["javaPlatform"])
        }
    }
}
