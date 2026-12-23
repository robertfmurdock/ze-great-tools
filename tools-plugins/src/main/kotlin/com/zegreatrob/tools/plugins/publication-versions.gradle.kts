package com.zegreatrob.tools.plugins

val releaseVersion = version.toString()
tasks.register<GeneratePublicationVersions>("generatePublicationVersions") {
    group = "publishing"
    description = "Record selected and retained Central and Plugin Portal versions for GitHub Releases"
    release.set(releaseVersion)
    record.set(layout.buildDirectory.file("publication-versions.tsv"))
    summary.set(layout.buildDirectory.file("publication-versions.txt"))
}

tasks.register<PreviewPublication>("previewPublication") {
    group = "publishing"
    description = "Preview Tools publication versions and estimated Central payload without publishing"
    comparisonVersion.set(releaseVersion)
    plan.set(layout.buildDirectory.file("diagnostic/publication-plan.tsv"))
    outputs.upToDateWhen { false }
}
