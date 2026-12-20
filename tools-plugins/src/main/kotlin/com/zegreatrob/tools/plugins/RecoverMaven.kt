package com.zegreatrob.tools.plugins

import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.services.BuildService
import org.gradle.api.services.BuildServiceParameters
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.options.Option
import org.gradle.work.DisableCachingByDefault
import java.io.IOException
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.security.MessageDigest
import java.time.Duration
import java.util.Base64

abstract class RecoverySession : BuildService<BuildServiceParameters.None> {
    internal var delivery: CentralDelivery? = null

    fun delivered() {
        delivery?.record("success")
    }

    internal var plan: Map<String, ByteArray>? = null

    fun verifiedFiles() = checkNotNull(plan) { "Check staging, Portal and propagation before confirming --staging-clear" }
}

@DisableCachingByDefault(because = "Checks the current contents of Maven Central")
abstract class PreviewMavenRecovery : DefaultTask() {
    @get:Input
    @get:Option(option = "bom", description = "Published Tools BOM version")
    abstract val bom: Property<String>

    @get:Input
    @get:Option(option = "staging-clear", description = "Confirm no pending staging, Portal deployment, propagation or concurrent publisher")
    abstract val stagingClear: Property<Boolean>

    @get:Internal abstract val session: Property<RecoverySession>

    @TaskAction
    fun preview() {
        val version = bom.get()
        val client = HttpClient.newHttpClient()
        val result = recovery(version, { downloadArchive(it, temporaryDir) }, temporaryDir.resolve("verified")) { path ->
            client.centralDigest(path)
        }
        result.states.forEach { (gav, status) -> logger.quiet("$gav $status ${result.problems[gav].orEmpty()}") }
        logger.quiet("Only BOM dependencies are considered. Earlier versions were retained deliberately.")
        logger.quiet("Check Central staging, Portal and propagation before retry. Partial or conflicting publications require investigation.")
        val eligible = runCatching { result.retryFiles() }
        logger.quiet(eligible.fold({ "${it.size} files eligible after staging confirmation" }, { "Blocked: ${it.message}" }))
        if (stagingClear.get()) session.get().plan = eligible.getOrThrow()
    }
}

private fun HttpClient.centralDigest(path: String): String? {
    val request = HttpRequest.newBuilder(URI("https://repo.maven.apache.org/maven2/$path"))
        .timeout(Duration.ofSeconds(60)).GET().build()
    val response = send(request, HttpResponse.BodyHandlers.ofByteArray())
    return when (response.statusCode()) {
        404 -> null
        200 -> MessageDigest.getInstance("SHA-256").digest(response.body()).toHexString()
        else -> throw IOException("Central returned ${response.statusCode()} for $path")
    }
}

@DisableCachingByDefault(because = "Writes verified files to a fresh Sonatype staging repository")
abstract class UploadMavenRecovery : DefaultTask() {
    @get:Internal abstract val destination: Property<URI>

    @get:Internal abstract val session: Property<RecoverySession>

    @TaskAction
    fun upload() {
        val files = session.get().verifiedFiles()
        if (files.isEmpty()) return
        val target = destination.get().toString().trimEnd('/')
        require(target.matches(Regex("https://ossrh-staging-api[.]central[.]sonatype[.]com/service/local/staging/deployByRepositoryId/[a-zA-Z0-9._-]+")))
        val user = requireNotNull(System.getenv("SONATYPE_USERNAME"))
        val password = requireNotNull(System.getenv("SONATYPE_PASSWORD"))
        val auth = Base64.getEncoder().encodeToString("$user:$password".toByteArray())
        val client = HttpClient.newHttpClient()
        files.forEach { (path, file) ->
            val request = HttpRequest.newBuilder(URI("$target/$path"))
                .timeout(Duration.ofMinutes(2))
                .header("Authorization", "Basic $auth")
                .PUT(HttpRequest.BodyPublishers.ofByteArray(file)).build()
            val response = client.send(request, HttpResponse.BodyHandlers.discarding())
            check(response.statusCode() in 200..299) { "Upload failed for $path. Inspect staging before retry." }
        }
        logger.quiet("Staged ${files.size} original files. Repeat preview after Central propagation.")
    }
}

internal class CentralDelivery(private val sha: String, private val version: String) {
    fun record(state: String) {
        gh("api", "repos/$REPO/statuses/$sha", "--silent", "-f", "context=distribution/$version/Central", "-f", "state=$state")
    }
}

@DisableCachingByDefault(because = "Preflights the published deployment against Central")
abstract class PrepareCentralDistribution : DefaultTask() {
    @get:Internal abstract val session: Property<RecoverySession>

    @get:Input abstract val versionName: Property<String>

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val staged: DirectoryProperty

    @get:Input
    @get:Option(option = "staging-clear", description = "Retry only missing coordinates after checking staging and propagation")
    abstract val stagingClear: Property<Boolean>

    @TaskAction
    fun prepare() {
        val release = StagedRelease(staged.get().asFile, versionName.get())
        val archive = release.central(temporaryDir)
        val current = session.get()
        if (archive == null) {
            current.plan = emptyMap()
            return
        }
        val status = distributionStatuses(archive.version)[Channel.Central]
        current.plan = distribution(archive, status, stagingClear.get(), HttpClient.newHttpClient()::centralDigest)
        if (status != "success" || stagingClear.get()) {
            val delivery = CentralDelivery(archive.sha, archive.version)
            if (current.verifiedFiles().isNotEmpty()) delivery.record("pending")
            current.delivery = delivery
        }
    }
}
