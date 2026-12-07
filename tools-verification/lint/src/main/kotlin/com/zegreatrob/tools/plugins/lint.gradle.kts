package com.zegreatrob.tools.plugins

import org.jmailen.gradle.kotlinter.tasks.FormatTask
import org.jmailen.gradle.kotlinter.tasks.LintTask

plugins {
    id("org.jmailen.kotlinter")
}

tasks.matching { it.name == "check" }.configureEach {
    dependsOn(tasks.matching { it.name == "lintKotlin" })
}

tasks.withType<FormatTask>().configureEach {
    exclude { spec -> spec.file.absolutePath.contains("generated-sources") }
}
tasks.withType<LintTask>().configureEach {
    exclude { spec -> spec.file.absolutePath.contains("generated-sources") }
}
