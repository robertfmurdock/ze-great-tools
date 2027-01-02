package com.zegreatrob.tools.plugins

import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import java.io.File

private const val CURRENT_FORMAT = 3
const val CLI_INPUT_SCHEMA = "cli-inputs-v$CURRENT_FORMAT"
internal const val CLI_RECORD = "cli-versions.tsv"
internal val npmPackages = mapOf("tagger" to "tagger-cli-js.tgz", "digger" to "digger-cli-js.tgz", "work-cards" to "work-cards-js.tgz")

class CliAssets(val command: String, version: String) {
    val npm = npmPackages.getValue(command)
    val jvm = if (command == "work-cards") "$command-$version.zip" else "$command-cli-$version-jvm.zip"
    val linux = "$command-$version-linux-x64.zip"
    internal val names = listOf(npm, jvm, "$jvm.sha256", linux, "$linux.sha256")
}

internal data class CliVersion(val origin: String, val fingerprint: String)

internal data class CliPlan(val release: String, val commands: Map<String, CliVersion>, val format: Int = CURRENT_FORMAT) {
    init {
        require(format in 1..CURRENT_FORMAT)
        require(stable.matches(release) && commands.keys == npmPackages.keys)
        commands.values.forEach {
            require(stable.matches(it.origin) && !newer(it.origin, release))
            require(it.fingerprint.matches(Regex("[0-9a-f]{64}")))
        }
    }

    val legacy = format != CURRENT_FORMAT
    val selected = commands.filterValues { it.origin == release }.keys

    fun record() = buildString {
        appendLine("cli-versions-v$format\t$release")
        npmPackages.keys.forEach { name ->
            val (origin, hash) = commands.getValue(name)
            val action = if (name in selected) "selected" else "retained"
            appendLine("$name\t$action\t$origin\t$origin\t$hash")
        }
    }

    fun downloads() = buildString {
        appendLine("# CLI downloads for $release")
        npmPackages.keys.forEach { name ->
            val version = commands.getValue(name)
            val action = if (name in selected) "selected" else "retained"
            appendLine("\n## $name ${version.origin} ($action from tag ${version.origin})\n")
            appendLine("`npm install -g @continuous-excellence/$name@${version.origin}`\n")
            CliAssets(name, version.origin).names.forEach { appendLine("- [$it](https://github.com/$REPO/releases/download/${version.origin}/$it)") }
        }
    }
}

internal fun readCliPlan(release: String, text: String): CliPlan {
    val commands = text.trimEnd().lines().drop(1).associate {
        val fields = it.split('\t')
        require(fields.size == 5)
        fields.first() to CliVersion(fields[3], fields[4])
    }
    val format = text.substringBefore('\t').removePrefix("cli-versions-v").toInt()
    return CliPlan(release, commands, format).also { require(it.record() == text) { "Invalid CLI record for $release" } }
}

internal fun cliPlan(candidate: String, inputs: Map<String, String>, previous: CliPlan?): CliPlan {
    require(previous == null || newer(candidate, previous.release))
    return CliPlan(
        candidate,
        inputs.mapValues { (command, hash) ->
            previous?.takeUnless { it.legacy }?.commands?.get(command)?.takeIf { it.fingerprint == hash } ?: CliVersion(candidate, hash)
        },
    )
}

internal fun String.hasCliPlan(): Boolean {
    val assets = (JsonSlurper().parseText(this) as Map<*, *>)["assets"] as List<*>
    val names = assets.map { (it as Map<*, *>)["name"] }
    require((CLI_RECORD in names) == ("cli-downloads.md" in names)) { "Incomplete CLI release metadata" }
    return CLI_RECORD in names
}

