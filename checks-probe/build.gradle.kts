plugins {
    id("com.zegreatrob.tools.github-checks")
}

val prepare = tasks.register("prepare") {
    doLast { println("Prepared") }
}

tasks.register("passProbe") {
    dependsOn(prepare)
    doLast { Thread.sleep(60000) }
}

tasks.register("failProbe") {
    dependsOn(prepare)
    doLast {
        Thread.sleep(60000)
        error("TOOL-101 intentional failure")
    }
}
