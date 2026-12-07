import nl.littlerobots.vcu.plugin.versionSelector

plugins {
    base
    alias(libs.plugins.nl.littlerobots.version.catalog.update)
}

val stableVersion = Regex("[0-9]+(\\.[0-9]+)+")
versionCatalogUpdate {
    versionSelector { it.candidate.version.matches(stableVersion) }
}

tasks {
    assemble { dependsOn(":lint:assemble") }
    check { dependsOn(":lint:check") }
    clean { dependsOn(":lint:clean") }
    register("formatKotlin") {
        group = "formatting"
        description = "Formats Kotlin verification build logic"
        dependsOn(":lint:formatKotlin")
    }
}
