package com.zegreatrob.tools.plugins

import com.zegreatrob.tools.plugins.markdownlinks.CheckMarkdownLinks

val checkMarkdownLinks = tasks.register<CheckMarkdownLinks>("checkMarkdownLinks") {
    group = "verification"
    description = "Fails on missing local targets and heading anchors in tracked Markdown"
    repositoryRoot.set(layout.projectDirectory)
}

plugins.withType<LifecycleBasePlugin> {
    tasks.named("check") { dependsOn(checkMarkdownLinks) }
}
