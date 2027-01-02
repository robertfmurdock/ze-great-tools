@file:Suppress("UnstableApiUsage")

import java.nio.charset.Charset
import java.util.*

plugins {
    id("com.zegreatrob.tools.plugins.lint")
    id("com.zegreatrob.tools.plugins.jvm")
    `java-gradle-plugin`
    alias(libs.plugins.com.gradle.plugin.publish)
}

testing {
    suites {
        register<JvmTestSuite>("functionalTest") {
            gradlePlugin.testSourceSets(sources)
        }
    }
}

kotlin.sourceSets {
    named("test") { kotlin.srcDir("src/sharedTest/kotlin") }
    named("functionalTest") { kotlin.srcDir("src/sharedTest/kotlin") }
}

configurations["functionalTestImplementation"].extendsFrom(configurations["testImplementation"])

dependencies {
    api(project(":deliverer-plugin"))
    compileOnly(gradleApi())
    testImplementation(kotlin("test-junit5", embeddedKotlinVersion))
    testImplementation(libs.testmints.minassert)
    testImplementation(libs.testmints.standard)
    testRuntimeOnly(gradleApi())
    "functionalTestImplementation"(gradleTestKit())
    "functionalTestImplementation"(platform(libs.org.junit.junit.bom))
}

gradlePlugin {
    website.set("https://github.com/robertfmurdock/ze-great-tools")
    vcsUrl.set("https://github.com/robertfmurdock/ze-great-tools")
    plugins {
        create("fingerprint") {
            id = "com.zegreatrob.tools.fingerprint"
            implementationClass = "com.zegreatrob.tools.FingerprintPlugin"
            displayName = "Fingerprint Plugin"
            description = "This plugin will generate a fingerprint based on all the production code in a project. This is in early development, buyer beware."
            tags.addAll("git", "changes", "dependencies", "fingerprint")
        }
    }
}

tasks {
    "compileFunctionalTestKotlin" {
        dependsOn("compileKotlin")
    }
    check {
        dependsOn(testing.suites.named("functionalTest"))
    }
    named<Test>("functionalTest") {
        // Test builds resolve the Kotlin Gradle plugin from Maven Central. Keeping their Gradle User Home
        // under ours lets CI's setup-gradle cache restore those downloads instead of fetching them every run.
        jvmArgumentProviders += TestKitHome(gradle.gradleUserHomeDir.resolve("test-kit/fingerprint-plugin"))
    }
    publish { finalizedBy("::closeAndReleaseSonatypeStagingRepository") }
    withType(Test::class) {
        useJUnitPlatform()
        environment("GIT_CONFIG_GLOBAL", "/dev/null")
        environment("GIT_CONFIG_SYSTEM", "/dev/null")
        environment("GIT_CONFIG_COUNT", "0")
        environment("GIT_CONFIG_PARAMETERS", "")
    }
}
tasks.withType<Jar> {
    manifest {
        attributes["Implementation-Version"] = project.version
    }
}
signing {
    val signingKey: String? = project.findProperty("signingKey") as String?
    val signingPassword: String? = project.findProperty("signingPassword") as String?

    if (signingKey != null) {
        val decodedKey = Base64.getDecoder().decode(signingKey).toString(Charset.defaultCharset())
        useInMemoryPgpKeys(
            decodedKey,
            signingPassword
        )
    }
    sign(publishing.publications)
}

publishing.publications.withType<MavenPublication>().configureEach {
            val scmUrl = "https://github.com/robertfmurdock/ze-great-tools"

            pom.name.set(project.name)
            pom.description.set(project.name)
            pom.url.set(scmUrl)

            pom.licenses {
                license {
                    name.set("MIT License")
                    url.set("$scmUrl/blob/main/LICENSE")
                    distribution.set("repo")
                }
            }
            pom.developers {
                developer {
                    id.set("robertfmurdock")
                    name.set("Rob Murdock")
                    email.set("rob@continuousexcellence.io")
                }
            }
            pom.scm {
                url.set(scmUrl)
                connection.set("git@github.com:robertfmurdock/ze-great-tools.git")
                developerConnection.set("git@github.com:robertfmurdock/ze-great-tools.git")
            }
}

testing.suites.named<JvmTestSuite>("functionalTest") {
    targets.all {
        testTask.configure {
            useJUnitPlatform { excludeTags("selective-rehearsal") }
            val plugins = files(tasks.jar, configurations.runtimeClasspath)
            inputs.files(plugins).withNormalizer(ClasspathNormalizer::class.java)
            jvmArgumentProviders.add(CommandLineArgumentProvider { listOf("-Dfingerprint.plugins=${plugins.asPath}") })
        }
    }
}

val rehearsalPlugins = configurations.create("rehearsalPlugins") {
    isCanBeConsumed = false
    attributes.attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
}
dependencies {
    rehearsalPlugins(project(":tagger-plugin"))
}

testing.suites.named<JvmTestSuite>("functionalTest") {
    val suite = this
    tasks.register<Test>("rehearseSelectiveRelease") {
        group = "verification"
        description = "Rehearse signed composite recovery against local registries"
        testClassesDirs = suite.sources.output.classesDirs
        classpath = suite.sources.runtimeClasspath
        // Dashboard schedules every XML producer, even outside check.
        reports.junitXml.required.set(false)
        useJUnitPlatform { includeTags("selective-rehearsal") }
        val plugins = files(tasks.jar, configurations.runtimeClasspath, rehearsalPlugins)
        inputs.files(plugins).withNormalizer(ClasspathNormalizer::class.java)
        jvmArgumentProviders.add(CommandLineArgumentProvider { listOf("-Drehearsal.plugins=${plugins.asPath}") })
    }
}

class TestKitHome(@get:Internal val directory: File) : CommandLineArgumentProvider {
    override fun asArguments() = listOf("-Dorg.gradle.testkit.dir=$directory")
}