fun prepareCliPlan(root: File, candidate: String, comparison: String, previous: File?, temp: File): PreparedCliPlan {
    val inputs = root.resolve("command-line-tools/build/cli-inputs.tsv")
    val rows = inputs.readLines()
    require(rows.first() == "$CLI_INPUT_SCHEMA\t$candidate" && rows.size == npmPackages.size + 1)
    val hashes = rows.drop(1).associate { it.substringBefore('\t') to it.substringAfter('\t') }
    val listing = previous?.resolve("release.json")?.takeIf { it.isFile }?.let {
        (JsonSlurper().parse(it) as List<*>).singleOrNull() as? Map<*, *>
    }
    val releases = mutableMapOf<String, PublishedRelease>()
    fun release(version: String) = releases.getOrPut(version) { PublishedRelease(version) }
    val baseline = if (listing?.get("draft") == false && JsonOutput.toJson(listing).hasCliPlan()) {
        val file = release(comparison).download(CLI_RECORD, temp.resolve(CLI_RECORD))
        require(releaseAsset(JsonOutput.toJson(listing), comparison, CLI_RECORD).digest == "sha256:${file.digest()}")
        readCliPlan(comparison, file.readText())
    } else {
        null
    }
    val plan = cliPlan(candidate, hashes, baseline)
    val retained = plan.commands.filterKeys { it !in plan.selected }.map { (name, version) ->
        val origin = release(version.origin)
        verifyCliOrigin(name, version, origin.listing) { asset -> origin.download(asset, temp.resolve(asset)) }
    }
    plan.commands.forEach { (name, version) ->
        val reason = when {
            baseline == null -> "no previous CLI record"
            baseline.legacy -> "new CLI fingerprint format, establishing baseline"
            name in plan.selected -> "shipped inputs changed"
            else -> "unchanged inputs, verifying npm origin"
        }
        println("CLI $name ${version.origin} — $reason")
    }
    return PreparedCliPlan(plan, retained, root.resolve("build/planned"), temp)
}

fun cliAssets(root: File, version: String, deployment: PlannedPublication?): List<CliAssets> {
    val selected = if (deployment == null) npmPackages.keys else readCliPlan(version, root.resolve("build/planned/$CLI_RECORD").readText()).selected
    return selected.map { CliAssets(it, version) }
}

internal fun verifyCliOrigin(
    name: String,
    version: CliVersion,
    listing: String,
    download: (String) -> File,
): CliNpmPackage {
    val record = download(CLI_RECORD)
    val origin = readCliPlan(version.origin, record.readText())
    require(!origin.legacy && origin.commands[name] == version) { "Invalid origin for $name" }
    val assets = CliAssets(name, version.origin)
    listOf(assets.jvm, assets.linux).forEach { zip ->
        val digest = releaseAsset(listing, version.origin, zip).digest
        val sidecar = download("$zip.sha256").readText().trim()
        require(sidecar.matches(Regex("[a-f0-9]{64}")) && digest == "sha256:$sidecar") { "Wrong checksum for $zip" }
    }
    val tar = download(assets.npm)
    return cliNpmPackage(name, version.origin, tar, listing)
}

class PreparedCliPlan internal constructor(
    private val cli: CliPlan,
    val retained: List<CliNpmPackage>,
    private val directory: File,
    private val temp: File,
) {
    fun save(verified: Map<String, String>): String {
        val expected = cli.commands.filterKeys { it !in cli.selected }
            .map { (name, origin) -> "@continuous-excellence/$name" to origin.origin }
            .toMap()
        require(verified == expected) { "Verify retained npm packages before reuse" }
        val checksums = directory.resolve("cli-checksums")
        check(checksums.deleteRecursively() && checksums.mkdirs()) { "Cannot replace CLI checksum evidence" }
        cli.commands.filterKeys { it !in cli.selected }.forEach { (command, version) ->
            val assets = CliAssets(command, version.origin)
            listOf(assets.jvm, assets.linux).forEach { zip ->
                temp.resolve("$zip.sha256").copyTo(checksums.resolve("$zip.sha256"))
            }
        }
        directory.resolve(CLI_RECORD).writeText(cli.record())
        return cli.downloads().also { directory.resolve("cli-downloads.md").writeText(it) }
    }
}
