package com.zegreatrob.tools.plugins

import com.zegreatrob.tools.archive.readPom
import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import org.w3c.dom.Element
import java.io.File
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.security.MessageDigest
import java.time.Duration

internal const val DASHBOARD_RECORD = "dashboard-publication.tsv"
private const val MODULE = "dashboard-test-summary"
private const val IMPLEMENTATION = "com.zegreatrob.tools:$MODULE"

internal data class DashboardPayload(val jar: String, val declaration: String, val pom: String, val variants: String) {
    fun record(version: String) = "dashboard-v1\t$version\t$jar\t$declaration\t$pom\t$variants\n"
}

internal fun dashboardChoice(
    next: String,
    previous: PublicationVersions?,
    candidate: DashboardPayload,
    verified: (String) -> DashboardPayload?,
): String {
    if (previous == null) return next
    val origin = previous.dashboardVersion()
    return if (verified(origin) == candidate) origin else next
}

internal fun verifyDashboardDelivery(
    origin: String,
    archived: DashboardPayload,
    history: DeliveryHistory,
    resolve: () -> DashboardPayload,
): DashboardPayload {
    require(history.dashboardDelivered) { "Unconfirmed Dashboard delivery at $origin. Check pending reviews and retry at the origin." }
    require(resolve() == archived) { "Public Dashboard differs from GitHub release $origin" }
    return archived
}

private fun String.sha256() = MessageDigest.getInstance("SHA-256").digest(toByteArray()).toHexString()

internal fun verifyDashboardMarker(marker: File, version: String) {
    val id = dashboard.name
    val pom = readPom(marker)
    fun Element.children() = (0 until childNodes.length).mapNotNull { childNodes.item(it) as? Element }
    val fields = pom.children()
    fun field(name: String) = fields.single { it.tagName == name }.textContent
    require(field("groupId") == id && field("artifactId") == "$id.gradle.plugin" && field("version") == version)
    val dependency = fields.single { it.tagName == "dependencies" }.children().single()
    require(dependency.tagName == "dependency")
    require(
        dependency.children().map { it.tagName to it.textContent } == listOf(
            "groupId" to "com.zegreatrob.tools",
            "artifactId" to MODULE,
            "version" to version,
        ),
    ) { "Unexpected Dashboard marker dependency at $version" }
}

private fun dashboardPayload(version: String, directory: File, declaration: String): DashboardPayload {
    verifyDashboardMarker(directory.resolve("marker.xml"), version)
    val pom = directory.resolve("pom-default.xml")
    pomReferences(pom, IMPLEMENTATION, version) { null }
    val jar = "$MODULE-$version.jar"
    val hash = directory.resolve(jar).digest()
    val metadata = JsonSlurper().parse(directory.resolve("module.json")) as Map<*, *>
    val component = metadata["component"] as Map<*, *>
    require(component["group"] == "com.zegreatrob.tools" && component["module"] == MODULE && component["version"] == version)
    val variants = (metadata["variants"] as List<*>).map { it as Map<*, *> }
        .filterNot { (it["attributes"] as Map<*, *>)["org.gradle.category"] == "documentation" }
    require(variants.map { it["name"] }.containsAll(listOf("apiElements", "runtimeElements")))
    val normalized = variants.map { variant ->
        val file = (variant["files"] as List<*>).single() as Map<*, *>
        require(file["sha256"] == hash && file["name"] == jar && file["url"] == jar)
        variant.filterKeys { it != "files" }
    }
    // Only remove the publication's own version. A dependency may happen to use the same number.
    val dependencies = pom.readText().replaceFirst("<version>$version</version>", "<version/>")
    val model = listOf(component.filterKeys { it != "version" }, normalized)
    return DashboardPayload(hash, declaration, dependencies.sha256(), JsonOutput.toJson(model).sha256())
}

fun saveDashboardPublication(version: String, inputs: File, target: File) {
    val payload = dashboardPayload(version, inputs, inputs.resolve("declaration.properties").digest())
    target.writeText(payload.record(version))
}

internal fun readDashboard(version: String, file: File): DashboardPayload {
    val fields = file.readText().trimEnd().split('\t')
    val payload = DashboardPayload(fields[2], fields[3], fields[4], fields[5])
    require(payload.record(version) == file.readText())
    return payload
}

fun prepareDashboard(next: String, previous: PublicationVersions?, saved: File, temp: File): String {
    val candidate = readDashboard(next, saved)
    return dashboardChoice(next, previous, candidate) { origin ->
        val release = PublishedRelease(origin)
        val record = release.download("publication-versions.tsv", temp.resolve("publication-versions.tsv"))
        require(requireNotNull(readVersions(origin, record.readText())).dashboardVersion() == origin)
        val assets = (JsonSlurper().parseText(release.listing) as Map<*, *>)["assets"] as List<*>
        if (assets.none { (it as Map<*, *>)["name"] == DASHBOARD_RECORD }) return@dashboardChoice null
        val archived = readDashboard(origin, release.download(DASHBOARD_RECORD, temp.resolve(DASHBOARD_RECORD)))
        if (archived != candidate) return@dashboardChoice archived
        val jar = "$MODULE-$origin.jar"
        require(release.download(jar, temp.resolve(jar)).digest() == archived.jar) { "Invalid Dashboard archive at $origin" }
        verifyDashboardDelivery(origin, archived, deliveryHistory(origin)) {
            publicDashboard(origin, archived.declaration, temp)
        }
    }
}

private fun publicDashboard(origin: String, declaration: String, temp: File): DashboardPayload {
    val client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).connectTimeout(Duration.ofSeconds(15)).build()
    fun download(path: String, name: String) {
        val request = HttpRequest.newBuilder(URI("https://plugins.gradle.org/m2/$path")).timeout(Duration.ofSeconds(45)).build()
        val response = client.send(request, HttpResponse.BodyHandlers.ofByteArray())
        require(response.statusCode() == 200) { "Cannot resolve Dashboard $origin at $path. Check pending Portal review." }
        temp.resolve(name).writeBytes(response.body())
    }
    val id = dashboard.name
    val marker = "$id.gradle.plugin"
    download("${id.replace('.', '/')}/$marker/$origin/$marker-$origin.pom", "marker.xml")
    val base = "com/zegreatrob/tools/$MODULE/$origin/$MODULE-$origin"
    download("$base.pom", "pom-default.xml")
    download("$base.module", "module.json")
    download("$base.jar", "$MODULE-$origin.jar")
    return dashboardPayload(origin, temp, declaration)
}
