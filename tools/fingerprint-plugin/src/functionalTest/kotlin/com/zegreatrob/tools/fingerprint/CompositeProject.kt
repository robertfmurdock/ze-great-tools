package com.zegreatrob.tools.fingerprint

import org.gradle.testkit.runner.GradleRunner
import java.io.File

internal val compositeTemplate = File(requireNotNull(FingerprintFunctionalTestBase::class.java.getResource("/composite")).toURI())

internal val compositeRoot = compositeTemplate.resolve("build.gradle.kts").readText()

internal val cleanCompositeEnvironment get() = System.getenv().filterKeys { name ->
    listOf("GH_", "GITHUB_", "GRADLE_PUBLISH_", "SONATYPE_", "FINGERPRINT_", "VERIFIED_AGGREGATE").none { name.startsWith(it) }
}

internal fun File.writeComposite(
    rootBuild: String = compositeRoot,
    producerBuild: String = compositeTemplate.resolve("publishing.gradle.kts").readText(),
) {
    fun copy(from: String, to: String = from) = compositeTemplate.resolve(from).copyTo(resolve(to))
    for (build in listOf("", "libraries/", "plugins/")) {
        copy(build + "settings.gradle.kts")
        if (build.isNotEmpty()) resolve(build + "build.gradle.kts").writeText(producerBuild)
    }
    resolve("build.gradle.kts").writeText(rootBuild)
    for (name in listOf("library", "processor")) {
        copy("library.gradle.kts", "libraries/$name/build.gradle.kts")
        source(name).apply { parentFile.mkdirs() }.writeText("original $name")
    }
    copy("GenerateMessage.java", "libraries/processor/src/main/java/sample/GenerateMessage.java")
    resolve("libraries/processor/src/main/resources/META-INF/services/javax.annotation.processing.Processor")
        .apply { parentFile.mkdirs() }.writeText("sample.GenerateMessage")
    copy("umbrella.gradle.kts", "libraries/umbrella/build.gradle.kts")
    for (name in listOf("action", "logs")) {
        copy("plugin.gradle.kts", "plugins/$name/build.gradle.kts")
        copy("Example.java", "plugins/$name/src/main/java/sample/Example.java")
        resolve("plugins/$name/src/main/resources/request.txt").apply { parentFile.mkdirs() }
            .writeText(if (name == "action") "${'$'}processor" else "logs")
    }
    resolve(".gitignore").writeText("build/\n.gradle/\n.kotlin/\n")
}

internal fun File.source(name: String) = resolve("libraries/$name/src/main/resources/$name.txt")

internal fun File.consume(version: String, localStaging: Boolean = false): List<String> {
    val plugins = if (localStaging) "central" else "portal"

    fun consumer(name: String, task: String): List<String> {
        val dir = resolve("consumer-$version-$name").apply { mkdirs() }
        dir.resolve("settings.gradle").writeText("""pluginManagement { repositories { maven { url = new File(settingsDir.parentFile, '$plugins') } } }""")
        if (name == "action") {
            compositeTemplate.resolve("consumer.gradle").copyTo(dir.resolve("build.gradle"))
            compositeTemplate.resolve("ReadOutputs.java").copyTo(dir.resolve("src/main/java/ReadOutputs.java"))
        } else {
            dir.resolve("build.gradle").writeText("""plugins { id 'sample.logs' version '1.0.0' }""")
        }
        val runner = GradleRunner.create().withProjectDir(dir).withEnvironment(cleanCompositeEnvironment)
        if (!localStaging) runner.withTestKitDir(dir.resolve("home"))
        return runner
            .withArguments(task, "-Pumbrella=$version", "--offline", "--no-build-cache", "--no-watch-fs", "-q")
            .build().output.trim().lines()
    }
    return consumer("action", "readOutputs") + consumer("logs", "logExample")
}
