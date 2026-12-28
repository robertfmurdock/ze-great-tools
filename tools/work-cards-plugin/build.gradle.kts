plugins {
    id("com.zegreatrob.tools.plugins.lint")
    id("com.zegreatrob.tools.plugins.jvm")
    `java-gradle-plugin`
    alias(libs.plugins.com.gradle.plugin.publish)
    id("com.zegreatrob.tools.plugins.publish")
}

kotlin {
    compilerOptions { optIn.add("com.zegreatrob.tools.InternalToolsApi") }
}

dependencies {
    implementation(project(":skills-gradle"))
    implementation(project(":work-cards-core"))
}

gradlePlugin {
    website.set("https://github.com/robertfmurdock/ze-great-tools")
    vcsUrl.set("https://github.com/robertfmurdock/ze-great-tools")
    plugins {
        create("workCards") {
            id = "com.zegreatrob.tools.work-cards"
            implementationClass = "com.zegreatrob.tools.workcards.WorkCardsPlugin"
            displayName = "Work Cards Plugin"
            description = "Lists Markdown work cards, reads sections, finds references and suggests the next card ID."
            tags.addAll("markdown", "work-cards", "project-management")
        }
    }
}
