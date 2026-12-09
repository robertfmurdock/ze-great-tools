plugins {
    id("com.zegreatrob.tools.plugins.lint")
    id("com.zegreatrob.tools.plugins.jvm")
    `java-gradle-plugin`
}

dependencies {
    implementation(project(":work-cards-core"))
}

gradlePlugin {
    plugins {
        create("workCards") {
            id = "com.zegreatrob.tools.work-cards"
            implementationClass = "com.zegreatrob.tools.workcards.WorkCardsPlugin"
            displayName = "Work Cards Plugin"
            description = "Prints a work card and its local references for review and handoff."
        }
    }
}
