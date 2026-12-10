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
    assemble { dependsOn(":lint:assemble", ":markdown-links:assemble") }
    check { dependsOn(":lint:check", ":markdown-links:check") }
    clean { dependsOn(":lint:clean", ":markdown-links:clean") }
    register("formatKotlin") {
        group = "formatting"
        description = "Formats Kotlin verification build logic"
        dependsOn(":lint:formatKotlin", ":markdown-links:formatKotlin")
    }
}
