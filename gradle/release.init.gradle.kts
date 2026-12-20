// The release graph spans builds. Only the Gradle publishers need registry and signing secrets.
gradle.beforeProject {
    tasks.configureEach {
        if (this is ProcessForkOptions) {
            environment.keys.removeAll {
                it.startsWith("SONATYPE_") || it.startsWith("GRADLE_PUBLISH_") || it.startsWith("ORG_GRADLE_PROJECT_signing")
            }
        }
    }
}
