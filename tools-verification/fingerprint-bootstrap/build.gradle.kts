plugins {
    `embedded-kotlin`
    `java-gradle-plugin`
}

// The builds that compile Fingerprint and its conventions cannot resolve the plugin from themselves.
sourceSets.main {
    kotlin.srcDir("../../tools/fingerprint-plugin/src/main/kotlin")
    resources.srcDir("../../tools/fingerprint-plugin/src/main/resources")
}

gradlePlugin.plugins.register("fingerprintBootstrap") {
    id = "com.zegreatrob.tools.fingerprint-bootstrap"
    implementationClass = "com.zegreatrob.tools.FingerprintPlugin"
}
