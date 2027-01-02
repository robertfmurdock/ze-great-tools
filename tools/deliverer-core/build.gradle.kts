plugins {
    id("com.zegreatrob.tools.plugins.lint")
    id("com.zegreatrob.tools.plugins.library")
}

kotlin {
    jvm()
    js { nodejs() }
}
