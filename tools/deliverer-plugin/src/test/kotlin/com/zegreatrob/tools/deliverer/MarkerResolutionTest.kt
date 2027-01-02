package com.zegreatrob.tools.deliverer

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.gradle.testkit.runner.GradleRunner
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class MarkerResolutionTest {
    @TempDir
    lateinit var root: File

    @Test
    fun `the Deliverer marker aligns a pre-split Fingerprint request and runs both plugins`() = setup(object {
        val published = System.getProperty("delivery.version")
        val version = if (published == "unspecified") "6.9.1" else published
        val repository = root.resolve("repo")
        val marker = "com.zegreatrob.tools.deliverer"
        val descriptors = classpath("delivery.descriptors")
        val plugin = classpath("deliverer.plugins")
        val old = classpath("legacy.plugins").single { it.name.startsWith("fingerprint-plugin-") }

        // Comparison builds may run check at the baseline itself. Keep the old request lower there too.
        val previous = if (version.startsWith("6.2.0") || !version.startsWith("6.")) "0.0.1" else "6.2.0"

        fun artifact(name: String, release: String = version, suffix: String = "jar", group: String = "com.zegreatrob.tools"): File {
            val path = "${group.replace('.', '/')}/$name/$release"
            return repository.resolve(path).apply { mkdirs() }.resolve("$name-$release.$suffix")
        }

        fun descriptor(file: File, target: File) {
            target.writeText(file.readText().replace(published, version).replace("deliverer-plugin.jar", "deliverer-plugin-$version.jar"))
        }
    }) {
        descriptor(descriptors.single { it.parentFile.name == "delivererPluginMarkerMaven" }, artifact("$marker.gradle.plugin", suffix = "pom", group = marker))
        descriptor(descriptors.single { it.parentFile.name == "pluginMaven" && it.extension == "xml" }, artifact("deliverer-plugin", suffix = "pom"))
        descriptor(descriptors.single { it.name == "module.json" }, artifact("deliverer-plugin", suffix = "module"))
        plugin.single { it.name.startsWith("deliverer-plugin") }.copyTo(artifact("deliverer-plugin"))
        plugin.single { it.name.startsWith("deliverer-core") }.copyTo(artifact("deliverer-core"))
        val stdlib = plugin.single { it.name.startsWith("kotlin-stdlib-") }
        stdlib.copyTo(artifact("kotlin-stdlib", stdlib.name.removePrefix("kotlin-stdlib-").removeSuffix(".jar"), group = "org.jetbrains.kotlin"))
        old.copyTo(artifact("fingerprint-plugin", previous))
        classpath("fingerprint.plugins").single { it.name.startsWith("fingerprint-plugin") }.copyTo(artifact("fingerprint-plugin"))
        root.resolve("settings.gradle.kts").writeText(
            """
            pluginManagement {
                repositories { maven {
                    url = uri("repo")
                    metadataSources { gradleMetadata(); mavenPom(); artifact() }
                } }
            }
            rootProject.name = "upgrade"
            """.trimIndent(),
        )
        root.resolve("build.gradle.kts").writeText(
            """
            buildscript { dependencies { classpath("com.zegreatrob.tools:fingerprint-plugin:$previous") } }
            plugins { id("$marker") version "$version" }
            apply(plugin = "com.zegreatrob.tools.fingerprint")
            deliverer {
                candidateVersion.set("2")
                publication("example:library")
            }
            """.trimIndent(),
        )
    } exercise {
        GradleRunner.create().withProjectDir(root).withArguments("previewDelivery", "generateFingerprint", "buildEnvironment", "--offline").build()
    } verify { result ->
        result.output.contains("fingerprint-plugin:$previous -> $version").assertIsEqualTo(true)
        root.resolve("build/deliverer/plan.tsv").readLines().assertIsEqualTo(listOf("example:library\t2\tADVANCE\tuniform"))
        root.resolve("build/fingerprint.txt").readText().isNotBlank().assertIsEqualTo(true)
    }

    private fun classpath(name: String) = System.getProperty(name).split(File.pathSeparator).map(::File)
}
