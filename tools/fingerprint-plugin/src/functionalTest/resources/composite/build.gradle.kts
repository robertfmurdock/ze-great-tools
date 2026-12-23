import com.zegreatrob.tools.selectivePublication
import com.zegreatrob.tools.fingerprint.AggregateFingerprintsTask
import java.security.MessageDigest

plugins {
    base
    id("com.zegreatrob.tools.tagger")
    id("com.zegreatrob.tools.fingerprint")
}

fingerprintConfig { includedBuilds.set(setOf("libraries", "plugins")) }
listOf("assemble", "check").forEach { lifecycle ->
    tasks.named(lifecycle) {
        dependsOn(gradle.includedBuilds.map { it.task(":" + lifecycle) })
    }
}
val store = file(property("store")!!)
selectivePublication(
    githubTag = providers.gradleProperty("previousTag").orElse("unspecified").get(),
    repository = store.resolve("stage"),
    destinations = mapOf("central" to store.resolve("central"), "@portal" to store.resolve("portal")),
    protectedStorage = store.resolve("attempts"),
)

val aggregate = tasks.named<AggregateFingerprintsTask>("aggregateFingerprints")
val live = listOf(aggregate.flatMap { it.outputFile }, aggregate.flatMap { it.outputManifestFile })
val saved = listOf("aggregate-fingerprint.txt", "aggregate-fingerprint-manifest.log").map {
    layout.buildDirectory.file("candidate/$it").get().asFile
}
val candidate = version.toString()
tasks.named("exportSelectiveComparison") {
    dependsOn("assemble", "check")
    inputs.files(live)
    outputs.files(saved)
    outputs.upToDateWhen { false }
    val environment = providers.environmentVariable("GITHUB_ENV")
    doLast {
        require("SNAPSHOT" !in candidate)
        live.zip(saved).forEach { (source, target) -> source.get().asFile.copyTo(target, overwrite = true) }
        val hashes = saved.map { MessageDigest.getInstance("SHA-256").digest(it.readBytes()).toHexString() }
        File(environment.get()).appendText("VERIFIED_AGGREGATE=" + (listOf(candidate) + hashes).joinToString(":") + "\n")
    }
}
tagger {
    releaseBranch = "main"
    githubReleaseEnabled.set(true)
    githubReleaseDraft.set(true)
    githubReleaseAssets.from(saved, "build/selective/release.record", "build/selective/delivery.tsv")
}
