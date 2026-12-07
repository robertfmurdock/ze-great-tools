import nl.littlerobots.vcu.plugin.versionSelector

plugins {
    base
    alias(libs.plugins.nl.littlerobots.version.catalog.update)
}

versionCatalogUpdate {
    versionSelector { candidate ->
        candidate.candidate.version.matches(Regex("[0-9]+(\\.[0-9]+)+"))
    }
}

tasks.check {
    dependsOn(":lint:check")
}

tasks.assemble {
    dependsOn(":lint:assemble")
}

tasks.clean {
    dependsOn(":lint:clean")
}

tasks.register("formatKotlin") {
    group = "formatting"
    description = "Applies Kotlin formatting to verification build logic"
    dependsOn(":lint:formatKotlin")
}
