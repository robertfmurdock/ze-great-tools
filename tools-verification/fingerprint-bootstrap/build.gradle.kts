plugins {
    `embedded-kotlin`
    `java-gradle-plugin`
}

// The builds that compile Fingerprint and its conventions cannot resolve the plugin from themselves.
kotlin.sourceSets.main {
    kotlin.srcDir("../../tools/fingerprint-plugin/src/main/kotlin")
}

gradlePlugin.plugins.register("fingerprintBootstrap") {
    id = "com.zegreatrob.tools.fingerprint-bootstrap"
    implementationClass = "com.zegreatrob.tools.FingerprintPlugin"
}
